import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { useMemo, useState } from "react";
import { ChevronLeft, Check, FolderOpen, ListMusic } from "@/ui/icons";
import { Link, useNavigate, useSearchParams } from "@/ui/router";
import { toast } from "@/ui/toast";
import { LIBRARY_KINDS } from "@/lib/constants";
import { filterLibrary, matchesSearch } from "@/lib/domain/listFilters";
import { bulkTasks, MAX_BULK_TASKS, presetDates, presetRecurrence, resolveWhen, type RepeatPreset, type When } from "@/lib/domain/taskPresets";
import { useI18n } from "@/lib/i18n";
import { tasksService } from "@/lib/services";
import { today } from "@/lib/date";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";

import { FilterPanel } from "@/components/shared/FilterPanel";
import { WhenFields, nativeSelect } from "@/components/diary/WhenFields";
import { SubtaskOrderSelect } from "@/components/diary/SubtaskOrderFields";
import type { SubtaskOrder } from "@/domain/entities/task";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { useSegments, useCollectionLinks, useCollections, useLibrary, useSubjects } from "@/presentation/hooks/useEntities";
import { Div, Form, Label, Section, H2, Ul, Li, Span, Strong, Details, Summary, P } from "@/ui/html";

/** Add many library items to the plan at once: whole kinds, whole collections or single sections. */
export default function BulkAddTasksPage() {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const subjects = useSubjects();
  const library = useLibrary();
  const allSegments = useSegments();
  const collections = useCollections();
  const links = useCollectionLinks();

  const [subjectId, setSubjectId] = useState<number | undefined>(Number(params.get("subject")) || undefined);
  const [repertoireOnly, setRepertoireOnly] = useState(false);
  const [query, setQuery] = useState("");
  const [itemIds, setItemIds] = useState<Set<number>>(new Set());
  const [sectionIds, setSectionIds] = useState<Set<number>>(new Set());
  const [when, setWhen] = useState<When>("today");
  const [custom, setCustom] = useState(today());
  const [repeat, setRepeat] = useState<RepeatPreset>("none");
  const [subtaskOrder, setSubtaskOrder] = useState<SubtaskOrder>("library");
  const [busy, setBusy] = useState(false);

  const subject = subjectId ?? subjects?.[0]?.id;
  const items = useMemo(() => filterLibrary(library ?? [], { subjectId: subject, repertoireOnly }).filter((i) => i.subjectId === subject && matchesSearch(query, i.title, i.composer)), [library, subject, query, repertoireOnly]);
  const kinds = LIBRARY_KINDS.filter((k) => items.some((i) => i.kind === k.key));
  const collectionIdsByItem = useMemo(() => {
    const map = new Map<number, number[]>();
    for (const l of links ?? []) map.set(l.itemId, [...(map.get(l.itemId) ?? []), l.collectionId]);
    return map;
  }, [links]);
  const shownCollections = (collections ?? []).filter((c) => items.some((i) => collectionIdsByItem.get(i.id!)?.includes(c.id!)));
  const selected = items.filter((i) => itemIds.has(i.id!));

  const setMany = (ids: number[], on: boolean) =>
    setItemIds((prev) => {
      const next = new Set(prev);
      ids.forEach((id) => (on ? next.add(id) : next.delete(id)));
      return next;
    });
  const toggleSection = (id: number, on: boolean) =>
    setSectionIds((prev) => {
      const next = new Set(prev);
      if (on) next.add(id);
      else next.delete(id);
      return next;
    });

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (busy) return;
    if (!selected.length) return void toast.error(t("bulk.none"));
    const date = resolveWhen(when, custom);
    const recurrence = presetRecurrence(repeat, date);
    const dates = presetDates(when, custom, repeat);
    if (!dates.length) return void toast.error(t("bulk.noDates"));
    if (dates.length * selected.length > MAX_BULK_TASKS) return void toast.error(t("bulk.tooMany"));
    setBusy(true);
    try {
      for (const input of bulkTasks(selected, allSegments ?? [], sectionIds, date, recurrence, subtaskOrder)) await tasksService.create(input);
      toast.success(t("bulk.done", { count: dates.length * selected.length }));
      navigate(`/?date=${dates[0]}`);
    } catch {
      toast.error(t("quick.failed"));
      setBusy(false);
    }
  };

  return (
    <Div className="pb-24">
      <PageHeader
        title={t("bulk.title")}

        actions={<Button asChild variant="outline"><Link to="/tasks/new"><ChevronLeft />{t("bulk.back")}</Link></Button>}
      />

      <Form onSubmit={submit} className="rounded-lg bg-card p-4 shadow-soft sm:p-6">
        <Div className="grid gap-4 sm:grid-cols-2">
          <Label className="grid gap-1.5 text-xs font-medium">
            {t("common.subject")}
            <SubjectSelect subjects={subjects} value={subject} onChange={(id) => { setSubjectId(id); setItemIds(new Set()); setSectionIds(new Set()); }} className={nativeSelect} />
          </Label>
          <FilterPanel search={{ value: query, onChange: setQuery, placeholder: t("bulk.searchPlaceholder") }}
            filters={repertoireOnly ? [{ key: "repertoire", label: t("repertoire.title"), onRemove: () => setRepertoireOnly(false) }] : []}
            onReset={() => { setQuery(""); setRepertoireOnly(false); }} resultCount={library === undefined ? undefined : items.length}>
            <Label className="flex min-h-11 items-center gap-2 text-sm"><Checkbox checked={repertoireOnly} onCheckedChange={on => setRepertoireOnly(on === true)} />{t("repertoire.title")}</Label>
          </FilterPanel>
        </Div>

        <Div className="mt-4 flex flex-wrap gap-2">
          <Button type="button" size="sm" variant="outline" onClick={() => setMany(items.map((i) => i.id!), true)}><Check />{t("bulk.selectAll")}</Button>
          <Button type="button" size="sm" variant="ghost" onClick={() => setMany(items.map((i) => i.id!), false)}>{t("common.none")}</Button>
          {shownCollections.map((c) => (
            <Button
              key={c.id}
              type="button"
              size="sm"
              variant="outline"
              className="h-auto min-h-11 max-w-full whitespace-normal text-left"
              title={t("bulk.collectionHint")}
              onClick={() => setMany(items.filter((i) => collectionIdsByItem.get(i.id!)?.includes(c.id!)).map((i) => i.id!), true)}
            >
              <FolderOpen />+ {c.name}
            </Button>
          ))}
        </Div>

        {kinds.length === 0 ? (
          <Div className="mt-6">
            <EmptyState title={t("bulk.emptyTitle")} hint={t("bulk.emptyHint")} />
          </Div>
        ) : (
          kinds.map(({ key, tKey }) => {
            const ofKind = items.filter((i) => i.kind === key);
            return (
              <Section key={key} className="mt-7 border-t border-border pt-6">
                <Div className="mb-2 flex items-center justify-between gap-3">
                  <H2 className="font-serif text-2xl font-semibold">{t(tKey)}</H2>
                  <Div className="flex gap-1">
                    <Button type="button" size="sm" variant="ghost" onClick={() => setMany(ofKind.map((i) => i.id!), true)}>{t("common.all")}</Button>
                    <Button type="button" size="sm" variant="ghost" onClick={() => setMany(ofKind.map((i) => i.id!), false)}>{t("common.none")}</Button>
                  </Div>
                </Div>
                <Ul className="divide-y divide-border">
                  {ofKind.map((item) => {
                    const segs = (allSegments ?? []).filter((s) => s.itemId === item.id);
                    return (
                      <Li key={item.id} className="py-3">
                        <Label className="flex min-h-11 items-center gap-3">
                          <Checkbox checked={itemIds.has(item.id!)} onCheckedChange={(on) => setMany([item.id!], on === true)} />
                          <Span className="min-w-0">
                            <Strong className="font-medium">{item.title}</Strong>{" "}
                            <Span className="text-xs text-muted-foreground">{item.composer}</Span>
                          </Span>
                        </Label>
                        {segs.length > 0 && (
                          <Details className="ml-8 mt-1">
                            <Summary className="inline-flex min-h-11 cursor-pointer items-center gap-1.5 text-xs text-muted-foreground">
                              <ListMusic className="h-3.5 w-3.5" />{t("bulk.sections", { count: segs.length })}
                            </Summary>
                            <Div role="group" aria-label={t("bulk.sectionsOf", { title: item.title })} className="mt-2 flex flex-wrap gap-x-4 gap-y-1">
                              {segs.map((s) => (
                                <Label key={s.id} className="inline-flex min-h-11 items-center gap-2 text-[0.8125rem]">
                                  <Checkbox
                                    checked={sectionIds.has(s.id)}
                                    onCheckedChange={(on) => { toggleSection(s.id, on === true); if (on === true) setMany([item.id!], true); }}
                                  />
                                  {s.label}
                                </Label>
                              ))}
                            </Div>
                          </Details>
                        )}
                      </Li>
                    );
                  })}
                </Ul>
              </Section>
            );
          })
        )}

        <Section className="mt-7 flex flex-wrap items-end gap-x-7 gap-y-4 border-t border-border pt-6">
          <WhenFields when={when} custom={custom} repeat={repeat} onWhen={setWhen} onCustom={setCustom} onRepeat={setRepeat} />
          {repeat !== "none" && <>
            <SubtaskOrderSelect value={subtaskOrder} onChange={setSubtaskOrder} />
            <P className="basis-full text-xs text-muted-foreground">{t("quick.repeatHelp")}{subtaskOrder === "custom" && ` ${t("bulk.customSubtaskOrderHint")}`}</P>
          </>}
        </Section>

        <Div className="mt-8 flex justify-end gap-2 border-t border-border pt-5">
          <Button asChild variant="ghost"><Link to="/">{t("common.cancel")}</Link></Button>
          <Button type="submit" disabled={busy || !selected.length}>
            {/* The count is tasks, not materials: every material lands on every chosen day. */}
            <Check />{t("bulk.addN", { count: selected.length * presetDates(when, custom, repeat).length })}
          </Button>
        </Div>
      </Form>
    </Div>
  );
}
