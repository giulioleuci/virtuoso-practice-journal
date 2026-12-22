import { Fragment, useState } from "react";
import { StyleSheet, View } from "react-native";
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
import { DateField } from "@/components/ui/input";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Button } from "@/components/ui/button";
import { SettingRow } from "@/components/schedule/EditSection";
import { StateNotice } from "@/components/shared/StateNotice";
import { escapeHtml, printPage } from "@/lib/print";
import { Grid, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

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
  if (subjectParam !== null && !subjectName) return <View style={styles.stack}>
    <Text style={styles.serifDisplay} role="heading" aria-level={1}>{t("print.title")}</Text>
    <StateNotice action={<Link style={styles.row} to="/print/weekly" textStyle={styles.primary}>{t("library.allSubjects")}</Link>}>{t("subjects.notFound")}</StateNotice>
  </View>;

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
    <View style={styles.panel}>
      <View style={styles.spaced}>
        <View style={styles.rowBetween}>
          <Button variant="ghost" to="/history" style={styles.spaced2} textStyle={styles.muted}><ChevronLeft /> {t("common.back")}</Button>
          <Button onPress={() => void printPage(printBody()).catch(() => undefined)}><Printer /> {t("print.print")}</Button>
        </View>
        <Tabs value={preset} onValueChange={(value) => setPreset(value as SummaryPreset)}>
          <TabsList aria-label={t("print.period")}>
            {SUMMARY_PRESETS.map((key) => (
              <TabsTrigger key={key} value={key} aria-controls={undefined}>{t(`print.range.${key}`)}</TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
        {preset === "custom" && (<Grid style={styles.spaced3} columns={2} gap={12}>
            {(["from", "to"] as const).map((key) => (
              <LabelRow key={key} style={styles.stack2} textStyle={styles.xsMedium}>
                {t(`common.${key}`)}
                <DateField value={custom[key]} max={key === "from" ? custom.to || undefined : undefined} min={key === "to" ? custom.from || undefined : undefined} onChange={(value) => value && setCustom({ ...custom, [key]: value })} textStyle={styles.text} />
              </LabelRow>
            ))}
          </Grid>)}
        <View style={styles.bordered}>
          <SettingRow label={t("print.sinceLesson")}><Switch aria-label={t("print.sinceLesson")} checked={sinceLesson} onCheckedChange={setSinceLesson} /></SettingRow>
        </View>
      </View>

      <View style={styles.bordered2}>
        <Text style={styles.serifDisplayForeground} role="heading" aria-level={1}>{t("print.title")}</Text>
        <Text style={styles.numericSmallMuted}>
          {formatDate(from, lang, "medium")} – {formatDate(to, lang, "medium")}
        </Text>
        {(profile?.name || subjectName) && (<Text style={styles.smallMuted}>{[profile?.name, subjectName].filter(Boolean).join(" · ")}</Text>)}
      </View>

      <Rows style={styles.ruled} horizontal>
        <View style={styles.padded}>
          <Text style={styles.xsMediumMuted}>{t("print.sessions")}</Text>
          <Text style={styles.numericDisplayForeground}>{list.length}</Text>
        </View>
        <View style={styles.padded2}>
          <Text style={styles.xsMediumMuted}>{t("print.practiceDays")}</Text>
          <Text style={styles.numericDisplayForeground}>{practiceDays} / {days}</Text>
        </View>
      </Rows>

      <View style={styles.spaced}>
        <Text style={styles.serifDisplayForeground2} role="heading" aria-level={2}>{t("print.pieces")}</Text>
        {pieces.length === 0 ? (<Text style={styles.smallMuted}>{t("print.noPieces")}</Text>) : (<View style={styles.sized} role="table">
            <View role="rowgroup"><View style={styles.borderedRow} role="row"><Text style={styles.xsSemiboldMuted} role="columnheader">{t("progress.item")}</Text><Text style={styles.xsSemiboldMuted2} role="columnheader">{t("progress.bpm")}</Text><Text style={styles.xsSemiboldMuted3} role="columnheader">{t("print.sessions")}</Text></View></View>
            <View role="rowgroup">
              {pieces.map((piece) => (
                <Fragment key={piece.key}>
                <View style={styles.borderedRow2} role="row">
                  <Text style={styles.grow} role="cell">
                    <Text>{piece.title}</Text>
                    {piece.composer && <Text style={styles.muted2}> · {piece.composer}</Text>}
                  </Text>
                  <View style={styles.grow2} role="cell">
                    {piece.top ? <Text style={styles.numericMuted}>{tempoLabel(piece.top.noteVal, piece.top.bpm)}</Text> : <Text style={styles.numericMuted}>—</Text>}
                    <BpmDelta value={piece.delta} />
                  </View>
                  <Text style={styles.numericMuted2} role="cell">
                    {t("history.sessions", { count: piece.count })}
                  </Text>
                </View>
                {piece.fragments.map((frag) => (
                  <View key={frag.key} style={styles.borderedRow3} role="row">
                    <Text style={styles.xsMuted} role="cell"><Text>↳ {frag.title}</Text></Text>
                    <View style={styles.grow3} role="cell">
                      {frag.top ? <Text style={styles.numericXsMuted}>{tempoLabel(frag.top.noteVal, frag.top.bpm)}</Text> : <Text style={styles.numericXsMuted}>—</Text>}
                      <BpmDelta value={frag.delta} />
                    </View>
                    <Text style={styles.numericXsMuted2} role="cell">{t("history.sessions", { count: frag.count })}</Text>
                  </View>
                ))}
                </Fragment>
              ))}
            </View>
          </View>)}
      </View>

      <View style={styles.spaced}>
        <Text style={styles.serifDisplayForeground2} role="heading" aria-level={2}>{t("print.assignments")}</Text>
        {homework.length === 0 ? (<Text style={styles.smallMuted}>{t("print.noAssignments")}</Text>) : (<View style={styles.stack3} role="list">
            {homework.map((assignment) => (
              <Text key={assignment.id} style={styles.smallForeground} role="listitem">• {assignment.text}</Text>
            ))}
          </View>)}
      </View>

      {notes.length > 0 && (<View>
          <Text style={styles.serifDisplayForeground2} role="heading" aria-level={2}>{t("print.notes")}</Text>
          <View style={styles.stack4} role="list">
            {notes.map((session) => (
              <Text key={session.id} style={styles.smallForeground} role="listitem">
                <Text style={styles.numericMuted3}>{formatDate(session.date, lang, "dayMonth")} — </Text>
                {session.notes}
              </Text>
            ))}
          </View>
        </View>)}

      <Text style={styles.xsMuted2}>
        {t("print.generated", { date: formatDate(today, lang, "medium") })}
      </Text>
    </View>
  );
}

/** Change of the weekly max tempo vs the previous week's max; hidden when either week has no tempo. */
function BpmDelta({ value }: { value?: number }) {
  const { t } = useI18n();
  if (value === undefined) return null;
  const text = value > 0 ? `+${value}` : `${value}`;
  return <Text style={styles.tinyFaint}>{t("print.bpmDelta", { value: text })}</Text>;
}

const styles = StyleSheet.create({
  stack: { gap: 16 },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl3 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", alignSelf: "flex-start" },
  primary: { color: colors.primary },
  panel: { backgroundColor: colors.background, maxWidth: 768, paddingBottom: 32, width: "100%", alignSelf: "center" },
  spaced: { marginBottom: 20 },
  rowBetween: { marginBottom: 12, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  spaced2: { marginLeft: -12 },
  muted: { color: colors.mutedForeground },
  spaced3: { marginBottom: 12 },
  stack2: { gap: 4 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  text: { fontWeight: "400" },
  bordered: { borderBottomWidth: 1, borderColor: colors.border },
  bordered2: { borderBottomWidth: 1, borderColor: colors.border, paddingBottom: 12, marginBottom: 16 },
  serifDisplayForeground: { color: colors.foreground, fontFamily: fonts.serif, fontSize: 30, lineHeight: 37.5 },
  numericSmallMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, ...sizes.sm, marginTop: 6 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  ruled: { flexDirection: "row", marginBottom: 24, borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border },
  padded: { flex: 1, paddingVertical: 12, paddingRight: 12 },
  xsMediumMuted: { color: colors.mutedForeground, fontWeight: "500", ...sizes.xs },
  numericDisplayForeground: { color: colors.foreground, fontFamily: fonts.numeric, ...sizes.xl2 },
  padded2: { flex: 1, paddingVertical: 12, paddingLeft: 12 },
  serifDisplayForeground2: { color: colors.foreground, fontFamily: fonts.serif, ...sizes.xl, marginBottom: 8 },
  sized: { width: "100%" },
  borderedRow: { borderBottomWidth: 1, borderColor: colors.border, flexDirection: "row" },
  xsSemiboldMuted: { textAlign: "left", color: colors.mutedForeground, ...sizes.xs, fontWeight: "600", width: "48%", paddingVertical: 8 },
  xsSemiboldMuted2: { textAlign: "right", color: colors.mutedForeground, ...sizes.xs, fontWeight: "600", width: "24%", paddingVertical: 8 },
  xsSemiboldMuted3: { textAlign: "right", color: colors.mutedForeground, ...sizes.xs, fontWeight: "600", width: "28%", paddingVertical: 8, paddingLeft: 12 },
  borderedRow2: { borderBottomWidth: 1, borderColor: alpha(colors.border, 0.6), flexDirection: "row" },
  grow: { ...sizes.sm, width: "48%", paddingVertical: 6, paddingRight: 8 },
  muted2: { color: colors.mutedForeground, fontStyle: "italic" },
  grow2: { width: "24%", paddingVertical: 6 },
  numericMuted: { ...sizes.sm,  textAlign: "right", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground },
  numericMuted2: { ...sizes.sm,  textAlign: "right", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, width: "28%", paddingVertical: 6, paddingLeft: 12 },
  borderedRow3: { borderBottomWidth: 1, borderColor: alpha(colors.border, 0.4), flexDirection: "row" },
  xsMuted: { ...sizes.xs, color: colors.mutedForeground, width: "48%", paddingVertical: 4, paddingLeft: 16, paddingRight: 8 },
  grow3: { width: "24%", paddingVertical: 4 },
  numericXsMuted: { textAlign: "right", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
  numericXsMuted2: { ...sizes.xs, textAlign: "right", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, width: "28%", paddingVertical: 4, paddingLeft: 12 },
  stack3: { paddingLeft: 4, gap: 4 },
  smallForeground: { color: colors.foreground, ...sizes.sm },
  stack4: { gap: 6 },
  numericMuted3: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs, marginTop: 24, paddingTop: 12, borderTopWidth: 1, borderColor: colors.border },
  tinyFaint: { textAlign: "right",  color: alpha(colors.foreground, 0.7), fontSize: 11, lineHeight: 16.5 },
});
