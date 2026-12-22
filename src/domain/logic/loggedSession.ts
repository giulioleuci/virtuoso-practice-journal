import type { SegmentMark } from "../entities/common";
import type { Session, SessionSnapshot } from "../entities/session";
import { members } from "./plan";

/** Whether nothing newer was logged on the same material (or task, without one). Only then may its results reach the next task: an older one would roll targets back. */
export function isNewestOfMaterial(session: Session, sessions: Session[]): boolean {
  const same = (o: Session) => session.itemId !== undefined ? o.itemId === session.itemId : session.taskId !== undefined && o.taskId === session.taskId;
  return !sessions.some((o) => o.id !== session.id && same(o) && (o.date > session.date || (o.date === session.date && o.createdAt > session.createdAt)));
}

type StoredSection = NonNullable<SessionSnapshot["segments"]>[number];

/** The sections stored with a session, one row each. A group practiced as one keeps one row, under its first section, named after all of them. */
export function loggedSections(session: Session, label: (section: StoredSection) => string): { id: number; label: string }[] {
  const sections = (session.snapshot?.segments ?? []).map((s) => ({ id: Number(s.id), label: label(s) }));
  const grouped = new Set(session.marks.flatMap((m) => m.with ?? []));
  return sections.filter((s) => !grouped.has(s.id)).map((s) => {
    const group = session.marks.find((m) => m.segmentId === s.id && m.with?.length);
    return group ? { ...s, label: members(group).map((id) => sections.find((x) => x.id === id)?.label ?? "—").join(" + ") } : s;
  });
}

/** Planned sections `marks` leave out; undefined when none, or when nothing was planned (a free session). */
export function notStudiedIds(planned: number[], marks: SegmentMark[]): number[] | undefined {
  const studied = new Set(marks.map((m) => m.segmentId));
  const left = planned.filter((id) => !studied.has(id));
  return left.length ? left : undefined;
}
