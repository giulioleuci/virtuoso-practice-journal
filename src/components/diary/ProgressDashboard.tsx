import { useEffect, useMemo, useState } from "react";
import { Bar, BarChart, CartesianGrid, Line, LineChart, ResponsiveContainer, XAxis, YAxis } from "recharts";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";

import { weeklyProgress, type ProgressWeek } from "@/domain/logic/progress";
import { useI18n } from "@/lib/i18n";
import { ChartData } from "@/components/shared/ChartData";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { addDays, dayKey, formatDate, parseDayKey } from "@/lib/date";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { useOnChange } from "@/hooks/useOnChange";

const WEEK_OPTIONS = [4, 12, 26] as const;

export interface ProgressFilterLabels { subject?: string; item?: string; segment?: string; weeks: number }

export function ProgressDashboard({ from, to, onFiltersChange }: { from?: string; to?: string; onFiltersChange?: (f: ProgressFilterLabels) => void }) {
  const { t, lang } = useI18n();
  const sessions = usePresentationRead("sessions.all");
  const tasks = usePresentationRead("tasks.all");
  const subjects = usePresentationRead("subjects.active");
  const [subjectId, setSubjectId] = useState<number | undefined>();
  const [weeks, setWeeks] = useState<number>(12);
  const [back, setBack] = useState(0);
  const library = usePresentationRead("library.active");
  const segments = usePresentationRead("segments.active");
  const [itemId, setItemId] = useState<number | undefined>();
  const [segmentId, setSegmentId] = useState<number | undefined>();
  const items = useMemo(() => (library ?? []).filter((i) => subjectId == null || i.subjectId === subjectId).sort((a, b) => a.title.localeCompare(b.title)), [library, subjectId]);
  const itemSegments = useMemo(() => (segments ?? []).filter((x) => itemId != null && x.itemId === itemId), [segments, itemId]);
  useEffect(() => {
    onFiltersChange?.({
      subject: subjects?.find((x) => x.id === subjectId)?.name,
      item: library?.find((x) => x.id === itemId)?.title,
      segment: segments?.find((x) => x.id === segmentId)?.label,
      weeks,
    });
  }, [onFiltersChange, subjects, library, segments, subjectId, itemId, segmentId, weeks]);
  useOnChange([subjectId, itemId, segmentId, weeks], () => setBack(0));
  const end = dayKey(addDays(parseDayKey(to || dayKey(new Date())), -back * weeks * 7));
  const pickSubject = (id?: number) => { setSubjectId(id); setItemId(undefined); setSegmentId(undefined); };

  const data = useMemo(
    () =>
      weeklyProgress(sessions ?? [], (tasks ?? []).map((x) => ({ id: x.id, subjectId: x.subjectId, itemId: x.itemId, plan: x.plan })), { subjectId, itemId, segmentId, from, to }, weeks, end)
        .map((w) => ({ ...w, label: w.weekKey.slice(5) })),
    [sessions, tasks, subjectId, itemId, segmentId, from, to, weeks, end],
  );

  if ([sessions, tasks, subjects, library, segments].some(value => value === undefined)) return <div className="paper-skeleton h-40" />;
  const earliest = (sessions ?? []).reduce((min, s) => s.date < min ? s.date : min, "9999-12-31");
  const start = dayKey(addDays(parseDayKey(end), -(weeks * 7 - 1)));

  return (
    <section className="space-y-4">
      <FilterPanel lead={<div className="space-y-1">
        <p className="text-sm">{t("progress.subtitle")}</p>
      </div>} filters={[
        ...(subjectId != null ? [{ key: "subject", label: `${t("common.subject")}: ${subjects?.find(s => s.id === subjectId)?.name ?? subjectId}`, onRemove: () => pickSubject(undefined) }] : []),
        ...(itemId != null ? [{ key: "item", label: library?.find(i => i.id === itemId)?.title ?? String(itemId), onRemove: () => { setItemId(undefined); setSegmentId(undefined); } }] : []),
        ...(segmentId != null ? [{ key: "segment", label: segments?.find(s => s.id === segmentId)?.label ?? String(segmentId), onRemove: () => setSegmentId(undefined) }] : []),
        ...(weeks !== 12 ? [{ key: "weeks", label: t("progress.weeks", { count: weeks }), onRemove: () => setWeeks(12) }] : []),
      ]} onReset={() => { pickSubject(undefined); setWeeks(12); }}>
        <FilterSelect label={t("common.subject")} value={subjectId == null ? "all" : String(subjectId)} onChange={value => pickSubject(value === "all" ? undefined : Number(value))} options={[{ value: "all", label: t("library.allSubjects") }, ...(subjects ?? []).map(s => ({ value: String(s.id), label: s.name }))]} />
        <FilterSelect label={t("progress.item")} value={itemId == null ? "all" : String(itemId)} onChange={value => { setItemId(value === "all" ? undefined : Number(value)); setSegmentId(undefined); }} options={[{ value: "all", label: t("progress.allItems") }, ...items.map(i => ({ value: String(i.id), label: i.title }))]} />
        {itemId != null && itemSegments.length > 0 && <FilterSelect label={t("progress.segment")} value={segmentId == null ? "all" : String(segmentId)} onChange={value => setSegmentId(value === "all" ? undefined : Number(value))} options={[{ value: "all", label: t("progress.allSegments") }, ...itemSegments.map(s => ({ value: String(s.id), label: s.label }))]} />}
        <FilterSelect label={t("analytics.pdfWeeks")} value={String(weeks)} onChange={value => setWeeks(Number(value))} options={WEEK_OPTIONS.map(n => ({ value: String(n), label: t("progress.weeks", { count: n }) }))} />
      </FilterPanel>
      <div className="flex items-center justify-between gap-2">
        <Button type="button" variant="ghost" size="icon" className="h-11 w-11" disabled={end < earliest} onClick={() => setBack(back + 1)} aria-label={t("progress.previousPeriod")}><ChevronLeft /></Button>
        <p className="font-numeric text-sm tabular-nums text-muted-foreground">{formatDate(start, lang, "medium")} – {formatDate(end, lang, "medium")}</p>
        <Button type="button" variant="ghost" size="icon" className="h-11 w-11" disabled={back === 0} onClick={() => setBack(back - 1)} aria-label={t("progress.nextPeriod")}><ChevronRight /></Button>
      </div>
      <ChartCard title={t("progress.confidence")} data={data} dataKey="confidence" kind="line" domain={[1, 5]} />
      <ChartCard title={t("progress.mood")} data={data} dataKey="mood" kind="line" domain={[1, 5]} />
      <ChartCard title={t("progress.focus")} data={data} dataKey="focus" kind="line" domain={[1, 5]} />
      <ChartCard title={t("progress.relaxation")} data={data} dataKey="relaxation" kind="line" domain={[1, 5]} />
      <p className="text-xs italic text-muted-foreground">{t("progress.contextHint")}</p>
      <ChartCard title={t("progress.consistency")} data={data} dataKey="activeDays" kind="bar" domain={[0, 7]} />
      <ChartCard title={t("progress.goals")} data={data} dataKey="goalRate" kind="line" domain={[0, 100]} unit="%" />
      {itemId != null ? (
        <ChartCard title={`${t("progress.bpm")} · ${t("note.quarter")}`} data={data} dataKey="bpm" kind="line" />
      ) : (
        <p className="text-xs text-muted-foreground italic text-center">{t("progress.bpmHint")}</p>
      )}
    </section>
  );
}

type Row = ProgressWeek & { label: string };

function ChartCard({ title, data, dataKey, kind, domain, unit }: { title: string; data: Row[]; dataKey: keyof ProgressWeek; kind: "line" | "bar"; domain?: [number, number]; unit?: string }) {
  const { t, lang } = useI18n();
  const values = data.map((d) => d[dataKey]).filter((v): v is number => typeof v === "number" && Number.isFinite(v));
  const latest = values.at(-1);
  const axis = { fontSize: 10, fill: "hsl(var(--muted-foreground))" };
  return (
    <div className="space-y-2 border-t border-border pt-4">
      <div className="flex items-baseline justify-between">
        <div className="text-xs uppercase tracking-wider text-muted-foreground">{title}</div>
        <div className="font-numeric text-lg">{latest != null ? `${Math.round(latest * 10) / 10}${unit ?? ""}` : "—"}</div>
      </div>
      {values.length === 0 ? (
        <p className="text-xs text-muted-foreground italic py-6 text-center">{t("progress.noData")}</p>
      ) : (
        <div className="h-36" aria-hidden="true">
          <ResponsiveContainer width="100%" height="100%">
            {kind === "line" ? (
              <LineChart accessibilityLayer={false} data={data} margin={{ top: 4, right: 4, left: 0, bottom: 0 }}>
                <CartesianGrid stroke="hsl(var(--border))" strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" tick={axis} interval="preserveStartEnd" />
                <YAxis tick={axis} domain={domain ?? ["auto", "auto"]} allowDecimals={false} />
                <Line type="monotone" dataKey={dataKey} stroke="hsl(var(--primary))" strokeWidth={2} dot={{ r: 2 }} connectNulls />
              </LineChart>
            ) : (
              <BarChart accessibilityLayer={false} data={data} margin={{ top: 4, right: 4, left: 0, bottom: 0 }}>
                <CartesianGrid stroke="hsl(var(--border))" strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" tick={axis} interval="preserveStartEnd" />
                <YAxis tick={axis} domain={domain} allowDecimals={false} />
                <Bar dataKey={dataKey} fill="hsl(var(--primary) / 0.7)" radius={[3, 3, 0, 0]} />
              </BarChart>
            )}
          </ResponsiveContainer>
        </div>
      )}
      <ChartData label={title} valueLabel={`${title}${unit ? ` (${unit})` : ""}`} points={data.map(row => { const value = row[dataKey]; return { label: formatDate(row.weekKey, lang, "medium"), y: typeof value === "number" ? value : null }; })} />
    </div>
  );
}
