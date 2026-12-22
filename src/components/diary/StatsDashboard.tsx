import { color } from "@/ui/theme";
import { useMemo, useState } from "react";
import type { Session } from "@/domain/entities/session";
import { useI18n } from "@/lib/i18n";
import { formatDate, getDefaultWeekStartsOn, today } from "@/lib/date";
import { sessionActivity } from "@/lib/domain/analytics";
import { practiceStats, shareBy } from "@/domain/logic/practiceStats";
import { useProfile } from "@/presentation/hooks/useEntities";
import { cn } from "@/lib/utils";
import { ChartData } from "@/components/shared/ChartData";
import { Section, Div, P, Span, Button, Ul, Li } from "@/ui/html";
import Svg, { Path, Circle } from "react-native-svg";

interface Props {
  from?: string;
  to?: string;
  /** At least the days drawn: the last 12 weeks, or the last 90 days of the range. */
  sessions: Session[];
  /** Sessions of the whole period, when `sessions` holds only its last days. */
  total?: number;
}

export function StatsDashboard({ from, to, sessions, total }: Props) {
  const { t, lang } = useI18n();
  const hasRange = !!(from || to);
  const profile = useProfile();
  const [shareKind, setShareKind] = useState<"subject" | "item">("subject");
  const { daily, recent: spark, weeks: heatmap, thisWeek: totalWeek, total: rangeCount, span } = useMemo(() => sessionActivity(sessions, from, to, today()), [sessions, from, to]);

  const stats = useMemo(() => practiceStats(sessions, span.from, span.to), [sessions, span]);
  const share = useMemo(() => shareBy(sessions.filter((s) => s.date >= span.from && s.date <= span.to),
    (s) => { const name = shareKind === "subject" ? s.snapshot?.subjectName : s.snapshot?.itemTitle; return name ? { key: name, label: name } : undefined; }), [sessions, span, shareKind]);
  const weekStart = profile?.weekStartsOn ?? getDefaultWeekStartsOn(lang);
  const weekdays = Array.from({ length: 7 }, (_, i) => (weekStart + i) % 7);
  const weekdayMax = Math.max(1, ...stats.weekdays);
  const shareTotal = share.reduce((n, row) => n + row.sessions, 0);
  const minutes = stats.minutes;
  const max = Math.max(1, ...spark.map(day => day.count));
  const width = 220, height = 36, step = width / Math.max(1, spark.length - 1);
  const path = spark.map((day, index) => `${index === 0 ? "M" : "L"}${(index * step).toFixed(1)},${(height - (Math.max(0, day.count) / max) * height).toFixed(1)}`).join(" ");
  const heatColor = (count: number) => count < 0 ? "transparent" : count === 0 ? color("muted") : color("primary", 0.25 + Math.min(1, count / 4) * 0.65);
  const sparkLabel = hasRange ? t("stats.daysWindow", { count: spark.length }) : t("stats.last14Days");
  const heatLabel = hasRange ? t("stats.daysWindow", { count: daily.length }) : t("stats.last12Weeks");

  return (
    <Section className="space-y-4 border-y border-border py-5">
      <Div className="grid max-w-lg grid-cols-2 gap-6 divide-x divide-border py-3">
        <Stat label={t("stats.thisWeek")} value={totalWeek} sub={t("stats.sessions")} />
        <Stat label={t(hasRange ? "stats.inRange" : "stats.allTime")} value={total ?? rangeCount} />
      </Div>
      <Div className="grid max-w-lg grid-cols-2 gap-x-6 gap-y-4 min-[480px]:grid-cols-3">
        <Stat label={t("stats.perActiveDay")} value={stats.sessionsPerActiveDay?.toFixed(1) ?? "—"} />
        <Stat label={t("stats.bestDay")} value={stats.bestDay?.sessions ?? "—"} sub={stats.bestDay && formatDate(stats.bestDay.date, lang, "medium")} />
        {minutes && <>
          <Stat label={t("stats.minutes")} value={Math.round(minutes.total)} />
          <Stat label={t("stats.minutesPerDay")} value={Math.round(minutes.perDay)} />
          <Stat label={t("stats.minutesPerActiveDay")} value={Math.round(minutes.perActiveDay)} />
        </>}
      </Div>
      <Div>
        <P className="mb-1 text-xs uppercase tracking-wider text-muted-foreground">{sparkLabel}</P>
        <Div aria-hidden="true" className="h-10 w-full">
        <Svg width="100%" height="100%" viewBox={`0 0 ${width} ${height}`} preserveAspectRatio="none">
          <Path d={path} fill="none" stroke={color("primary")} strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
          {spark.map((day, index) => <Circle key={day.key} cx={index * step} cy={height - (Math.max(0, day.count) / max) * height} r={day.count > 0 ? 1.6 : 0} fill={color("primary")} />)}
        </Svg>
        </Div>
      </Div>
      <Div>
        <P className="mb-1 text-xs uppercase tracking-wider text-muted-foreground">{heatLabel}</P>
        <Div className="flex gap-[3px]" aria-hidden="true">
          {heatmap.map((column, index) => <Div key={index} className="flex min-w-0 flex-1 flex-col gap-[3px]">
            {column.map((cell, row) => <Div key={cell?.key ?? row} title={cell ? `${formatDate(cell.key, lang, "medium")} · ${Math.max(0, cell.count)} ${t("stats.sessions")}` : undefined} className="h-4 w-full rounded-[2px]" style={{ backgroundColor: heatColor(cell?.count ?? -1) }} />)}
          </Div>)}
        </Div>
        <ChartData label={heatLabel} valueLabel={t("stats.sessions")} points={daily.filter(day => day.count >= 0).map(day => ({ label: formatDate(day.key, lang, "medium"), y: day.count, href: `/history?from=${day.key}&to=${day.key}` }))} />
      </Div>
      <Div>
        <P className="mb-2 text-xs uppercase tracking-wider text-muted-foreground">{t("stats.byWeekday")}</P>
        <Div className="flex h-16 items-end gap-2" aria-hidden="true">
          {weekdays.map((day) => <Div key={day} className="flex h-full min-w-0 flex-1 items-end"><Div className="w-full rounded-sm bg-primary/70" style={{ height: `${(stats.weekdays[day] / weekdayMax) * 100}%`, minHeight: stats.weekdays[day] ? 2 : 0 }} /></Div>)}
        </Div>
        <Div className="mt-1 flex gap-2 text-[0.6875rem] text-muted-foreground" aria-hidden="true">{weekdays.map((day) => <Span key={day} className="min-w-0 flex-1 truncate text-center">{t(`weekday.${day}`).slice(0, 3)}</Span>)}</Div>
        <ChartData label={t("stats.byWeekday")} valueLabel={t("stats.sessions")} points={weekdays.map((day) => ({ label: t(`weekday.${day}`), y: stats.weekdays[day] }))} />
      </Div>
      {!!share.length && <Div>
        <Div className="mb-2 flex items-center justify-between gap-2">
          <P className="text-xs uppercase tracking-wider text-muted-foreground">{t("stats.share")}</P>
          <Div className="flex gap-1">
            {(["subject", "item"] as const).map((kind) => (
              <Button key={kind} type="button" aria-pressed={shareKind === kind} onClick={() => setShareKind(kind)}
                className={cn("min-h-11 rounded-sm px-3 text-xs", shareKind === kind ? "bg-secondary font-medium text-foreground" : "text-muted-foreground hover:text-foreground")}>
                {t(kind === "subject" ? "stats.bySubject" : "stats.byItem")}
              </Button>
            ))}
          </Div>
        </Div>
        <Ul className="divide-y divide-border">
          {share.map((row) => (
            <Li key={row.key} className="space-y-1 py-2">
              <Div className="flex items-baseline justify-between gap-3 text-sm"><Span className="min-w-0 truncate">{row.key === "other" ? t("stats.other") : row.label}</Span><Span className="shrink-0 font-numeric tabular-nums text-muted-foreground">{row.sessions} · {Math.round(row.sessions / shareTotal * 100)}%</Span></Div>
              <Div className="h-1.5 rounded-full bg-muted"><Div className="h-full rounded-full bg-primary/70" style={{ width: `${row.sessions / shareTotal * 100}%` }} /></Div>
            </Li>
          ))}
        </Ul>
      </Div>}
    </Section>
  );
}

function Stat({ label, value, sub }: { label: string; value: number | string; sub?: string }) {
  return <Div>
    <Div className="font-numeric text-2xl tabular-nums leading-none">{value}</Div>
    <Div className="mt-1 text-xs uppercase tracking-wider text-muted-foreground">{label}</Div>
    {sub && <Div className="text-xs italic text-muted-foreground">{sub}</Div>}
  </Div>;
}
