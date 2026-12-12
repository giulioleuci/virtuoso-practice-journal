import { useMemo, useState } from "react";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import type { Session } from "@/domain/entities/session";
import { useI18n } from "@/lib/i18n";
import { addDays, dayKey, formatDate, getDefaultWeekStartsOn, parseDayKey } from "@/lib/date";
import { practiceStats, shareBy } from "@/domain/logic/practiceStats";
import { useProfile } from "@/presentation/hooks/useEntities";
import { cn } from "@/lib/utils";
import { ChartData } from "@/components/shared/ChartData";

interface Props {
  from?: string;
  to?: string;
  sessions?: Session[];
}

export function StatsDashboard({ from, to, sessions: sessionsProp }: Props = {}) {
  const { t, lang } = useI18n();
  const liveSessions = usePresentationRead("sessions.all");
  const sessions = sessionsProp ?? liveSessions;
  const hasRange = !!(from || to);
  const profile = useProfile();
  const [shareKind, setShareKind] = useState<"subject" | "item">("subject");
  const { daily, spark, heatmap, totalWeek, rangeCount, span } = useMemo(() => {
    const selected = (sessions ?? []).filter(session => (!from || session.date >= from) && (!to || session.date <= to));
    const counts = new Map<string, number>();
    for (const session of selected) counts.set(session.date, (counts.get(session.date) ?? 0) + 1);
    const today = dayKey(new Date());
    const end = parseDayKey(to || today);
    const start = hasRange
      ? parseDayKey(from && from > dayKey(addDays(end, -89)) ? from : dayKey(addDays(end, -89)))
      : addDays(end, -83);
    const daily: { key: string; count: number }[] = [];
    for (let day = start; day <= end; day = addDays(day, 1)) {
      const key = dayKey(day);
      daily.push({ key, count: key > today ? -1 : counts.get(key) ?? 0 });
    }
    const offset = (start.getDay() + 6) % 7;
    const padded = [...Array.from({ length: offset }, () => null), ...daily];
    const heatmap = Array.from({ length: Math.ceil(padded.length / 7) }, (_, index) => padded.slice(index * 7, index * 7 + 7));
    const monday = addDays(parseDayKey(today), -((parseDayKey(today).getDay() + 6) % 7));
    let totalWeek = 0;
    for (let day = monday; dayKey(day) <= today; day = addDays(day, 1)) totalWeek += counts.get(dayKey(day)) ?? 0;
    return { daily, spark: hasRange ? daily : daily.slice(-14), heatmap, totalWeek, rangeCount: selected.length, span: { from: daily[0].key, to: daily[daily.length - 1].key } };
  }, [sessions, from, to, hasRange]);

  const stats = useMemo(() => practiceStats(sessions ?? [], span.from, span.to), [sessions, span]);
  const share = useMemo(() => shareBy((sessions ?? []).filter((s) => s.date >= span.from && s.date <= span.to),
    (s) => { const name = shareKind === "subject" ? s.snapshot?.subjectName : s.snapshot?.itemTitle; return name ? { key: name, label: name } : undefined; }), [sessions, span, shareKind]);
  if (sessions === undefined) return <div className="paper-skeleton h-40" />;
  const weekStart = profile?.weekStartsOn ?? getDefaultWeekStartsOn(lang);
  const weekdays = Array.from({ length: 7 }, (_, i) => (weekStart + i) % 7);
  const weekdayMax = Math.max(1, ...stats.weekdays);
  const shareTotal = share.reduce((n, row) => n + row.sessions, 0);
  const minutes = stats.minutes;
  const max = Math.max(1, ...spark.map(day => day.count));
  const width = 220, height = 36, step = width / Math.max(1, spark.length - 1);
  const path = spark.map((day, index) => `${index === 0 ? "M" : "L"}${(index * step).toFixed(1)},${(height - (Math.max(0, day.count) / max) * height).toFixed(1)}`).join(" ");
  const heatColor = (count: number) => count < 0 ? "transparent" : count === 0 ? "hsl(var(--muted))" : `hsl(var(--primary) / ${0.25 + Math.min(1, count / 4) * 0.65})`;
  const sparkLabel = hasRange ? t("stats.daysWindow", { count: spark.length }) : t("stats.last14Days");
  const heatLabel = hasRange ? t("stats.daysWindow", { count: daily.length }) : t("stats.last12Weeks");

  return (
    <section className="space-y-4 border-y border-border py-5">
      <div className="grid max-w-lg grid-cols-2 gap-6 divide-x divide-border py-3 [&>*+*]:pl-6">
        <Stat label={t("stats.thisWeek")} value={totalWeek} sub={t("stats.sessions")} />
        <Stat label={t(hasRange ? "stats.inRange" : "stats.allTime")} value={rangeCount} />
      </div>
      <div className="grid max-w-lg grid-cols-2 gap-x-6 gap-y-4 min-[480px]:grid-cols-3">
        <Stat label={t("stats.perActiveDay")} value={stats.sessionsPerActiveDay?.toFixed(1) ?? "—"} />
        <Stat label={t("stats.bestDay")} value={stats.bestDay?.sessions ?? "—"} sub={stats.bestDay && formatDate(stats.bestDay.date, lang, "medium")} />
        {minutes && <>
          <Stat label={t("stats.minutes")} value={Math.round(minutes.total)} />
          <Stat label={t("stats.minutesPerDay")} value={Math.round(minutes.perDay)} />
          <Stat label={t("stats.minutesPerActiveDay")} value={Math.round(minutes.perActiveDay)} />
        </>}
      </div>
      <div>
        <p className="mb-1 text-xs uppercase tracking-wider text-muted-foreground">{sparkLabel}</p>
        <svg aria-hidden="true" viewBox={`0 0 ${width} ${height}`} className="h-10 w-full" preserveAspectRatio="none">
          <path d={path} fill="none" stroke="hsl(var(--primary))" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
          {spark.map((day, index) => <circle key={day.key} cx={index * step} cy={height - (Math.max(0, day.count) / max) * height} r={day.count > 0 ? 1.6 : 0} fill="hsl(var(--primary))" />)}
        </svg>
      </div>
      <div>
        <p className="mb-1 text-xs uppercase tracking-wider text-muted-foreground">{heatLabel}</p>
        <div className="flex gap-[3px]" aria-hidden="true">
          {heatmap.map((column, index) => <div key={index} className="flex min-w-0 flex-1 flex-col gap-[3px]">
            {column.map((cell, row) => <div key={cell?.key ?? row} title={cell ? `${formatDate(cell.key, lang, "medium")} · ${Math.max(0, cell.count)} ${t("stats.sessions")}` : undefined} className="h-4 w-full rounded-[2px]" style={{ backgroundColor: heatColor(cell?.count ?? -1) }} />)}
          </div>)}
        </div>
        <ChartData label={heatLabel} valueLabel={t("stats.sessions")} points={daily.filter(day => day.count >= 0).map(day => ({ label: formatDate(day.key, lang, "medium"), y: day.count, href: `/history?from=${day.key}&to=${day.key}` }))} />
      </div>
      <div>
        <p className="mb-2 text-xs uppercase tracking-wider text-muted-foreground">{t("stats.byWeekday")}</p>
        <div className="flex h-16 items-end gap-2" aria-hidden="true">
          {weekdays.map((day) => <div key={day} className="flex h-full min-w-0 flex-1 items-end"><div className="w-full rounded-sm bg-primary/70" style={{ height: `${(stats.weekdays[day] / weekdayMax) * 100}%`, minHeight: stats.weekdays[day] ? 2 : 0 }} /></div>)}
        </div>
        <div className="mt-1 flex gap-2 text-[0.6875rem] text-muted-foreground" aria-hidden="true">{weekdays.map((day) => <span key={day} className="min-w-0 flex-1 truncate text-center">{t(`weekday.${day}`).slice(0, 3)}</span>)}</div>
        <ChartData label={t("stats.byWeekday")} valueLabel={t("stats.sessions")} points={weekdays.map((day) => ({ label: t(`weekday.${day}`), y: stats.weekdays[day] }))} />
      </div>
      {!!share.length && <div>
        <div className="mb-2 flex items-center justify-between gap-2">
          <p className="text-xs uppercase tracking-wider text-muted-foreground">{t("stats.share")}</p>
          <div className="flex gap-1">
            {(["subject", "item"] as const).map((kind) => (
              <button key={kind} type="button" aria-pressed={shareKind === kind} onClick={() => setShareKind(kind)}
                className={cn("min-h-11 rounded-sm px-3 text-xs", shareKind === kind ? "bg-secondary font-medium text-foreground" : "text-muted-foreground hover:text-foreground")}>
                {t(kind === "subject" ? "stats.bySubject" : "stats.byItem")}
              </button>
            ))}
          </div>
        </div>
        <ul className="divide-y divide-border">
          {share.map((row) => (
            <li key={row.key} className="space-y-1 py-2">
              <div className="flex items-baseline justify-between gap-3 text-sm"><span className="min-w-0 truncate">{row.key === "other" ? t("stats.other") : row.label}</span><span className="shrink-0 font-numeric tabular-nums text-muted-foreground">{row.sessions} · {Math.round(row.sessions / shareTotal * 100)}%</span></div>
              <div className="h-1.5 rounded-full bg-muted"><div className="h-full rounded-full bg-primary/70" style={{ width: `${row.sessions / shareTotal * 100}%` }} /></div>
            </li>
          ))}
        </ul>
      </div>}
    </section>
  );
}

function Stat({ label, value, sub }: { label: string; value: number | string; sub?: string }) {
  return <div>
    <div className="font-numeric text-2xl tabular-nums leading-none">{value}</div>
    <div className="mt-1 text-xs uppercase tracking-wider text-muted-foreground">{label}</div>
    {sub && <div className="text-xs italic text-muted-foreground">{sub}</div>}
  </div>;
}
