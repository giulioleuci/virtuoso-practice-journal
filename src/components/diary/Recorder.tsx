import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useEffect, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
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
import { useLatest } from "@/hooks/useLatest";
import { Text } from "@/ui/elements";
import { colors, fonts, radius, shared, sizes } from "@/ui/theme";

type Section = { id: number; label: string };

/** The data-only contract, shown on the backup screen. */
export function AudioNotice() {
  const { t } = useI18n();
  return (
    <Text style={styles.xsMuted}>{t("audio.notice")}</Text>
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
      <View style={styles.row}>
        <Button variant="destructive" onPress={() => void stop()}><Square />{t("audio.stop")}</Button>
        <Text role="status" style={shared.srOnly}>{t("audio.recording")}</Text>
      </View>
    ) : (
      <Button size="icon" variant="outline" onPress={() => void start()} aria-label={t("audio.record")}><Mic /></Button>
    );
  }
  return (
    <View style={styles.stack}>
      <View style={styles.rowWrap}>
        {sections.length > 0 && (<Select value={String(segmentId ?? "") || "__none"} onValueChange={(value) => setPicked((value === "__none" ? "" : value) ? Number((value === "__none" ? "" : value)) : undefined)} disabled={recording}><SelectTrigger aria-label={t("audio.segment")} disabled={recording}><SelectValue /></SelectTrigger><SelectContent>
            <SelectItem value="__none">{t("audio.noSegment")}</SelectItem>
            {sections.map((s) => <SelectItem key={s.id} value={String(s.id)}>{s.label}</SelectItem>)}
          </SelectContent></Select>)}
        {recording
          ? <Button variant="destructive" onPress={() => void stop()}><Square />{t("audio.stop")}</Button>
          : <Button variant="outline" onPress={() => void start()}><Mic />{t("audio.record")}</Button>}
        {recording && <Text role="status" style={styles.smallMediumDestructive}>{t("audio.recording")}</Text>}
      </View>
    </View>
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
  if (src === null) return <Text style={styles.xsMuted}>{t("audio.unavailable")}</Text>;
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
    <View role="group" aria-label={label} style={styles.panelRow}>
      <Button size="icon" variant="ghost" aria-label={`${t(playing ? "audio.stop" : "practice.start")}: ${label}`} onPress={toggle} style={styles.box}>{playing ? <Pause /> : <Play />}</Button>
      <Text style={styles.numericXs}>{formatClock(currentTime * 1000)} / {formatClock((duration || 0) * 1000)}</Text>
      <Slider value={[Math.min(currentTime, duration || 0)]} min={0} max={duration || 1} step={0.1} onValueChange={(v) => void player.seekTo(v[0])} aria-label={label} style={styles.grow} />
    </View>
  );
}

/** Clips of a session being logged: stored on the device, saved with the session, discarded explicitly. */
export function ClipDrafts({ clips, onChange, sections, onRecordingChange }: { clips: AudioDraft[]; onChange: (clips: AudioDraft[]) => void; sections: Section[]; onRecordingChange?: (recording: boolean) => void }) {
  const { t } = useI18n();
  return (
    <View style={styles.stack}>
      <Text style={styles.smallMedium} role="heading" aria-level={2}>{t("audio.title")}</Text>
      <Recorder sections={sections} onClip={(clip) => onChange([...clips, clip])} onRecordingChange={onRecordingChange} />
      <ClipDraftList clips={clips} onChange={onChange} sections={sections} />
    </View>
  );
}

/** The unsaved clips alone, for screens that put the recorder elsewhere. */
export function ClipDraftList({ clips, onChange, sections }: { clips: AudioDraft[]; onChange: (clips: AudioDraft[]) => void; sections: Section[] }) {
  const { t } = useI18n();
  const discard = (uid: string) => { void applicationCommands.audio.discard([uid]); onChange(clips.filter((c) => c.uid !== uid)); };
  return (
    <>
      {clips.length > 0 && (<View style={styles.stack} role="list">
          {clips.map((clip) => (
            <View key={clip.uid} style={styles.stack2} role="listitem">
              <Text style={styles.xsMuted}>{t("audio.draft")}{clip.segmentId !== undefined ? ` · ${sections.find((s) => s.id === clip.segmentId)?.label ?? ""}` : ""}</Text>
              <View style={styles.row}>
                <Input value={clip.title ?? ""} maxLength={160} aria-label={t("audio.rename")} placeholder={t("audio.rename")} onChangeText={(value) => onChange(clips.map((c) => (c.uid === clip.uid ? { ...c, title: value || undefined } : c)))} />
                <Button size="icon" variant="ghost" aria-label={t("audio.discard")} onPress={() => discard(clip.uid)}><Trash2 /></Button>
              </View>
              <ClipPlayer uid={clip.uid} label={clip.title ?? t("audio.draft")} />
            </View>
          ))}
        </View>)}
    </>
  );
}

/** Saved clips: play, rename, delete (metadata and audio together). */
export function ClipList({ recordings, sections }: { recordings: Recording[]; sections: Section[] }) {
  const { t, lang } = useI18n();
  const [confirm, setConfirm] = useState<Recording | null>(null);
  return (
    <>
      <View style={styles.stack3} role="list">
        {recordings.map((r) => {
          const label = r.title ?? [formatDate(r.date, lang, "medium"), sections.find((s) => s.id === r.segmentId)?.label].filter(Boolean).join(" · ");
          return (
            <View key={r.uid} style={styles.stack2} role="listitem">
              <View style={styles.row}>
                <Input defaultValue={r.title ?? ""} placeholder={label} maxLength={160} aria-label={t("audio.rename")} onEndEditing={(e) => void applicationCommands.recordings.rename(r.id!, e.nativeEvent.text.trim() || undefined)} />
                <Button size="icon" variant="ghost" aria-label={t("audio.delete")} onPress={() => setConfirm(r)}><Trash2 /></Button>
              </View>
              <ClipPlayer uid={r.uid} label={label} />
            </View>
          );
        })}
      </View>
      <ConfirmDialog open={confirm !== null} onOpenChange={(open) => { if (!open) setConfirm(null); }} title={t("audio.delete")} description={t("audio.deleteDesc")} onConfirm={() => applicationCommands.recordings.remove(confirm!)} />
    </>
  );
}

const styles = StyleSheet.create({
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  row: { alignItems: "center", flexDirection: "row", gap: 8 },
  stack: { gap: 12 },
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", gap: 8 },
  smallMediumDestructive: { fontWeight: "500", color: colors.destructive, ...sizes.sm, flexShrink: 1 },
  panelRow: { height: 48, width: "100%", alignItems: "center", borderRadius: radius.full, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.background, paddingHorizontal: 4, flexDirection: "row", gap: 8 },
  box: { borderRadius: radius.full },
  numericXs: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flexShrink: 1 },
  grow: { flex: 1 },
  smallMedium: { fontFamily: fonts.sans, fontWeight: "500", ...sizes.sm },
  stack2: { gap: 6 },
  stack3: { gap: 16 },
});
