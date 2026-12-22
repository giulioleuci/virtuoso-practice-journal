import { useCallback, useRef, useState, type ComponentRef } from "react";
import { FileDown, Loader2 } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { Button } from "@/components/ui/button";
import { captureRef } from "react-native-view-shot";
import { StyleSheet, View } from "react-native";
import { escapeHtml, sharePdf } from "@/lib/print";
import { formatDate, dayKey, shiftDay, today } from "@/lib/date";
import type { ProgressFilterLabels } from "@/components/diary/ProgressDashboard";
import { useSessionCount, useSessionsInRange } from "@/presentation/hooks/useEntities";
import { useI18n } from "@/lib/i18n";

import { PageHeader } from "@/components/shared/PageHeader";
import { FilterPanel, FilterDateRange } from "@/components/shared/FilterPanel";
import { ProgressTabs } from "@/components/shared/ProgressTabs";
import { StatsDashboard } from "@/components/diary/StatsDashboard";
import { ProgressDashboard } from "@/components/diary/ProgressDashboard";
import { Text } from "@/ui/elements";
import { alpha, colors, radius } from "@/ui/theme";

/** Practice analytics: charts and trends, separate from the chronological session log. */
export default function Analytics() {
  const { t, lang } = useI18n();
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");

  const ref = useRef<ComponentRef<typeof View>>(null);
  const [labels, setLabels] = useState<ProgressFilterLabels>({ weeks: 12 });
  const [busy, setBusy] = useState(false);
  const onFilters = useCallback((f: ProgressFilterLabels) => setLabels(f), []);
  const exportPdf = async () => {
    if (!ref.current || busy) return;
    setBusy(true);
    try {
      const all = t("common.all");
      const lines = [
        `${t("analytics.pdfPeriod")}: ${from ? formatDate(from, lang) : "…"} – ${to ? formatDate(to, lang) : "…"}`,
        `${t("common.subject")}: ${labels.subject ?? all}`,
        `${t("progress.item")}: ${labels.item ?? t("progress.allItems")}`,
        `${t("progress.segment")}: ${labels.segment ?? t("progress.allSegments")}`,
        `${t("analytics.pdfWeeks")}: ${labels.weeks}`,
      ];
      const image = await captureRef(ref, { format: "png", result: "data-uri" });
      await sharePdf(`<h1>${t("analytics.title")}</h1>${lines.map((line) => `<p>${escapeHtml(line)}</p>`).join("")}<img src="${image}">`, `analytics-${dayKey(new Date())}.pdf`);
      toast.success(t("analytics.pdfDone"));
    } catch {
      toast.error(t("analytics.pdfError"));
    } finally {
      setBusy(false);
    }
  };

  // The charts draw 90 days at most: older sessions are only counted.
  const since = shiftDay(to && to < today() ? to : today(), -89);
  const sessions = useSessionsInRange(from > since ? from : since, to || undefined);
  const total = useSessionCount(from || undefined, to || undefined);

  return (
    <View style={styles.padded}>
      <PageHeader
        title={t("nav.progress")}

        actions={<Button variant="outline" onPress={exportPdf} disabled={busy} aria-label={t("analytics.exportPdf")}>
            {busy ? <Loader2 spin /> : <FileDown />}
            <Text style={styles.box}>{t("analytics.exportPdfShort")}</Text>
          </Button>} />
      <ProgressTabs />

      <FilterPanel filters={[
        ...(from ? [{ key: "from", label: `${t("common.from")}: ${formatDate(from, lang)}`, onRemove: () => setFrom("") }] : []),
        ...(to ? [{ key: "to", label: `${t("common.to")}: ${formatDate(to, lang)}`, onRemove: () => setTo("") }] : []),
      ]} onReset={() => { setFrom(""); setTo(""); }}>
        <FilterDateRange from={from} to={to} onFromChange={setFrom} onToChange={setTo} />
      </FilterPanel>
      <View ref={ref} collapsable={false} style={styles.panel}>
      {sessions === undefined || total === undefined ? <View style={styles.panel2} /> : <StatsDashboard from={from || undefined} to={to || undefined} sessions={sessions} total={total} />}

      <ProgressDashboard from={from || undefined} to={to || undefined} onFiltersChange={onFilters} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  box: { flexShrink: 1 },
  panel: { backgroundColor: colors.background },
  panel2: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160 },
});
