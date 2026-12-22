import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { Link, useNavigate, useParams } from "@/ui/router";
import { ChevronLeft, ChevronRight } from "@/ui/icons";
import { EvidenceCoverage } from "@/components/library/EvidenceCoverage";
import { meanConfidence, topMark } from "@/domain/logic/sessionMetrics";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { useReadiness } from "@/presentation/hooks/useReadiness";
import { useHelpRequests, usePerformanceEvents, usePerformanceLinks } from "@/presentation/hooks/useEntities";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { BpmTimelineChart } from "@/components/library/BpmTimelineChart";
import { Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";


/** What the log holds for one programme piece: coverage, latest ratings and tempi with dates, sessions and questions. */
export default function ReadinessPage() {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const params = useParams();
  const eventId = Number(params.id);
  const itemId = Number(params.itemId);
  const { ready, itemsById, sessionsOf, evidenceFor } = useReadiness([itemId]);
  const help = useHelpRequests();
  const events = usePerformanceEvents();
  const links = usePerformanceLinks();

  const item = itemsById.get(itemId);
  const ordered = useMemo(() => sessionsOf(itemId).toSorted((a, b) => b.date.localeCompare(a.date)), [sessionsOf, itemId]);

  if (!ready || help === undefined || events === undefined || links === undefined) return <View style={styles.panel} />;
  if (!item || item.deletedAt || !events.some(event => event.id === eventId) || !links.some(link => link.eventId === eventId && link.itemId === itemId)) return <EmptyState title={t("readiness.notFound")} cta={{ label: t("event.back"), icon: ChevronLeft, onPress: () => navigate("/library/repertoire?tab=performances") }} />;

  const ev = evidenceFor(item);

  const itemHelp = help.filter((h) => h.itemId === itemId);

  return (
    <View style={styles.padded}>
      <Link to={`/library/events/${eventId}`} style={styles.row} textStyle={styles.smallMediumPrimary}>
        <ChevronLeft />{t("readiness.back")}
      </Link>
      <PageHeader title={t("readiness.title", { title: item.title })} />

      <Text style={styles.numericSmallMuted}><EvidenceCoverage evidence={ev} /></Text>

      <View style={styles.stack}>
        <View>
          <SectionHeader title={t("drilldown.timeline")} />
          <BpmTimelineChart sessions={ordered} targetBpm={item.targetBpm} targetNoteVal={item.noteVal} />
        </View>

        <View>
          <SectionHeader title={t("drilldown.masterySources")} />
          {ev.total === 0 ? (<Text style={styles.smallMuted}>{t("drilldown.noSegments")}</Text>) : (<Rows style={styles.ruled} role="list">
              {ev.sections.map((s) => (
                <View key={s.segmentId} role="listitem">
                  <Link to={`/library/item/${itemId}/segment/${s.segmentId}`} style={styles.row2}>
                    <View style={styles.grow}>
                      <Text style={styles.smallMedium}>{s.label}</Text>
                      <Text style={styles.numericXsMuted}>
                        {s.lastConfidence
                          ? t("drilldown.lastRated", { value: s.lastConfidence.value, date: formatDate(s.lastConfidence.date, lang, "dayMonth") })
                          : s.lastStudied ? t("evidence.noRating") : t("evidence.never")}
                        {s.lastTempo ? ` · ${t("evidence.lastTempo", { tempo: tempoLabel(s.lastTempo.noteVal, s.lastTempo.bpm), date: formatDate(s.lastTempo.date, lang, "dayMonth") })}` : ""}
                      </Text>
                      {s.lastAssisted && <Text style={styles.numericXsMuted}>
                        {t("methods.withMethodsResult", { tempo: tempoLabel(s.lastAssisted.noteVal, s.lastAssisted.bpm) })} · {formatDate(s.lastAssisted.date, lang, "dayMonth")}{s.lastAssisted.methods.length ? ` · ${s.lastAssisted.methods.join(", ")}` : ""}
                      </Text>}
                    </View>
                    <ChevronRight color={colors.mutedForeground} />
                  </Link>
                </View>
              ))}
            </Rows>)}
        </View>

        <View>
          <SectionHeader title={t("evidence.best")} />
          <Rows style={styles.ruled} role="list">
            {ev.best.length === 0 ? <Text style={styles.numericSmallMuted2} role="listitem">—</Text> : ev.best.map((b) => (
              <Text key={b.noteVal} style={styles.numericSmall} role="listitem">{tempoLabel(b.noteVal, b.bpm)} · {formatDate(b.date, lang, "medium")}</Text>
            ))}
          </Rows>
          {item.targetBpm ? <Text style={styles.xsMuted}>{t("evidence.target", { tempo: tempoLabel(item.noteVal, item.targetBpm) })}</Text> : null}
        </View>

        <View>
          <SectionHeader title={t("drilldown.sessions", { count: ordered.length })} />
          {ordered.length === 0 ? (<Text style={styles.smallMuted}>{t("drilldown.noSessions")}</Text>) : (<Rows style={styles.ruled} role="list">
              {ordered.slice(0, 20).map((s) => (
                <View key={s.id} role="listitem">
                  <Link to={`/sessions/${s.id}`} style={styles.row2}>
                    <View style={styles.grow}>
                      <View style={styles.rowBetween}>
                        <Text style={styles.numericSmall2}>{formatDate(s.date, lang, "medium")}</Text>
                        {topMark(s.marks)?.bpm ? <Text style={styles.numericXs}>{tempoLabel(topMark(s.marks)!.noteVal, topMark(s.marks)!.bpm!)}</Text> : null}
                      </View>
                      <Text style={styles.xsMuted2}>
                        {meanConfidence(s.marks) !== undefined ? confidenceLabel(meanConfidence(s.marks)!) : t("drilldown.noConfidence")}
                      </Text>
                      {s.notes && <Text style={styles.xsMuted2} numberOfLines={2}>{s.notes}</Text>}
                    </View>
                    <ChevronRight color={colors.mutedForeground} />
                  </Link>
                </View>
              ))}
            </Rows>)}
        </View>

        <View>
          <SectionHeader title={t("drilldown.helpRequests", { count: itemHelp.length })} />
          {itemHelp.length === 0 ? (<Text style={styles.smallMuted}>{t("drilldown.noHelpRequests")}</Text>) : (<Rows style={styles.ruled} role="list">
              {itemHelp.map((q) => (
                <View key={q.id} style={styles.padded2} role="listitem">
                  <Text style={styles.small}>{q.question}</Text>
                  {q.answer && <Text style={styles.xsMuted3}>{q.answer}</Text>}
                </View>
              ))}
            </Rows>)}
          <Link to={`/library/item/${itemId}?tab=questions`} style={styles.row3} textStyle={styles.smallMediumPrimary}>{t("readiness.openQuestions")}</Link>
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  padded: { paddingBottom: 96 },
  row: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  numericSmallMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.sm, marginBottom: 32 },
  stack: { gap: 40 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, borderTopWidth: 1, borderColor: colors.border, paddingVertical: 16 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  row2: { minHeight: 48, alignItems: "center", paddingVertical: 12, flexDirection: "row", gap: 12 },
  grow: { flex: 1 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
  numericSmallMuted2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, color: colors.mutedForeground, paddingVertical: 12 },
  numericSmall: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, paddingVertical: 12 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, marginTop: 8 },
  rowBetween: { alignItems: "baseline", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  numericSmall2: { ...sizes.sm, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], flexShrink: 1 },
  numericXs: { ...sizes.xs, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], flexShrink: 1 },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs },
  padded2: { paddingVertical: 12 },
  small: { ...sizes.sm },
  xsMuted3: { color: colors.mutedForeground, ...sizes.xs, marginTop: 4 },
  row3: { marginTop: 12, minHeight: 44, alignItems: "center", flexDirection: "row", alignSelf: "flex-start" },
});
