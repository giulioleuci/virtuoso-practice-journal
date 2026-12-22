/** Searching, filtering and sorting shared by the lists and pickers. */
import type { LibraryKind } from "@/domain/entities/common";
import type { CollectionItem } from "@/domain/entities/collection";
import type { LibraryItem } from "@/domain/entities/library";
import type { Task } from "@/domain/entities/task";

/** Whether the typed text appears in the given fields, ignoring case. An empty search matches everything. */
export const matchesSearch = (query: string, ...fields: (string | undefined)[]): boolean =>
  fields.filter(Boolean).join(" ").toLowerCase().includes(query.trim().toLowerCase());

/** Whether another entry already has this name, ignoring case. */
export const nameTaken = (entries: { id?: number; name: string }[], name: string, ownId?: number): boolean =>
  entries.some((e) => (ownId === undefined || e.id !== ownId) && e.name.toLocaleLowerCase() === name.toLocaleLowerCase());

export interface LibraryFilter {
  subjectId?: number;
  kind?: LibraryKind;
  composer?: string;
  collectionId?: number;
  techniqueId?: number;
  favoritesOnly?: boolean;
  repertoireOnly?: boolean;
}

/** Items passing every filter that is set. */
export function filterLibrary(items: LibraryItem[], f: LibraryFilter, links: CollectionItem[] = []): LibraryItem[] {
  const inCollection = f.collectionId === undefined ? undefined : new Set(links.filter((l) => l.collectionId === f.collectionId).map((l) => l.itemId));
  return items.filter((i) =>
    (f.subjectId === undefined || i.subjectId === f.subjectId) && (f.kind === undefined || i.kind === f.kind) &&
    (f.composer === undefined || i.composer === f.composer) && (!inCollection || inCollection.has(i.id)) &&
    (f.techniqueId === undefined || !!i.techniqueIds?.includes(f.techniqueId)) &&
    (!f.favoritesOnly || !!i.isFavorite) && (!f.repertoireOnly || !!i.inRepertoire));
}

export type LibrarySort = "recent" | "title" | "titleDesc" | "composer";

export function sortLibrary(items: LibraryItem[], by: LibrarySort, locale: string, first: { repertoire?: boolean; favorites?: boolean } = {}): LibraryItem[] {
  return items.toSorted((a, b) => {
    if (first.repertoire && !!a.inRepertoire !== !!b.inRepertoire) return a.inRepertoire ? -1 : 1;
    if (first.favorites && !!a.isFavorite !== !!b.isFavorite) return a.isFavorite ? -1 : 1;
    if (by === "recent") return b.createdAt - a.createdAt;
    if (by === "titleDesc") return b.title.localeCompare(a.title, locale);
    return (by === "composer" ? (a.composer ?? "").localeCompare(b.composer ?? "", locale) : 0) || a.title.localeCompare(b.title, locale);
  });
}

export interface PlanFilter { seriesOnly: boolean; upcomingOnly: boolean; status: "all" | "active" | "done"; subjectId?: number; query: string }

/** Tasks of the plan page: open ones first by date, then the done ones, latest first. */
export function filterPlan(tasks: Task[], f: PlanFilter, today: string): Task[] {
  return tasks.filter((task) =>
    (!f.seriesOnly || !!task.recurrence) &&
    // A series root is dated at its start, so "from today" would hide every running series.
    (!f.upcomingOnly || !!task.recurrence || task.date >= today) &&
    (f.status === "all" || task.done === (f.status === "done")) &&
    (f.subjectId === undefined || task.subjectId === f.subjectId) && matchesSearch(f.query, task.title))
    .sort((a, b) => a.done !== b.done ? (a.done ? 1 : -1) : a.done ? b.date.localeCompare(a.date) : a.date.localeCompare(b.date));
}
