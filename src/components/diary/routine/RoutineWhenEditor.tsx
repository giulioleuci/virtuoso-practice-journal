import { useMemo } from "react";
import { Copy } from "lucide-react";
import { Button } from "@/components/ui/button";
import { MonthPreview } from "@/components/schedule/MonthPreview";
import { NumberStepper } from "@/components/schedule/NumberStepper";
import { WeekdayPicker } from "@/components/schedule/WeekdayPicker";
import { addDays, dayKey, parseDayKey } from "@/lib/date";
import { cn } from "@/lib/utils";
import { DAYS, MAX_PER_CELL, WEEKDAYS, type RoutineDraft } from "./useRoutineDraft";

/** Sheet content: the study days, how many of each group per day, and the days that result. */
export function RoutineWhenEditor({ d }: { d: RoutineDraft }) {
  const { t, groups, activeDays, activeDay, perDay, single, regular, firstDay } = d;
  const dates = useMemo(() => {
    const out = new Set<string>(), start = parseDayKey(d.startDate);
    for (let i = 0; i < d.weeks * 7; i++) { const day = addDays(start, i); if (activeDays.includes(day.getDay())) out.add(dayKey(day)); }
    return out;
  }, [d.startDate, d.weeks, activeDays]);

  return (
    <>
      <WeekdayPicker label={t("routine.studyDays")} days={activeDays} onToggle={d.setDayOn} />
      <div className="flex flex-wrap gap-2">
        <Button type="button" size="sm" variant="outline" className="min-h-11" onClick={() => DAYS.forEach((day) => d.setDayOn(day, WEEKDAYS.includes(day)))}>{t("quick.repeat.weekdays")}</Button>
      </div>
      <p className="text-xs text-muted-foreground">{t("routine.dayHint")}</p>

      {perDay !== undefined ? (
        <div className="flex flex-wrap items-center gap-3">
          <span className="text-sm font-medium">{t("routine.perDay")}</span>
          <NumberStepper value={perDay} min={1} max={MAX_PER_CELL} label={t("routine.perDay")} lessLabel={t("routine.lessOne", { group: single!.name })} moreLabel={t("routine.moreOne", { group: single!.name })} onChange={d.setPerDay} />
        </div>
      ) : regular ? (
        <p className="text-sm tabular-nums">{t("routine.perDayFixed", { n: d.dayTotal(firstDay) })}</p>
      ) : activeDays.length > 0 && (
        <div className="space-y-2">
          <p className="text-sm text-muted-foreground">{t("routine.irregularWeek")}</p>
          <ul className="text-sm tabular-nums">{activeDays.map((day) => <li key={day}>{d.dayName(day)}: {d.dayTotal(day)}</li>)}</ul>
          <Button type="button" size="sm" variant="outline" className="min-h-11" onClick={() => d.setUniformOpen(true)}>{t("routine.uniformize")}</Button>
        </div>
      )}

      <section className="space-y-3 border-t border-border pt-4">
        <h3 className="font-serif text-xl font-semibold">{t("routine.customizeWeek")}</h3>
        <div role="tablist" aria-label={t("routine.dayTabs")} className="grid grid-cols-7 gap-0.5 border-b border-border">
          {DAYS.map((day) => (
            <button key={day} type="button" role="tab" id={`day-tab-${day}`} aria-selected={activeDay === day} aria-controls={`day-panel-${day}`} onClick={() => d.setActiveDay(day)}
              className={cn("-mb-px grid min-h-12 content-center justify-items-center border-b-2 py-1.5 text-xs", activeDay === day ? "border-primary text-primary" : "border-transparent text-muted-foreground")}>
              <span>{d.short(day)}</span>
              <span className="h-4 font-numeric text-xs">{d.dayTotal(day) || ""}</span>
            </button>
          ))}
        </div>
        <div role="tabpanel" id={`day-panel-${activeDay}`} aria-labelledby={`day-tab-${activeDay}`}>
          {groups.map((g) => (
            <div key={g.id} className="flex items-center justify-between gap-3 border-b border-border py-2.5">
              <span className="min-w-0 text-sm [overflow-wrap:anywhere]">{g.name}</span>
              <NumberStepper value={d.count(activeDay, g.id)} max={MAX_PER_CELL} label={`${g.name} ${d.dayName(activeDay)}`} lessLabel={t("routine.lessOne", { group: g.name })} moreLabel={t("routine.moreOne", { group: g.name })} onChange={(n) => d.setCount(activeDay, g.id, n)} />
            </div>
          ))}
          {d.dayTotal(activeDay) === 0 && <p className="mt-2 text-xs text-muted-foreground">{t("routine.dayRest", { day: d.dayName(activeDay) })}</p>}
          <div className="mt-3 flex flex-wrap gap-1.5">
            <Button type="button" size="sm" variant="outline" className="min-h-11" onClick={() => d.copyDay(activeDay, WEEKDAYS)}><Copy />{t("routine.copyWeekdays")}</Button>
            <Button type="button" size="sm" variant="outline" className="min-h-11" onClick={() => d.copyDay(activeDay, DAYS)}>{t("routine.copyAll")}</Button>
            <Button type="button" size="sm" variant="outline" className="min-h-11" onClick={() => d.setDayOn(activeDay, false)}>{t("routine.rest")}</Button>
          </div>
        </div>
      </section>

      {d.warnings.length > 0 && (
        <ul aria-label={t("routine.warningsTitle")} className="space-y-1 text-xs text-warning">
          {d.warnings.filter((w, i) => d.warnings.findIndex((x) => x.groupName === w.groupName) === i).map((w, i) => (
            <li key={i}>{w.kind === "dayExceedsPool" ? t("routine.warnDayExceedsPool", { day: d.dayName(w.day ?? 0), group: w.groupName }) : t("routine.warnCapTooLow", { group: w.groupName })}</li>
          ))}
        </ul>
      )}

      {activeDays.length > 0 && <MonthPreview dates={dates} anchor={d.startDate} />}
    </>
  );
}
