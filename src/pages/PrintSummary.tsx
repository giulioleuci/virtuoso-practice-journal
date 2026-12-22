import { Fragment, useRef, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ChevronLeft, Printer } from "lucide-react";
import { useLibrary, useAssignments, useLessons, useProfile, useSegments, useSessionsInRange, useSubjects } from "@/presentation/hooks/useEntities";
import { useLastLoaded } from "@/hooks/useLastLoaded";
import { useI18n } from "@/lib/i18n";
import { formatDate, shiftDay, today as todayKey } from "@/lib/date";
import { assignmentsBetween, pieceReport, SUMMARY_PRESETS, summaryPeriod, type SummaryPreset } from "@/lib/domain/printSummary";
import { tempoLabel } from "@/lib/format";
import { PageSkeleton } from "@/components/shared/Loading";
import { Switch } from "@/components/ui/switch";
import { Input } from "@/components/ui/input";
import { Tabs, TabsList, TabsTrigger, underlineTab, underlineTabList } from "@/components/ui/tabs";
import { Button } from "@/components/ui/button";
import { SettingRow } from "@/components/schedule/EditSection";
import { StateNotice } from "@/components/shared/StateNotice";
import { printElement } from "@/lib/platform";

const NOTES_SHOWN = 8;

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

  const today = todayKey();
  const allLessons = useLessons();
  const [preset, setPreset] = useState<SummaryPreset>("week");
  const [custom, setCustom] = useState({ from: shiftDay(today, -6), to: today });
  const [sinceLesson, setSinceLesson] = useState(true);
  const ofSubject = <T extends { subjectId?: number }>(rows: T[] = []) => (subjectId === undefined ? rows : rows.filter((row) => row.subjectId === subjectId));
  const lessons = ofSubject(allLessons);
  const { from, to, days, lessonFrom, previous } = summaryPeriod(preset, custom, today, sinceLesson ? lessons : []);

  const sessions = useLastLoaded(useSessionsInRange(from, to));
  const prevSessions = useSessionsInRange(previous.from, previous.to);
  const segments = useSegments();
  const items = useLibrary();
  const assignments = useAssignments();

  const list = ofSubject(sessions);
  const practiceDays = new Set(list.map((session) => session.date)).size;
  const pieces = pieceReport(list, ofSubject(prevSessions), items ?? [], segments ?? [], t("history.untitled"));
  const homework = assignmentsBetween(assignments ?? [], lessons, lessonFrom, to);
  const notes = list.filter((session) => session.notes?.trim()).slice(0, NOTES_SHOWN);

  if ([profile, subjects, sessions, items, allLessons, assignments].some(value => value === undefined)) return <PageSkeleton />;
  if (subjectParam !== null && !subjectName) return <div className="space-y-4">
    <h1 className="font-serif text-3xl">{t("print.title")}</h1>
    <StateNotice action={<Link className="inline-flex min-h-11 items-center text-primary hover:underline" to="/print/weekly">{t("library.allSubjects")}</Link>}>{t("subjects.notFound")}</StateNotice>
  </div>;

  return (
    <div ref={pageRef} className="print-summary min-w-0 bg-background text-foreground wrap-anywhere max-w-3xl mx-auto pb-8 print:px-5 print:py-6">
      <div className="no-print mb-5">
        <div className="mb-3 flex items-center justify-between gap-3">
          <Button asChild variant="ghost" className="-ml-3 min-h-11 text-muted-foreground">
            <Link to="/history"><ChevronLeft /> {t("common.back")}</Link>
          </Button>
          <Button type="button" onClick={() => pageRef.current && printElement(pageRef.current, t("print.title"))}><Printer /> {t("print.print")}</Button>
        </div>
        <Tabs value={preset} onValueChange={(value) => setPreset(value as SummaryPreset)}>
          <TabsList aria-label={t("print.period")} className={underlineTabList}>
            {SUMMARY_PRESETS.map((key) => (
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
          <p className="font-numeric text-2xl">{practiceDays} / {days}</p>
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
                    {piece.top ? tempoLabel(piece.top.noteVal, piece.top.bpm) : "—"}
                    <BpmDelta value={piece.delta} />
                  </td>
                  <td className="py-1.5 pl-3 text-right tabular-nums text-muted-foreground">
                    {t("history.sessions", { count: piece.count })}
                  </td>
                </tr>
                {piece.fragments.map((frag) => (
                  <tr key={frag.key} className="border-b border-border/40 align-top text-xs">
                    <td className="py-1 pl-4 pr-2 text-muted-foreground"><span className="wrap-break-word">↳ {frag.title}</span></td>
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
        {homework.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t("print.noAssignments")}</p>
        ) : (
          <ul className="space-y-1 text-sm list-disc pl-5">
            {homework.map((assignment) => (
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
        {t("print.generated", { date: formatDate(today, lang, "medium") })}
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
