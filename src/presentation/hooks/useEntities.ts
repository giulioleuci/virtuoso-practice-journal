/** Named presentation DTO adapters. Persistence stays behind application ports. */
import { useMemo } from "react";
import type { LibraryKind } from "@/domain/entities/common";
import { presentationReads } from "@/lib/applicationCommands";
import { usePresentationRead as useRead, usePresentationReader } from "./usePresentationQuery";

export const useSubjects = () => useRead("subjects.active");
export const useTechniques = () => useRead("techniques.active");
export const useLibrary = () => useRead("library.active");
/** Pieces and studies available for performance programmes. */
export const usePerformableLibrary = () => useRead("library.performable");
/** Items the user explicitly flagged as "to keep" in the performing repertoire. */
export const useRepertoire = () => useRead("repertoire.active");
export const useLibraryByKind = (kind?: LibraryKind) => useRead("library.byKind", [kind]);
export const useSegments = () => useRead("segments.active");
/** Live tasks linked to some homework: all it takes to tell what is planned. */
export const useAssignedTasks = () => useRead("tasks.assigned");
export const useSessionCount = (from?: string, to?: string) => useRead("sessions.count", [from, to]);
export const useSessionDays = (from?: string, to?: string) => useRead("sessions.days", [from, to]);
export const useSessionsInRange = (from?: string, to?: string) => useRead("sessions.range", [from, to]);
export const useProfile = () => useRead("profile.current");
export const useStudyRoutines = () => useRead("routines.active");
export const useRecurrences = () => useRead("recurrences.active");
export const useLessons = () => useRead("lessons.all");
export const useLesson = (id?: number) => useRead("lessons.one", [id]);
export const useAssignments = () => useRead("assignments.all");
export const useHelpRequests = () => useRead("helpRequests.all");
export const useCollections = () => useRead("collections.active");
export const useCollectionLinks = () => useRead("collectionLinks.all");
export const useCollectionLinksByItem = (itemId?: number) => useRead("collectionLinks.item", [itemId]);
export const useAllCollections = () => useRead("collections.all");
export const useCollectionItems = (collectionId?: number) => useRead("collections.items", [collectionId]);
export const useCollection = (collectionId?: number) => usePresentationReader(async () => (await presentationReads.read("collections.one", [collectionId])) ?? null, [collectionId]);
export const useItem = (id?: number) => usePresentationReader(async () => (await presentationReads.read("library.item", [id])) ?? null, [id]);
export const useTask = (id?: number) => useRead("tasks.one", [id]);
export const useTasksInRange = (from?: string, to?: string) => useRead("tasks.range", [from, to]);
export const useTasksByIds = (ids: readonly number[]) => useRead("tasks.ids", [ids]);
export const useSegmentsByItem = (itemId?: number) => useRead("library.segments", [itemId]);
export const useSegmentsByIds = (ids: readonly number[]) => useRead("segments.ids", [ids]);
/** Labels of the sections that teacher questions point to, by section id (deleted sections included, for history). */
export const useQuestionSections = (requests?: readonly { segmentId?: number }[]) => {
  const segments = useSegmentsByIds([...new Set((requests ?? []).flatMap((request) => request.segmentId === undefined ? [] : [request.segmentId]))]);
  return new Map((segments ?? []).map((segment) => [segment.id, segment.label]));
};
export const useStudyRoutine = (id?: number) => useRead("routines.one", [id]);
export const usePerformanceEvents = () => useRead("performances.active");
export const usePerformanceLinks = () => useRead("performances.links");
export const useAssignmentsForLesson = (lessonId?: number) => useRead("assignments.lesson", [lessonId]);
export const useOpenHelpRequestCount = () => useRead("helpRequests.openCount");
/** Sessions of a library item that carry a session or section note, newest first. */
export function useNoteSessions(itemId?: number) {
  const all = useRead("sessions.segmentHistory", [itemId]);
  return useMemo(
    () => (all ?? []).filter((s) => s.notes || s.marks.some((m) => m.notes)).sort((a, b) => b.date.localeCompare(a.date) || b.createdAt - a.createdAt),
    [all],
  );
}
