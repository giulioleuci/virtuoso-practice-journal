/** Sessions of the history page gathered under a heading (pure). */
import type { Collection } from "@/domain/entities/collection";
import type { Lang } from "@/domain/entities/common";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import type { Session } from "@/domain/entities/session";
import { planSegmentIds } from "@/domain/logic/plan";
import { formatDate } from "@/lib/date";

export type HistoryGrouping = "task" | "day" | "item" | "segment";
export type SortDirection = "newest" | "oldest";
interface HistoryGroup { key: string; label: string; sub?: string; sessions: Session[]; subjectIds: number[] }
interface HistoryNames {
  items: Map<number | undefined, LibraryItem>;
  segments: Map<number | undefined, Segment>;
  collections: Map<number | undefined, Collection>;
}

const byTime = (a: Session, b: Session) => a.date.localeCompare(b.date) || a.createdAt - b.createdAt;

export function groupSessions(sessions: Session[], by: HistoryGrouping, direction: SortDirection, names: HistoryNames, t: (key: string) => string, lang: Lang): HistoryGroup[] {
  /** Headings a session goes under, as [key, label, subtitle]. */
  const headings = (s: Session): [string, string, string?][] => {
    const collection = s.collectionId ? names.collections.get(s.collectionId) : undefined;
    // A deleted material is no longer among the active items: its snapshot keeps the name.
    const itemTitle = (s.itemId ? names.items.get(s.itemId)?.title : undefined) ?? s.snapshot?.itemTitle;
    const material = itemTitle ?? collection?.name;
    if (by === "day") return [[`d:${s.date}`, formatDate(s.date, lang, "weekdayMedium")]];
    if (by === "task") return [[`t:${s.taskId ?? `s${s.id}`}`, s.snapshot?.taskTitle ?? t("history.untitled"), material]];
    if (by === "item") return [collection ? [`c:${collection.id}`, collection.name, t("history.collection")] : [`i:${s.itemId ?? "none"}`, itemTitle ?? t("history.noItem")]];
    // A session counts under every section it marked, as on the section's own page.
    const ids = planSegmentIds(s.marks);
    return ids.length ? ids.map((id) => [`s:${id}`, s.snapshot?.segments?.find((x) => x.id === String(id))?.label ?? names.segments.get(id)?.label ?? t("history.noSegment"), material]) : [["s:none", t("history.noSegment"), material]];
  };
  const groups = new Map<string, HistoryGroup>();
  for (const s of sessions) {
    for (const [key, label, sub] of headings(s)) {
      const group = groups.get(key) ?? { key, label, sub, sessions: [], subjectIds: [] };
      groups.set(key, group);
      // A subtitle names the material only while every session of the group shares it.
      if (group.sub !== sub) group.sub = undefined;
      group.sessions.push(s);
      if (s.subjectId != null && !group.subjectIds.includes(s.subjectId)) group.subjectIds.push(s.subjectId);
    }
  }
  const sign = direction === "newest" ? -1 : 1;
  for (const group of groups.values()) group.sessions.sort((a, b) => sign * byTime(a, b));
  // Either way a group stands where its latest session does.
  const latest = (group: HistoryGroup) => group.sessions.at(direction === "newest" ? 0 : -1)!;
  return [...groups.values()].sort((a, b) => sign * byTime(latest(a), latest(b)));
}
