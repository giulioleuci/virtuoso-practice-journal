import { expect, it } from "vitest";
import type { SegmentMark } from "@/domain/entities/common";
import { editedSessionErrors, lessonRuleErrors, newSessionErrors, recurrenceErrors, taskErrors } from "./formErrors";

const t = (key: string, vars?: Record<string, string | number>) => vars ? `${key}:${vars.count}` : key;
const mark = (m: Partial<SegmentMark> = {}): SegmentMark => ({ layers: [], techniques: [], ...m });

it("asks a new session for ratings, one kind of problem at a time", () => {
  expect(newSessionErrors("", [], t)).toEqual(["rating.pickStudied"]);
  expect(newSessionErrors("", [mark({ segmentId: 1 }), mark({ segmentId: 2 })], t)).toEqual(["rating.missingSummary:2"]);
});

it("lets an old session be edited without ratings, but never without date or marks", () => {
  expect(editedSessionErrors("2026-10-05", "", [mark()], t)).toEqual([]);
  expect(editedSessionErrors("", "", [], t).slice(0, 2)).toEqual(["session.dateRequired", "rating.pickStudied"]);
});

it("names what a task, its repetition and a lesson schedule miss", () => {
  expect(taskErrors({ linkType: "item", title: " ", date: "", plan: [{ layers: [], techniques: [], bpm: 0 }] }, t)).toEqual(["errors.pickSubject", "errors.pickItem", "errors.titleRequired", "errors.dateRequired", "errors.bpmRange"]);
  const rec = { enabled: true, kind: "interval", days: [], everyX: 61, startDate: "2026-10-05", endMode: "nextLesson", endDate: "", occurrences: 1 } as const;
  expect(recurrenceErrors({ ...rec, days: [] }, undefined, t)).toEqual(["errors.intervalRange", "errors.noUpcomingLesson"]);
  expect(recurrenceErrors({ ...rec, days: [], enabled: false }, undefined, t)).toEqual([]);
  const slot = { dayOfWeek: 1, startTime: "18:00", endTime: "17:00", frequency: "weekly" } as const;
  expect(lessonRuleErrors({ subjectId: 1, teacher: "Ada", startDate: "2026-10-05", schedules: [slot, slot] }, t)).toEqual(["errors.endTimeAfterStart"]);
});
