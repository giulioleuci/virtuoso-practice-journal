import { Fragment, useState } from "react";
import { Link, useSearchParams } from "@/ui/router";
import { ChevronLeft, Printer } from "@/ui/icons";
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
import { escapeHtml, printPage } from "@/lib/print";
import { Div, H1, Label, Header, P, Section, H2, Table, Colgroup, Col, Thead, Tr, Th, Tbody, Td, Span, Ul, Li, Footer } from "@/ui/html";

const NOTES_SHOWN = 8;

/** Print-optimised practice summary for the teacher over a chosen period (Save as PDF via the print dialog). */
export default function PrintSummary() {
  const { t, lang } = useI18n();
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
  if (subjectParam !== null && !subjectName) return <Div className="space-y-4">
    <H1 className="font-serif text-3xl">{t("print.title")}</H1>
    <StateNotice action={<Link className="inline-flex min-h-11 items-center text-primary hover:underline" to="/print/weekly">{t("library.allSubjects")}</Link>}>{t("subjects.notFound")}</StateNotice>
  </Div>;

  const range = `${formatDate(from, lang, "medium")} – ${formatDate(to, lang, "medium")}`;
  const bpm = (top?: { noteVal: Parameters<typeof tempoLabel>[0]; bpm: number }, delta?: number) =>
    `${top ? tempoLabel(top.noteVal, top.bpm) : "—"}${delta === undefined ? "" : `<div class="small">${t("print.bpmDelta", { value: delta > 0 ? `+${delta}` : `${delta}` })}</div>`}`;
  const row = (title: string, top: Parameters<typeof bpm>[0], delta: number | undefined, count: number, sub = "") =>
    `<tr class="${sub}"><td class="${sub}">${title}</td><td class="num">${bpm(top, delta)}</td><td class="num">${escapeHtml(t("history.sessions", { count }))}</td></tr>`;
  const list_ = (rows: string[], empty: string) => (rows.length ? `<ul>${rows.map((r) => `<li>${r}</li>`).join("")}</ul>` : `<p class="muted">${empty}</p>`);
  const printBody = () => [
    `<h1>${t("print.title")}</h1><p class="muted">${range}</p><p class="muted">${escapeHtml([profile?.name, subjectName].filter(Boolean).join(" · "))}</p>`,
    `<p>${t("print.sessions")}: <b>${list.length}</b> · ${t("print.practiceDays")}: <b>${practiceDays} / ${days}</b></p>`,
    `<h2>${t("print.pieces")}</h2>`,
    pieces.length
      ? `<table><tr><th>${t("progress.item")}</th><th class="num">${t("progress.bpm")}</th><th class="num">${t("print.sessions")}</th></tr>${pieces.map((piece) =>
          row(escapeHtml(piece.title) + (piece.composer ? ` <i class="muted">· ${escapeHtml(piece.composer)}</i>` : ""), piece.top, piece.delta, piece.count) +
          piece.fragments.map((frag) => row(`↳ ${escapeHtml(frag.title)}`, frag.top, frag.delta, frag.count, "sub small")).join("")).join("")}</table>`
      : `<p class="muted">${t("print.noPieces")}</p>`,
    `<h2>${t("print.assignments")}</h2>`,
    list_(homework.map((a) => escapeHtml(a.text)), t("print.noAssignments")),
    notes.length ? `<h2>${t("print.notes")}</h2>${list_(notes.map((s) => `<span class="muted">${formatDate(s.date, lang, "dayMonth")} —</span> ${escapeHtml(s.notes!)}`), "")}` : "",
    `<p class="small muted">${t("print.generated", { date: formatDate(today, lang, "medium") })}</p>`,
  ].join("");

  return (
    <Div className="print-summary min-w-0 bg-background text-foreground wrap-anywhere max-w-3xl mx-auto pb-8 print:px-5 print:py-6">
      <Div className="no-print mb-5">
        <Div className="mb-3 flex items-center justify-between gap-3">
          <Button asChild variant="ghost" className="-ml-3 min-h-11 text-muted-foreground">
            <Link to="/history"><ChevronLeft /> {t("common.back")}</Link>
          </Button>
          <Button type="button" onClick={() => void printPage(printBody()).catch(() => undefined)}><Printer /> {t("print.print")}</Button>
        </Div>
        <Tabs value={preset} onValueChange={(value) => setPreset(value as SummaryPreset)}>
          <TabsList aria-label={t("print.period")} className={underlineTabList}>
            {SUMMARY_PRESETS.map((key) => (
              <TabsTrigger key={key} value={key} aria-controls={undefined} className={underlineTab}>{t(`print.range.${key}`)}</TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
        {preset === "custom" && (
          <Div className="mb-3 grid grid-cols-2 gap-3">
            {(["from", "to"] as const).map((key) => (
              <Label key={key} className="grid gap-1 text-xs font-medium">
                {t(`common.${key}`)}
                <Input type="date" value={custom[key]} max={key === "from" ? custom.to || undefined : undefined} min={key === "to" ? custom.from || undefined : undefined}
                  onChange={(e) => e.target.value && setCustom({ ...custom, [key]: e.target.value })} className="min-w-0 font-normal" />
              </Label>
            ))}
          </Div>
        )}
        <Div className="border-b border-border">
          <SettingRow label={t("print.sinceLesson")}><Switch aria-label={t("print.sinceLesson")} checked={sinceLesson} onCheckedChange={setSinceLesson} /></SettingRow>
        </Div>
      </Div>

      <Header className="border-b border-border pb-3 mb-4">
        <H1 className="font-serif text-3xl leading-tight text-balance">{t("print.title")}</H1>
        <P className="mt-1.5 text-sm text-muted-foreground font-numeric">
          {formatDate(from, lang, "medium")} – {formatDate(to, lang, "medium")}
        </P>
        {(profile?.name || subjectName) && (
          <P className="text-sm text-muted-foreground">{[profile?.name, subjectName].filter(Boolean).join(" · ")}</P>
        )}
      </Header>

      <Section className="mb-6 grid grid-cols-2 divide-x divide-border border-y border-border">
        <Div className="py-3 pr-3">
          <P className="text-xs font-medium text-muted-foreground">{t("print.sessions")}</P>
          <P className="font-numeric text-2xl">{list.length}</P>
        </Div>
        <Div className="py-3 pl-3">
          <P className="text-xs font-medium text-muted-foreground">{t("print.practiceDays")}</P>
          <P className="font-numeric text-2xl">{practiceDays} / {days}</P>
        </Div>
      </Section>

      <Section className="mb-5">
        <H2 className="font-serif text-xl mb-2">{t("print.pieces")}</H2>
        {pieces.length === 0 ? (
          <P className="text-sm text-muted-foreground">{t("print.noPieces")}</P>
        ) : (
          <Table className="w-full table-fixed text-sm border-collapse">
            <Colgroup><Col className="w-[48%]" /><Col className="w-[24%]" /><Col className="w-[28%]" /></Colgroup>
            <Thead><Tr className="border-b border-border text-left text-xs text-muted-foreground"><Th className="py-2">{t("progress.item")}</Th><Th className="py-2 text-right">{t("progress.bpm")}</Th><Th className="py-2 pl-3 text-right">{t("print.sessions")}</Th></Tr></Thead>
            <Tbody>
              {pieces.map((piece) => (
                <Fragment key={piece.key}>
                <Tr className="border-b border-border/60 align-top">
                  <Td className="py-1.5 pr-2">
                    <Span className="wrap-break-word">{piece.title}</Span>
                    {piece.composer && <Span className="text-muted-foreground italic"> · {piece.composer}</Span>}
                  </Td>
                  <Td className="py-1.5 text-right tabular-nums text-muted-foreground">
                    {piece.top ? tempoLabel(piece.top.noteVal, piece.top.bpm) : "—"}
                    <BpmDelta value={piece.delta} />
                  </Td>
                  <Td className="py-1.5 pl-3 text-right tabular-nums text-muted-foreground">
                    {t("history.sessions", { count: piece.count })}
                  </Td>
                </Tr>
                {piece.fragments.map((frag) => (
                  <Tr key={frag.key} className="border-b border-border/40 align-top text-xs">
                    <Td className="py-1 pl-4 pr-2 text-muted-foreground"><Span className="wrap-break-word">↳ {frag.title}</Span></Td>
                    <Td className="py-1 text-right tabular-nums text-muted-foreground">
                      {frag.top ? tempoLabel(frag.top.noteVal, frag.top.bpm) : "—"}
                      <BpmDelta value={frag.delta} />
                    </Td>
                    <Td className="py-1 pl-3 text-right tabular-nums text-muted-foreground">{t("history.sessions", { count: frag.count })}</Td>
                  </Tr>
                ))}
                </Fragment>
              ))}
            </Tbody>
          </Table>
        )}
      </Section>

      <Section className="mb-5">
        <H2 className="font-serif text-xl mb-2">{t("print.assignments")}</H2>
        {homework.length === 0 ? (
          <P className="text-sm text-muted-foreground">{t("print.noAssignments")}</P>
        ) : (
          <Ul className="space-y-1 text-sm pl-1">
            {homework.map((assignment) => (
              <Li key={assignment.id} className="wrap-break-word">• {assignment.text}</Li>
            ))}
          </Ul>
        )}
      </Section>

      {notes.length > 0 && (
        <Section>
          <H2 className="font-serif text-xl mb-2">{t("print.notes")}</H2>
          <Ul className="space-y-1.5 text-sm">
            {notes.map((session) => (
              <Li key={session.id} className="wrap-break-word">
                <Span className="tabular-nums text-muted-foreground">{formatDate(session.date, lang, "dayMonth")} — </Span>
                {session.notes}
              </Li>
            ))}
          </Ul>
        </Section>
      )}

      <Footer className="mt-6 pt-3 border-t border-border text-xs text-muted-foreground">
        {t("print.generated", { date: formatDate(today, lang, "medium") })}
      </Footer>
    </Div>
  );
}

/** Change of the weekly max tempo vs the previous week's max; hidden when either week has no tempo. */
function BpmDelta({ value }: { value?: number }) {
  const { t } = useI18n();
  if (value === undefined) return null;
  const text = value > 0 ? `+${value}` : `${value}`;
  return <Span className="block text-[0.6875rem] text-foreground/70" title={t("print.bpmDeltaHint")}>{t("print.bpmDelta", { value: text })}</Span>;
}
