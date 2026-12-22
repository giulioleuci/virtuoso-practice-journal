import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useEffect, useRef, useState } from "react";
import { Mic, Pause, Play, Square, Trash2 } from "@/ui/icons";
import { useAudioPlayer, useAudioPlayerStatus } from "expo-audio";
import { Slider } from "@/components/ui/slider";
import { formatClock } from "@/lib/format";
import { onAppVisibility } from "@/ui/app";
import { toast } from "@/ui/toast";
import { AudioError, type AudioDraft, type Recording } from "@/domain/entities/audio";
import { applicationCommands } from "@/lib/applicationCommands";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { nativeSelect } from "./WhenFields";
import { useLatest } from "@/hooks/useLatest";
import { P, Div, Span, H2, Ul, Li } from "@/ui/html";

type Section = { id: number; label: string };

/** The data-only contract, shown on the backup screen. */
export function AudioNotice() {
  const { t } = useI18n();
  return (
    <P className="text-xs text-muted-foreground">{t("audio.notice")}</P>
  );
}

/**
 * Explicit record/stop; a finished clip is already stored on the device when `onClip` receives it.
 * `compact` is an icon-only button for tight headers: no section picker, clips go to `segmentId`.
 */
export function Recorder({ sections, onClip, compact, segmentId: fixedSegmentId, onRecordingChange }: { sections: Section[]; onClip: (clip: AudioDraft) => void | Promise<void>; compact?: boolean; segmentId?: number; onRecordingChange?: (recording: boolean) => void }) {
  const { t } = useI18n();
  const [recording, setRecording] = useState(false);
  const [picked, setPicked] = useState<number | undefined>();
  const segmentId = compact ? fixedSegmentId : picked;
  const active = useRef(false);
  const starting = useRef(false);
  const recordedSegment = useRef<number | undefined>(undefined);
  const mounted = useRef(true);
  const onClipRef = useLatest(onClip);
  const fail = (error: unknown) => toast.error(t(`audio.error.${error instanceof AudioError ? error.code : "unsupported"}`));
  const stop = async (interrupted = false) => {
    if (!active.current) return;
    active.current = false;
    try {
      const clip = await applicationCommands.audio.stop();
      await onClipRef.current({ ...clip, segmentId: recordedSegment.current });
      if (interrupted) toast(t("audio.error.interrupted"));
    } catch (error) { fail(error); }
    finally { setRecording(false); onRecordingChange?.(false); }
  };
  const start = async () => {
    if (starting.current || active.current) return;
    starting.current = true;
    recordedSegment.current = segmentId;
    onRecordingChange?.(true);
    try {
      await applicationCommands.audio.start(() => void stop(true));
      active.current = true;
      if (!mounted.current) { await stop(true); return; }
      setRecording(true);
    } catch (error) { onRecordingChange?.(false); fail(error); }
    finally { starting.current = false; }
  };
  const stopRef = useLatest(stop);
  useEffect(() => {
    mounted.current = true;
    const stopLatest = () => void stopRef.current(true);
    const unsubscribe = onAppVisibility((hidden) => { if (hidden) stopLatest(); });
    return () => { mounted.current = false; unsubscribe(); stopLatest(); };
  }, [stopRef]);
  if (compact) {
    return recording ? (
      <Div className="flex items-center gap-2">
        <Button type="button" variant="destructive" className="min-h-11 max-[699px]:h-[48px] max-[699px]:min-h-[48px]" onClick={() => void stop()}><Square />{t("audio.stop")}</Button>
        <Span role="status" className="sr-only">{t("audio.recording")}</Span>
      </Div>
    ) : (
      <Button type="button" size="icon" variant="outline" className="h-11 w-11 max-[699px]:h-[48px] max-[699px]:min-h-[48px] max-[699px]:w-[48px] max-[699px]:min-w-[48px]" onClick={() => void start()} aria-label={t("audio.record")}><Mic /></Button>
    );
  }
  return (
    <Div className="space-y-3">
      <Div className="flex flex-wrap items-center gap-2">
        {sections.length > 0 && (
          <Select value={String(segmentId ?? "") || "__none"} onValueChange={(value) => setPicked((value === "__none" ? "" : value) ? Number((value === "__none" ? "" : value)) : undefined)} disabled={recording}><SelectTrigger aria-label={t("audio.segment")} disabled={recording} className={nativeSelect}><SelectValue /></SelectTrigger><SelectContent>
            <SelectItem value="__none">{t("audio.noSegment")}</SelectItem>
            {sections.map((s) => <SelectItem key={s.id} value={String(s.id)}>{s.label}</SelectItem>)}
          </SelectContent></Select>
        )}
        {recording
          ? <Button type="button" variant="destructive" onClick={() => void stop()}><Square />{t("audio.stop")}</Button>
          : <Button type="button" variant="outline" onClick={() => void start()}><Mic />{t("audio.record")}</Button>}
        {recording && <Span role="status" className="text-sm font-medium text-destructive">{t("audio.recording")}</Span>}
      </Div>
    </Div>
  );
}

/** Player for one local clip; starting it pauses every other clip, so two takes can be compared back to back. */
function ClipPlayer({ uid, label }: { uid: string; label: string }) {
  const { t } = useI18n();
  const [src, setSrc] = useState<string | null | undefined>();
  useEffect(() => {
    let live = true;
    void applicationCommands.audio.url(uid).then((u) => { if (live) setSrc(u); });
    return () => { live = false; };
  }, [uid]);
  if (src === undefined) return null;
  if (src === null) return <P className="text-xs text-muted-foreground">{t("audio.unavailable")}</P>;
  return <AudioClip src={src} label={label} />;
}

const players = new Set<{ pause(): void }>();

function AudioClip({ src, label }: { src: string; label: string }) {
  const { t } = useI18n();
  const player = useAudioPlayer(src);
  const { playing, currentTime, duration } = useAudioPlayerStatus(player);
  useEffect(() => { players.add(player); return () => { players.delete(player); }; }, [player]);
  const toggle = () => {
    if (playing) { player.pause(); return; }
    players.forEach((other) => other.pause());
    if (duration && currentTime >= duration - 0.05) void player.seekTo(0);
    player.play();
  };
  return (
    <Div role="group" aria-label={label} className="flex h-12 w-full items-center gap-2 rounded-full bg-secondary px-1">
      <Button type="button" size="icon" variant="ghost" className="h-11 w-11 rounded-full" aria-label={`${t(playing ? "audio.stop" : "practice.start")}: ${label}`} onClick={toggle}>{playing ? <Pause /> : <Play />}</Button>
      <Span className="font-numeric text-xs tabular-nums">{formatClock(currentTime * 1000)} / {formatClock((duration || 0) * 1000)}</Span>
      <Slider className="min-w-0 flex-1" value={[Math.min(currentTime, duration || 0)]} min={0} max={duration || 1} step={0.1} onValueChange={(v) => void player.seekTo(v[0])} aria-label={label} />
    </Div>
  );
}

/** Clips of a session being logged: stored on the device, saved with the session, discarded explicitly. */
export function ClipDrafts({ clips, onChange, sections, onRecordingChange }: { clips: AudioDraft[]; onChange: (clips: AudioDraft[]) => void; sections: Section[]; onRecordingChange?: (recording: boolean) => void }) {
  const { t } = useI18n();
  return (
    <Div className="space-y-3">
      <H2 className="font-sans text-sm font-medium">{t("audio.title")}</H2>
      <Recorder sections={sections} onClip={(clip) => onChange([...clips, clip])} onRecordingChange={onRecordingChange} />
      <ClipDraftList clips={clips} onChange={onChange} sections={sections} />
    </Div>
  );
}

/** The unsaved clips alone, for screens that put the recorder elsewhere. */
export function ClipDraftList({ clips, onChange, sections }: { clips: AudioDraft[]; onChange: (clips: AudioDraft[]) => void; sections: Section[] }) {
  const { t } = useI18n();
  const discard = (uid: string) => { void applicationCommands.audio.discard([uid]); onChange(clips.filter((c) => c.uid !== uid)); };
  return (
    <>
      {clips.length > 0 && (
        <Ul className="space-y-3">
          {clips.map((clip) => (
            <Li key={clip.uid} className="space-y-1.5">
              <P className="text-xs text-muted-foreground">{t("audio.draft")}{clip.segmentId !== undefined ? ` · ${sections.find((s) => s.id === clip.segmentId)?.label ?? ""}` : ""}</P>
              <Div className="flex items-center gap-2">
                <Input value={clip.title ?? ""} maxLength={160} aria-label={t("audio.rename")} placeholder={t("audio.rename")} onChange={(e) => onChange(clips.map((c) => (c.uid === clip.uid ? { ...c, title: e.target.value || undefined } : c)))} />
                <Button type="button" size="icon" variant="ghost" className="h-11 w-11" aria-label={t("audio.discard")} onClick={() => discard(clip.uid)}><Trash2 /></Button>
              </Div>
              <ClipPlayer uid={clip.uid} label={clip.title ?? t("audio.draft")} />
            </Li>
          ))}
        </Ul>
      )}
    </>
  );
}

/** Saved clips: play, rename, delete (metadata and audio together). */
export function ClipList({ recordings, sections }: { recordings: Recording[]; sections: Section[] }) {
  const { t, lang } = useI18n();
  const [confirm, setConfirm] = useState<Recording | null>(null);
  return (
    <>
      <Ul className="space-y-4">
        {recordings.map((r) => {
          const label = r.title ?? [formatDate(r.date, lang, "medium"), sections.find((s) => s.id === r.segmentId)?.label].filter(Boolean).join(" · ");
          return (
            <Li key={r.uid} className="space-y-1.5">
              <Div className="flex items-center gap-2">
                <Input defaultValue={r.title ?? ""} placeholder={label} maxLength={160} aria-label={t("audio.rename")} onBlur={(e) => void applicationCommands.recordings.rename(r.id!, e.target.value.trim() || undefined)} />
                <Button type="button" size="icon" variant="ghost" className="h-11 w-11 hover:text-destructive" aria-label={t("audio.delete")} onClick={() => setConfirm(r)}><Trash2 /></Button>
              </Div>
              <ClipPlayer uid={r.uid} label={label} />
            </Li>
          );
        })}
      </Ul>
      <ConfirmDialog open={confirm !== null} onOpenChange={(open) => { if (!open) setConfirm(null); }} title={t("audio.delete")} description={t("audio.deleteDesc")} onConfirm={() => applicationCommands.recordings.remove(confirm!)} />
    </>
  );
}
