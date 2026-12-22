import { compareTempos, convertTempo } from "@/domain/logic/tempo";
import { entryKey, members } from "@/domain/logic/plan";
import type { Tempo } from "@/domain/entities/common";
import { Fragment, useMemo, useRef, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ChevronLeft, Printer } from "lucide-react";
import { useLibrary, useAssignments, useLessons, useProfile, useSegments, useSessionsInRange, useSubjects } from "@/presentation/hooks/useEntities";
import { useI18n } from "@/lib/i18n";
import { addDays, dayKey, formatDate, parseDayKey } from "@/lib/date";
import { tempoLabel } from "@/lib/format";
import type { NoteVal } from "@/domain/entities/common";
import { PageSkeleton } from "@/components/shared/Loading";
import { Switch } from "@/components/ui/switch";
import { Input } from "@/components/ui/input";
import { Tabs, TabsList, TabsTrigger, underlineTab, underlineTabList } from "@/components/ui/tabs";
import { Button } from "@/components/ui/button";
import { SettingRow } from "@/components/schedule/EditSection";
import { StateNotice } from "@/components/shared/StateNotice";
import { isAndroid, printHtml } from "@/lib/platform";
import { topMark } from "@/domain/logic/sessionMetrics";

const lastLessonBefore = (lessons: { date: string; subjectId?: number }[], cutoff: string, subjectId?: number) =>
  lessons.filter((l) => l.date < cutoff && (subjectId === undefined || l.subjectId === subjectId)).reduce<string | undefined>((max, l) => (!max || l.date > max ? l.date : max), undefined);

const PRESET_DAYS = { week: 7, fortnight: 14, month: 30 } as const;
type Preset = keyof typeof PRESET_DAYS | "custom";

/** Print-optimised practice summary for the teacher over a chosen period (Save as PDF via the print dialog). */
export default function PrintSummary() {
  const { t, lang } = useI18n();
  const pageRef = useRef<HTMLDivElement>(null);
  const profile = useProfile();
  const [searchParams] = useSearchParams();
  const subjectParam = searchParams.get("subject");
  const subjectId = subjectParam ? Number(subjectParam) : undefined;
  const subjects = useSubjects();
  const subjectName = subjects?.find((s) => s.id === subjectId)?.name;

  const now = new Date();
  const today = dayKey(now);
  const lessons = useLessons();
  const [preset, setPreset] = useState<Preset>("week");
  const [custom, setCustom] = useState({ from: dayKey(addDays(now, -6)), to: today });
  const [sinceLesson, setSinceLesson] = useState(true);
  // Period filter; a custom range typed backwards is read as swapped.
  const swapped = custom.from > custom.to;
  const rangeFrom = preset === "custom" ? (swapped ? custom.to : custom.from) : dayKey(addDays(now, 1 - PRESET_DAYS[preset]));
  const to = preset === "custom" ? (swapped ? custom.from : custom.to) : today;
  // Last past lesson (of the subject, if filtered) before the period end; it can only shorten the period, never widen it.
  const cutoff = to < today ? to : today;
  const lastLesson = sinceLesson ? lastLessonBefore(lessons ?? [], cutoff, subjectId) : undefined;
  const limited = lastLesson !== undefined && lastLesson >= rangeFrom;
  const from = limited ? dayKey(addDays(parseDayKey(lastLesson), 1)) : rangeFrom;
  const lessonFrom = limited ? lastLesson : rangeFrom;
  const rangeDays = Math.round((parseDayKey(to).getTime() - parseDayKey(from).getTime()) / 864e5) + 1;

  const loaded = useSessionsInRange(from, to);
  // Keep the previous period on screen while a new one loads, so the filters never unmount mid-edit.
  const [lastSessions, setLastSessions] = useState(loaded);
  if (loaded && loaded !== lastSessions) setLastSessions(loaded);
  const sessions = loaded ?? lastSessions;
  // Previous period: as many days as the summary range, right before it, for the +BPM comparison.
  const prevSessions = useSessionsInRange(dayKey(addDays(parseDayKey(from), -rangeDays)), dayKey(addDays(parseDayKey(from), -1)));
  const segments = useSegments();
  const items = useLibrary();
  const assignments = useAssignments();

  const itemById = useMemo(() => new Map((items ?? []).map((item) => [item.id, item])), [items]);

  const list = useMemo(() => {
    const all = sessions ?? [];
    if (subjectId === undefined) return all;
    return all.filter((session) => session.subjectId === subjectId);
  }, [sessions, subjectId]);
  const practiceDays = new Set(list.map((session) => session.date)).size;

  const pieces = useMemo(() => {
    const keyOf = (session: (typeof list)[number], title: string) =>
      session.itemId !== undefined ? `item:${session.itemId}` : session.taskId !== undefined ? `task:${session.taskId}` : `free:${session.subjectId}:${title}`;
    const better = (m: { bpm?: number; noteVal?: NoteVal }, best?: Tempo): best is Tempo =>
      m.bpm !== undefined && m.noteVal !== undefined && (!best || compareTempos({ bpm: m.bpm, noteVal: m.noteVal }, best) > 0);
    // Previous-period max per piece and per section.
    const prevMax = new Map<string, Tempo>();
    for (const session of prevSessions ?? []) {
      if (subjectId !== undefined && session.subjectId !== subjectId) continue;
      const key = keyOf(session, session.snapshot?.itemTitle ?? session.snapshot?.taskTitle ?? "");
      for (const m of session.marks) {
        if (m.bpm === undefined || !m.noteVal) continue;
        const tempo = { bpm: m.bpm, noteVal: m.noteVal };
        for (const k of [key, m.segmentId !== undefined ? `${key}#${entryKey(m)}` : undefined]) {
          if (k && (!prevMax.has(k) || compareTempos(tempo, prevMax.get(k)!) > 0)) prevMax.set(k, tempo);
        }
      }
    }
    const segName = new Map((segments ?? []).map((seg) => [seg.id, seg.label]));
    type Frag = { id: string; name: string; count: number; top?: Tempo; target?: NoteVal; delta?: number };
    type Piece = { key: string; title: string; composer?: string; count: number; topBpm: number; noteVal?: NoteVal; target?: NoteVal; fragments: Map<string, Frag> };
    const map = new Map<string, Piece>();
    for (const session of list) {
      const item = session.itemId !== undefined ? itemById.get(session.itemId) : undefined;
      const title = item?.title ?? session.snapshot?.itemTitle ?? session.snapshot?.taskTitle ?? t("history.untitled");
      const key = keyOf(session, title);
      const top = topMark(session.marks);
      const current: Piece = map.get(key) ?? { key, title, composer: item?.composer ?? session.snapshot?.itemComposer, count: 0, topBpm: 0, noteVal: top?.noteVal, fragments: new Map() };
      current.count += 1;
      if (top && better(top, current.noteVal ? { bpm: current.topBpm, noteVal: current.noteVal } : undefined)) {
        current.topBpm = top.bpm ?? 0;
        current.noteVal = top.noteVal;
      }
      current.target ??= top?.targetNoteVal;
      const seen = new Set<string>();
      // A group is its own fragment, named after its sections.
      for (const m of session.marks) {
        if (m.segmentId === undefined) continue;
        const id = entryKey(m);
        const frag = current.fragments.get(id) ?? { id, name: members(m).map((s) => segName.get(s) ?? t("history.untitled")).join(" + "), count: 0 };
        if (!seen.has(id)) { frag.count += 1; seen.add(id); }
        if (better(m, frag.top)) frag.top = { bpm: m.bpm!, noteVal: m.noteVal! };
        frag.target ??= m.targetNoteVal;
        current.fragments.set(id, frag);
      }
      map.set(key, current);
    }
    // Delta vs previous period's max, expressed in the target note value (falls back to the reached one).
    const delta = (cur: Tempo | undefined, prev: Tempo | undefined, target?: NoteVal) => {
      if (!cur || !prev) return undefined;
      const unit = target ?? cur.noteVal;
      return Math.round(convertTempo(cur, unit) - convertTempo(prev, unit));
    };
    return Array.from(map.values()).sort((a, b) => b.count - a.count).map((piece) => ({
      ...piece,
      delta: delta(piece.noteVal ? { bpm: piece.topBpm, noteVal: piece.noteVal } : undefined, prevMax.get(piece.key), piece.target),
      fragmentList: Array.from(piece.fragments.values()).map((f) => ({ ...f, delta: delta(f.top, prevMax.get(`${piece.key}#${f.id}`), f.target) })),
    }));
  }, [list, prevSessions, segments, subjectId, itemById, t]);

  const weekLessonIds = new Set((lessons ?? []).filter((lesson) => lesson.date >= lessonFrom && lesson.date <= to).map((lesson) => lesson.id));
  const weekAssignments = (assignments ?? []).filter((assignment) => {
    if (!weekLessonIds.has(assignment.lessonId) || assignment.ignored) return false;
    if (subjectId === undefined) return true;
    return (lessons ?? []).find((lesson) => lesson.id === assignment.lessonId)?.subjectId === subjectId;
  });

  const notes = useMemo(
    () => list.filter((session) => session.notes?.trim()).slice(0, 8),
    [list],
  );

  if ([profile, subjects, sessions, items, lessons, assignments].some(value => value === undefined)) return <PageSkeleton />;
  if (subjectParam !== null && !subjectName) return <div className="space-y-4">
    <h1 className="font-serif text-3xl">{t("print.title")}</h1>
    <StateNotice action={<Link className="inline-flex min-h-11 items-center text-primary hover:underline" to="/print/weekly">{t("library.allSubjects")}</Link>}>{t("subjects.notFound")}</StateNotice>
  </div>;

  // Android WebView ignores window.print(): ship the page plus the stylesheet rules as one standalone document.
  const print = () => {
    if (!isAndroid() || !pageRef.current) return window.print();
    const css = Array.from(document.styleSheets).map((sheet) => { try { return Array.from(sheet.cssRules).map((rule) => rule.cssText).join(""); } catch { return ""; } }).join("");
    const html = `<!doctype html><html class="${document.documentElement.className}"><head><meta charset="utf-8"><style>${css}</style></head><body>${pageRef.current.outerHTML}</body></html>`;
    void printHtml(html, t("print.title")).catch(() => window.print());
  };

  return (
    <div ref={pageRef} className="print-summary min-w-0 bg-background text-foreground wrap-anywhere max-w-3xl mx-auto pb-8 print:px-5 print:py-6">
      <div className="no-print mb-5">
        <div className="mb-3 flex items-center justify-between gap-3">
          <Button asChild variant="ghost" className="-ml-3 min-h-11 text-muted-foreground">
            <Link to="/history"><ChevronLeft /> {t("common.back")}</Link>
          </Button>
          <Button type="button" onClick={print}><Printer /> {t("print.print")}</Button>
        </div>
        <Tabs value={preset} onValueChange={(value) => setPreset(value as Preset)}>
          <TabsList aria-label={t("print.period")} className={underlineTabList}>
            {(["week", "fortnight", "month", "custom"] as Preset[]).map((key) => (
              <TabsTrigger key={key} value={key} aria-controls={undefined} className={underlineTab}>{t(`print.range.${key}`)}</TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
        {preset === "custom" && (
          <div className="mb-3 grid grid-cols-2 gap-3">
            {(["from", "to"] as const).map((key) => (
              <label key={key} className="grid gap-1 text-xs font-medium">
                {t(`common.${key}`)}
                <Input type="date" value={custom[key]} max={key === "from" ? custom.to || undefined : undefined} min={key === "to" ? custom.from || undefined : undefined}
                  onChange={(e) => e.target.value && setCustom({ ...custom, [key]: e.target.value })} className="min-w-0 font-normal" />
              </label>
            ))}
          </div>
        )}
        <div className="border-b border-border">
          <SettingRow label={t("print.sinceLesson")}><Switch aria-label={t("print.sinceLesson")} checked={sinceLesson} onCheckedChange={setSinceLesson} /></SettingRow>
        </div>
      </div>

      <header className="border-b border-border pb-3 mb-4">
        <h1 className="font-serif text-3xl leading-tight text-balance">{t("print.title")}</h1>
        <p className="mt-1.5 text-sm text-muted-foreground font-numeric">
          {formatDate(from, lang, "medium")} – {formatDate(to, lang, "medium")}
        </p>
        {(profile?.name || subjectName) && (
          <p className="text-sm text-muted-foreground">{[profile?.name, subjectName].filter(Boolean).join(" · ")}</p>
        )}
      </header>

      <section className="mb-6 grid grid-cols-2 divide-x divide-border border-y border-border">
        <div className="py-3 pr-3">
          <p className="text-xs font-medium text-muted-foreground">{t("print.sessions")}</p>
          <p className="font-numeric text-2xl">{list.length}</p>
        </div>
        <div className="py-3 pl-3">
          <p className="text-xs font-medium text-muted-foreground">{t("print.practiceDays")}</p>
          <p className="font-numeric text-2xl">{practiceDays} / {rangeDays}</p>
        </div>
      </section>

      <section className="mb-5">
        <h2 className="font-serif text-xl mb-2">{t("print.pieces")}</h2>
        {pieces.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t("print.noPieces")}</p>
        ) : (
          <table className="w-full table-fixed text-sm border-collapse">
            <colgroup><col className="w-[48%]" /><col className="w-[24%]" /><col className="w-[28%]" /></colgroup>
            <thead><tr className="border-b border-border text-left text-xs text-muted-foreground"><th scope="col" className="py-2">{t("progress.item")}</th><th scope="col" className="py-2 text-right">{t("progress.bpm")}</th><th scope="col" className="py-2 pl-3 text-right">{t("print.sessions")}</th></tr></thead>
            <tbody>
              {pieces.map((piece) => (
                <Fragment key={piece.key}>
                <tr className="border-b border-border/60 align-top">
                  <td className="py-1.5 pr-2">
                    <span className="wrap-break-word">{piece.title}</span>
                    {piece.composer && <span className="text-muted-foreground italic"> · {piece.composer}</span>}
                  </td>
                  <td className="py-1.5 text-right tabular-nums text-muted-foreground">
                    {piece.topBpm ? tempoLabel(piece.noteVal, piece.topBpm) : "—"}
                    <BpmDelta value={piece.delta} />
                  </td>
                  <td className="py-1.5 pl-3 text-right tabular-nums text-muted-foreground">
                    {t("history.sessions", { count: piece.count })}
                  </td>
                </tr>
                {piece.fragmentList.map((frag) => (
                  <tr key={`${piece.key}#${frag.id}`} className="border-b border-border/40 align-top text-xs">
                    <td className="py-1 pl-4 pr-2 text-muted-foreground"><span className="wrap-break-word">↳ {frag.name}</span></td>
                    <td className="py-1 text-right tabular-nums text-muted-foreground">
                      {frag.top ? tempoLabel(frag.top.noteVal, frag.top.bpm) : "—"}
                      <BpmDelta value={frag.delta} />
                    </td>
                    <td className="py-1 pl-3 text-right tabular-nums text-muted-foreground">{t("history.sessions", { count: frag.count })}</td>
                  </tr>
                ))}
                </Fragment>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <section className="mb-5">
        <h2 className="font-serif text-xl mb-2">{t("print.assignments")}</h2>
        {weekAssignments.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t("print.noAssignments")}</p>
        ) : (
          <ul className="space-y-1 text-sm list-disc pl-5">
            {weekAssignments.map((assignment) => (
              <li key={assignment.id} className="wrap-break-word">{assignment.text}</li>
            ))}
          </ul>
        )}
      </section>

      {notes.length > 0 && (
        <section>
          <h2 className="font-serif text-xl mb-2">{t("print.notes")}</h2>
          <ul className="space-y-1.5 text-sm">
            {notes.map((session) => (
              <li key={session.id} className="wrap-break-word">
                <span className="tabular-nums text-muted-foreground">{formatDate(session.date, lang, "dayMonth")} — </span>
                {session.notes}
              </li>
            ))}
          </ul>
        </section>
      )}

      <footer className="mt-6 pt-3 border-t border-border text-xs text-muted-foreground">
        {t("print.generated", { date: formatDate(dayKey(addDays(now, 0)), lang, "medium") })}
      </footer>
    </div>
  );
}

/** Change of the weekly max tempo vs the previous week's max; hidden when either week has no tempo. */
function BpmDelta({ value }: { value?: number }) {
  const { t } = useI18n();
  if (value === undefined) return null;
  const text = value > 0 ? `+${value}` : `${value}`;
  return <span className="block text-[0.6875rem] text-foreground/70" title={t("print.bpmDeltaHint")}>{t("print.bpmDelta", { value: text })}</span>;
}
