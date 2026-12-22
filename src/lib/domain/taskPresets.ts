import type { LibraryItem, Segment } from "@/domain/entities/library";
import type { NewTaskInput, SubtaskOrder, TaskRecurrence } from "@/domain/entities/task";
import { syncPlan } from "@/domain/logic/plan";
import { parseDayKey, shiftDay, today } from "@/lib/date";
import { expandTaskRecurrence, schoolYearEnd } from "@/lib/recurrence";

/** Shared "when / how often" choices for quick add, bulk add and the full editor. */
export const REPEAT_PRESETS = ["none", "daily", "weekdays", "mwf", "every2"] as const;
export type RepeatPreset = (typeof REPEAT_PRESETS)[number];
export type When = "today" | "tomorrow" | "custom";

const PRESETS: Record<Exclude<RepeatPreset, "none">, Pick<TaskRecurrence, "kind" | "days" | "everyXDays">> = {
  daily: { kind: "interval", everyXDays: 1 },
  weekdays: { kind: "weekdays", days: [1, 2, 3, 4, 5] },
  mwf: { kind: "weekdays", days: [1, 3, 5] },
  every2: { kind: "interval", everyXDays: 2 },
};

export const resolveWhen = (when: When, custom: string): string =>
  when === "tomorrow" ? shiftDay(today(), 1) : when === "custom" ? custom || today() : today();

/** Recurrence running until the end of the school year (same default as the full editor). */
export function presetRecurrence(preset: RepeatPreset, startDate: string): TaskRecurrence | undefined {
  if (preset === "none") return undefined;
  const end = schoolYearEnd(parseDayKey(startDate));
  // Jul/Aug start dates fall after June 30: leave the end open (capped by the generator).
  return { ...PRESETS[preset], startDate, endDate: end >= startDate ? end : undefined };
}

/** Every day a "when + repeat" choice creates a task on. */
export function presetDates(when: When, custom: string, repeat: RepeatPreset): string[] {
  const date = resolveWhen(when, custom);
  const recurrence = presetRecurrence(repeat, date);
  return recurrence ? expandTaskRecurrence(recurrence) : [date];
}

/** Most tasks one bulk add may create. */
export const MAX_BULK_TASKS = 400;

/** One task per material, planned on its picked sections (`sectionIds`, in picking order); a "custom" series studies them in that order, else in library order. */
export function bulkTasks(items: LibraryItem[], segments: Segment[], sectionIds: ReadonlySet<number>, date: string, recurrence: TaskRecurrence | undefined, order: SubtaskOrder): NewTaskInput[] {
  return items.map((item) => {
    const sections = segments.filter((s) => s.itemId === item.id && sectionIds.has(s.id));
    if (recurrence && order === "custom") { const picked = [...sectionIds]; sections.sort((a, b) => picked.indexOf(a.id) - picked.indexOf(b.id)); }
    return {
      date, subjectId: item.subjectId, linkType: "item", itemId: item.id,
      title: sections.length === 1 ? `${item.title} — ${sections[0].label}` : item.title,
      plan: syncPlan([], sections, item), recurrence, ...(recurrence && { subtaskOrder: order }),
    };
  });
}
