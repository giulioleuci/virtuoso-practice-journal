import { useMemo, useState } from "react";
import { confirm } from "@/ui/app";
import { useSkipFallback } from "@/presentation/hooks/useSkipFallback";
import type { SkipSettings } from "@/domain/logic/skipAlert";
import type { SubtaskOrder } from "@/domain/entities/task";
import type { StudyAdaptivity, StudyGroup, StudyPoolEntry, StudyRoutine } from "@/domain/entities/studyRoutine";
import type { StudyRoutineConfig } from "@/lib/schemas";
import { applicationCommands } from "@/lib/applicationCommands";
import { collectRoutineWarnings, poolEntryKey, routineAdaptivity } from "@/lib/domain/studyRoutineGenerator";
import { members } from "@/domain/logic/plan";
import { today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useSessionSubmission } from "@/presentation/hooks/usePresentationControllers";
import { useCollectionLinks, useCollections, useSegments, useSubjects } from "@/presentation/hooks/useEntities";
import { weekdayName } from "@/components/schedule/weekday";
import { DEFAULT_SCOPE, scopeProblem, scopeRange, type ApplyScope } from "@/lib/domain/applyScope";

export const DAYS = [1, 2, 3, 4, 5, 6, 0]; // Monday first
export const WEEKDAYS = [1, 2, 3, 4, 5];
export const MAX_PER_CELL = 10;
const genId = () => Math.random().toString(36).slice(2, 9) + Date.now().toString(36);
type Matrix = Record<string, Record<string, number>>;

/** Everything the routine editor's page and its four sheets share: the draft, what it implies and the ways to change it. */
export function useRoutineDraft(initial?: StudyRoutine) {
  const { t, lang } = useI18n();
  const subjects = useSubjects();
  const allSegments = useSegments();
  const collections = useCollections();
  const collectionLinks = useCollectionLinks();
  const [collectionId, setCollectionId] = useState<number>();
  const isEdit = !!initial;

  const [tempoRule, setTempoRule] = useState(initial?.tempoRule);
  const [skip, setSkip] = useState<SkipSettings>({ skipLevels: initial?.skipLevels, skipWindow: initial?.skipWindow, skipRunDays: initial?.skipRunDays });
  const skipFallback = useSkipFallback();
  const [tempoValid, setTempoValid] = useState(true);
  const [name, setName] = useState(initial?.name ?? "");
  const [subjectId, setSubjectId] = useState<number | undefined>(initial?.subjectId);
  const [groups, setGroups] = useState<StudyGroup[]>(initial?.groups ?? [{ id: genId(), name: t("routine.groupDaily"), pool: [] }]);
  const [matrix, setMatrix] = useState<Matrix>(initial?.matrix ?? {});
  const [weeks, setWeeks] = useState(initial?.weeksAhead ?? 4);
  const [capInput, setCap] = useState<number | undefined>(initial?.repetitionCap);
  const [subtaskOrder, setSubtaskOrder] = useState<SubtaskOrder>(initial?.subtaskOrder ?? "library");
  const [adaptivity, setAdaptivity] = useState<StudyAdaptivity>(initial ? routineAdaptivity(initial) : "uniform");
  const [uniformOpen, setUniformOpen] = useState(false);
  const [avoidBackToBack, setAvoidBackToBack] = useState(initial?.avoidBackToBack ?? true);
  const [startDate, setStartDate] = useState(initial?.startDate ?? today());
  const [search, setSearch] = useState("");
  const [activeDay, setActiveDay] = useState(1);
  const [activeGroupId, setActiveGroupId] = useState<string | undefined>();
  const [kindFilter, setKindFilter] = useState<string>("all");
  const [openSections, setOpenSections] = useState<number | null>(null);
  const [segmentPage, setSegmentPage] = useState(0);
  const [poolPage, setPoolPage] = useState(0);
  const [onlySelected, setOnlySelected] = useState(false);
  // "Selected only" shows the rows picked when it was switched on, so unticking one does not make it vanish under the finger.
  const [pinned, setPinned] = useState<Set<string>>(new Set());
  const [onlySelectedSegs, setOnlySelectedSegs] = useState(false);
  // From when the edit redraws the days already generated; a new routine has none, so only an edit offers it.
  const [scope, setScope] = useState<ApplyScope>(DEFAULT_SCOPE);

  const subject = subjectId ?? subjects?.[0]?.id;
  const library = usePresentationRead("library.subject", [subject]);
  const suggestedName = t("routine.suggestedName", { subject: subjects?.find((s) => s.id === subject)?.name ?? "" });

  const command = useMemo(
    () => async (config: StudyRoutineConfig) => {
      if (initial) await applicationCommands.routines.update(initial.id, config, scopeRange(scope, today()));
      else await applicationCommands.routines.create(config);
    },
    [initial, scope],
  );
  const { submitting, submit } = useSessionSubmission(command);

  const segmentsByItem = useMemo(() => {
    const map = new Map<number, NonNullable<typeof allSegments>>();
    for (const s of allSegments ?? []) map.set(s.itemId, [...(map.get(s.itemId) ?? []), s]);
    return map;
  }, [allSegments]);

  // ── groups & pools ──────────────────────────────────────────────
  const activeGroup = groups.find((g) => g.id === activeGroupId) ?? groups[0];
  // A section drawn within a group counts as picked; unpicking it splits the group and keeps its other sections.
  const covers = (x: StudyPoolEntry, e: StudyPoolEntry) => poolEntryKey(x) === poolEntryKey(e) ||
    (e.type === "segment" && !e.with && x.type === "segment" && members({ segmentId: x.id, with: x.with }).includes(e.id));
  const has = (g: StudyGroup, e: StudyPoolEntry) => g.pool.some((x) => covers(x, e));
  const setEntries = (groupId: string, entries: StudyPoolEntry[], on: boolean) =>
    setGroups((prev) =>
      prev.map((g) => {
        if (g.id !== groupId) return g;
        if (on) return { ...g, pool: [...g.pool, ...entries.filter((e) => !has(g, e))] };
        return { ...g, pool: g.pool.flatMap<StudyPoolEntry>((x) => {
          if (!entries.some((e) => covers(x, e))) return [x];
          return x.type === "segment" && x.with ? members({ segmentId: x.id, with: x.with }).filter((id) => !entries.some((e) => e.type === "segment" && e.id === id)).map((id) => ({ type: "segment" as const, id })) : [];
        }) };
      }),
    );
  const patchGroup = (id: string, patch: Partial<StudyGroup>) => setGroups((prev) => prev.map((g) => (g.id === id ? { ...g, ...patch } : g)));
  const moveGroup = (id: string, by: -1 | 1) => {
    // Pin the group being filled by identity: reordering must not switch the assignment target.
    setActiveGroupId(activeGroup?.id);
    setGroups((prev) => {
      const i = prev.findIndex((g) => g.id === id), j = i + by;
      if (j < 0 || j >= prev.length) return prev;
      const next = [...prev];
      [next[i], next[j]] = [next[j], next[i]];
      return next;
    });
  };
  const addGroup = () => setGroups((prev) => [...prev, { id: genId(), name: "", pool: [] }]);
  const removeGroup = (id: string) => {
    setGroups((prev) => prev.filter((g) => g.id !== id));
    setMatrix((prev) => Object.fromEntries(Object.entries(prev).map(([d, row]) => [d, Object.fromEntries(Object.entries(row).filter(([gid]) => gid !== id))])));
  };
  const changeSubject = async (id: number) => {
    if (groups.some((g) => g.pool.length) && !(await confirm(t("routine.subjectChangeWarning"), t("common.cancel")))) return;
    setSubjectId(id);
    setCollectionId(undefined);
    setOpenSections(null);
    setGroups((prev) => prev.map((g) => ({ ...g, pool: [] })));
  };

  // ── matrix ──────────────────────────────────────────────────────
  const count = (day: number, gid: string) => matrix[String(day)]?.[gid] ?? 0;
  const dayTotal = (day: number) => groups.reduce((s, g) => s + count(day, g.id), 0);
  const setCount = (day: number, gid: string, n: number) =>
    setMatrix((prev) => ({ ...prev, [String(day)]: { ...prev[String(day)], [gid]: Math.min(MAX_PER_CELL, Math.max(0, n)) } }));
  const rowOf = (day: number) => Object.fromEntries(groups.map((g) => [g.id, count(day, g.id)]));
  const copyDay = (from: number, to: number[]) =>
    setMatrix((prev) => ({ ...prev, ...Object.fromEntries(to.map((d) => [String(d), rowOf(from)])) }));
  const activeDays = DAYS.filter((d) => dayTotal(d) > 0);
  const firstDay = activeDays[0];
  const cap = capInput ?? Math.min(20, Math.max(1, activeDays.length)); // default: one repetition per selected day
  const dayName = (d: number) => t(`weekday.${d}`);
  const sameRow = (day: number) => groups.every((g) => count(day, g.id) === count(firstDay, g.id));
  const regular = activeDays.length > 0 && activeDays.every(sameRow);
  const single = groups.length === 1 ? groups[0] : undefined;
  const perDay = single && regular ? count(firstDay, single.id) : undefined;
  const setDayOn = (day: number, on: boolean) =>
    setMatrix((prev) => ({ ...prev, [String(day)]: Object.fromEntries(groups.map((g) => [g.id, on ? (perDay ?? 1) : 0])) }));
  const setPerDay = (n: number) => single && setMatrix((prev) => ({ ...prev, ...Object.fromEntries(activeDays.map((d) => [String(d), { [single.id]: Math.min(MAX_PER_CELL, Math.max(1, n)) }])) }));
  const uniformChanges = activeDays.filter((d) => !sameRow(d)).map((d) => `${dayName(d)}: ${dayTotal(d)} → ${dayTotal(firstDay)}`);
  const warnings = collectRoutineWarnings({ groups, matrix, repetitionCap: cap });

  // ── what is missing, by row ─────────────────────────────────────
  const groupLabel = (g: StudyGroup) => g.name || t("routine.groupName", { n: groups.indexOf(g) + 1 });
  const missing = {
    subject: subject === undefined ? [t("routine.errorNoSubject")] : [],
    groups: [groups.length === 0 && t("studyRoutine.errorNoGroups"), groups.some((g) => !g.name.trim()) && t("routine.errorGroupName")].filter((e): e is string => !!e),
    materials: groups.filter((g) => g.pool.length === 0).map((g) => t("routine.errorGroupEmpty", { group: groupLabel(g) })),
    when: activeDays.length === 0 ? [t("studyRoutine.errorNoDays")] : [],
    scope: isEdit && scopeProblem(scope) ? [t(`scope.${scopeProblem(scope)}`)] : [],
  };
  const errors = [...missing.subject, ...missing.groups, ...missing.materials, ...missing.when, ...missing.scope];
  const poolSize = new Set(groups.flatMap((g) => g.pool.map(poolEntryKey))).size;
  const perWeek = activeDays.reduce((s, d) => s + dayTotal(d), 0);
  const short = (d: number) => weekdayName(d, lang);

  const save = async () => {
    const clean: Matrix = {};
    for (const d of activeDays) clean[String(d)] = rowOf(d);
    return submit({ name: name.trim() || suggestedName, subjectId: subject!, groups, matrix: clean, weeksAhead: weeks, repetitionCap: cap, subtaskOrder, adaptivity, avoidBackToBack, startDate, tempoRule, skipLevels: skip.skipLevels, skipWindow: skip.skipWindow, skipRunDays: skip.skipRunDays });
  };

  return {
    t, lang, isEdit, subjects, subject, library, allSegments, collections, collectionLinks, segmentsByItem, suggestedName,
    name, setName, changeSubject,
    tempoRule, setTempoRule, skip, setSkip, skipFallback, tempoValid, setTempoValid, submitting, save,
    groups, setGroups, patchGroup, moveGroup, addGroup, removeGroup, activeGroup, activeGroupId, setActiveGroupId, has, setEntries,
    collectionId, setCollectionId, subtaskOrder, setSubtaskOrder, search, setSearch, kindFilter, setKindFilter,
    openSections, setOpenSections, segmentPage, setSegmentPage, poolPage, setPoolPage, onlySelected, setOnlySelected, pinned, setPinned, onlySelectedSegs, setOnlySelectedSegs,
    matrix, count, setCount, dayTotal, copyDay, setDayOn, setPerDay, activeDays, firstDay, regular, single, perDay, uniformChanges, uniformOpen, setUniformOpen, activeDay, setActiveDay,
    weeks, setWeeks, cap, setCap, adaptivity, setAdaptivity, avoidBackToBack, setAvoidBackToBack, startDate, setStartDate,
    scope, setScope, warnings, missing, errors, poolSize, perWeek, short, dayName,
  };
}
export type RoutineDraft = ReturnType<typeof useRoutineDraft>;
