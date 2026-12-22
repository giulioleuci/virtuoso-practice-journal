import { libraryItemErrors } from "@/lib/domain/formErrors";
import { useSubjectOptions } from "@/presentation/hooks/useSubjectOptions";
import { useEffect, useMemo, useRef, useState } from "react";
import { useCollectionLinksByItem, useCollections, useProfile, useSegmentsByItem, useSubjects } from "@/presentation/hooks/useEntities";
import type { LibraryKind } from "@/domain/entities/common";
import type { LibraryItem, SegmentInput } from "@/domain/entities/library";
import { type TechniqueSpec } from "@/domain/constants/keys";
import { techniqueTitle } from "@/lib/format";
import { TechniqueSpecFields } from "./TechniqueSpecFields";
import { useI18n } from "@/lib/i18n";
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
  SheetDescription,
  SheetFooter,
} from "@/components/ui/sheet";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { LibraryItemKindFields } from "./LibraryItemKindFields";
import { LIBRARY_KINDS } from "@/lib/constants";
import { Textarea } from "@/components/ui/textarea";
import { nativeSelect } from "@/components/diary/WhenFields";
import { libraryService } from "@/lib/services";
import { NewCollectionSheet } from "@/components/collections/NewCollectionSheet";
import { toast } from "@/ui/toast";
import { useOnChange } from "@/hooks/useOnChange";
import { Div, Label as HtmlLabel, Details, Summary, P } from "@/ui/html";

interface Props {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  kind: LibraryKind;
  /** When provided, the sheet opens in edit mode prefilled with this item. */
  item?: LibraryItem | null;
}



export function NewLibraryItemSheet({ open, onOpenChange, kind, item }: Props) {
  const { t } = useI18n();
  const isEdit = !!item?.id;
  const [editingKind, setEditingKind] = useState<LibraryKind>(item?.kind ?? kind);

  const subjects = useSubjects();
  const profile = useProfile();
  const existingSegments = useSegmentsByItem(item?.id);

  const [subjectId, setSubjectId] = useState<number | undefined>();
  const [title, setTitle] = useState("");
  const [composer, setComposer] = useState("");
  const [catalog, setCatalog] = useState("");
  const [notes, setNotes] = useState("");
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState<string>();
  

  const [targetBpm, setTargetBpm] = useState<number | undefined>();
  const [startBpm, setStartBpm] = useState<number | undefined>();
  const [noteVal, setNoteVal] = useState<LibraryItem["noteVal"]>();

  const [techniqueIds, setTechniqueIds] = useState<number[]>([]);
  const [technique, setTechnique] = useState<TechniqueSpec | undefined>();
  const generatedTitle = useRef<string | undefined>(undefined);
  const [segments, setSegments] = useState<SegmentInput[]>([]);

  const [collectionIds, setCollectionIds] = useState<number[]>([]);
  const [newCollectionOpen, setNewCollectionOpen] = useState(false);
  const [segmentsHydrated, setSegmentsHydrated] = useState(false);
  const [membershipsHydrated, setMembershipsHydrated] = useState(false);

  const allCollections = useCollections();
  const existingMemberships = useCollectionLinksByItem(item?.id);
  const collectionOptions = useMemo(
    () => (allCollections ?? [])
      .toSorted((a, b) => a.name.localeCompare(b.name))
      .map((c) => ({ value: c.id, label: c.name })),
    [allCollections]
  );

  const { layerOptions, techniqueOptions } = useSubjectOptions(subjects?.find((s) => s.id === subjectId));
  // Default subject when sheet opens / subjects load (create mode)
  useOnChange([open, subjects, subjectId, isEdit], () => {
    if (open && !isEdit && subjects?.length && subjectId === undefined) {
      setSubjectId(subjects[0].id);
    }
  });

  // Prefill on edit-open
  useOnChange([open, isEdit, item?.id], () => {
    if (!open) return;
    setSegmentsHydrated(false);
    setMembershipsHydrated(false);
    setEditingKind(item?.kind ?? kind);
    setSaveError(undefined);
    if (isEdit && item) {
      setSubjectId(item.subjectId);
      setTitle(item.title ?? "");
      setComposer(item.composer ?? "");
      setCatalog(item.catalog ?? "");
      setNotes(item.notes ?? "");
      
      setTargetBpm(item.targetBpm);
      setStartBpm(item.startBpm);
      setNoteVal(item.noteVal);
      setTechniqueIds(item.techniqueIds ?? []);
      setTechnique(item.technique);
    }
    if (open && !isEdit) setCollectionIds([]);
  });
  // The title the technique form generated, kept to tell it apart from one the user typed.
  useEffect(() => {
    if (!open) generatedTitle.current = undefined;
    else if (isEdit && item) generatedTitle.current = item.technique && techniqueTitle(item.technique, t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, isEdit, item?.id]);

  // Hydrate segments from DB on edit
  useOnChange([open, isEdit, existingSegments, segmentsHydrated], () => {
    if (open && isEdit && existingSegments && !segmentsHydrated) {
      setSegmentsHydrated(true);
      setSegments(
        existingSegments.map((s) => ({
          id: s.id,
          position: s.position,
          barStart: s.barStart,
          barEnd: s.barEnd,
          notes: s.notes,
          label: s.label,
          targetBpm: s.targetBpm,
          noteVal: s.noteVal,
          layers: s.layers ?? [],
          techniqueIds: s.techniqueIds ?? [],
        }))
      );
    }
  });

  // Hydrate collection memberships on edit
  useOnChange([open, isEdit, existingMemberships, membershipsHydrated], () => {
    if (open && isEdit && existingMemberships && !membershipsHydrated) {
      setMembershipsHydrated(true);
      setCollectionIds(existingMemberships.map((m) => m.collectionId));
    }
  });

  // Reset when closed
  useOnChange([open], () => {
    if (!open) {
      setTitle("");
      setComposer("");
      setCatalog("");
      setNotes("");
      setSaveError(undefined);
      
      setTargetBpm(undefined);
      setStartBpm(undefined);
      setNoteVal(undefined);
      setTechniqueIds([]);
      setTechnique(undefined);
      setSegments([]);
      setSubjectId(undefined);
      setCollectionIds([]);
    }
  });

  const showTechnique = profile?.structuredTechnique === true && (editingKind === "technique" || editingKind === "exercise");
  const subjectModifiers = subjects?.find((s) => s.id === subjectId)?.practiceModifiers ?? [];
  const changeTechnique = (next: TechniqueSpec | undefined) => {
    setTechnique(next);
    if (!next) return;
    const generated = techniqueTitle(next, t);
    if (!title.trim() || title === generatedTitle.current) setTitle(generated);
    generatedTitle.current = generated;
  };
  const titleLabel = isEdit ? t("library.editItem") : t("library.add");
  const errors = useMemo(
    () => libraryItemErrors({ subjectId, kind: editingKind, title, composer, catalog, notes, startBpm, targetBpm, noteVal, techniqueIds, technique: showTechnique ? technique : undefined }, segments, t),
    [subjectId, editingKind, title, composer, catalog, notes, startBpm, targetBpm, noteVal, techniqueIds, technique, showTechnique, segments, t]);
  const loading = isEdit && (existingSegments === undefined || existingMemberships === undefined);
  const canSave = errors.length === 0 && !saving && !loading;

  const save = async () => {
    if (!canSave || subjectId === undefined) return;
    setSaving(true);
    setSaveError(undefined);
    try {
      await libraryService.upsert({
        ...item, subjectId, kind: editingKind, title: title.trim(), composer: composer.trim() || undefined,
        catalog: catalog.trim() || undefined, notes: notes.trim() || undefined,
        targetBpm, startBpm, noteVal, techniqueIds, technique: showTechnique ? technique : undefined, createdAt: item?.createdAt ?? Date.now(),
      }, segments, collectionIds);
      toast.success(isEdit ? t("toast.updated") : t("toast.added"));
      onOpenChange(false);
    } catch (error) {
      setSaveError(error instanceof Error && error.message.startsWith("library.error.") ? t(error.message) : t("errors.couldNotSave"));
    } finally { setSaving(false); }
  };

  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent
        side="bottom"
        className="h-[92vh] max-h-[92vh] rounded-t-lg bg-background p-0 flex flex-col"
      >
        <SheetHeader className="px-6 pt-6 pb-2 text-left">
          <SheetTitle className="font-serif text-3xl">{titleLabel}</SheetTitle>
          <SheetDescription className="italic">
            {t("library.captureHint")}
          </SheetDescription>
        </SheetHeader>

        <Div className="flex-1 overflow-y-auto px-6 pb-6 space-y-5">
          <HtmlLabel className="grid gap-1.5 text-xs font-medium">{t("library.materialType")}
            <Select value={editingKind} onValueChange={(value) => setEditingKind(value as LibraryKind)} ><SelectTrigger aria-label={t("library.materialType")} className={nativeSelect}><SelectValue /></SelectTrigger><SelectContent>{LIBRARY_KINDS.map(k => <SelectItem key={k.key} value={String(k.key)}>{t(k.tKey)}</SelectItem>)}</SelectContent></Select>
          </HtmlLabel>
          {/* Subject */}
          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">
              {t("common.subject")}
            </Label>
            <SubjectSelect subjects={subjects} value={subjectId} onChange={setSubjectId} placeholder={t("tasks.pickSubject")} aria-label={t("common.subject")} className="bg-card" />
          </Div>

          {/* Title */}
          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">
              {t("common.title")}
            </Label>
            <Input
              aria-label={t("common.title")}
              aria-invalid={!title.trim()}
              maxLength={140}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder={t(`library.placeholder.${editingKind}`)}
              className="bg-card text-lg h-12"
              autoFocus
            />
          </Div>

          <Details className="space-y-3">
            <Summary className="min-h-11 cursor-pointer py-3 text-sm font-medium">{t("library.optionalDetails")}</Summary>
          <Div className="grid gap-4 sm:grid-cols-2">
            <HtmlLabel className="grid gap-1.5 text-xs font-medium">{t("library.authorComposer")}<Input maxLength={120} value={composer} onChange={e => setComposer(e.target.value)} /></HtmlLabel>
            <HtmlLabel className="grid gap-1.5 text-xs font-medium">{t("library.catalog")}<Input maxLength={60} value={catalog} onChange={e => setCatalog(e.target.value)} /></HtmlLabel>
          </Div>
          <HtmlLabel className="grid gap-1.5 text-xs font-medium">{t("library.stableNotes")}<Textarea rows={2} maxLength={2000} value={notes} onChange={e => setNotes(e.target.value)} /></HtmlLabel>
          </Details>

          {showTechnique && <TechniqueSpecFields value={technique} onChange={changeTechnique} modifierOptions={subjectModifiers} />}

          <LibraryItemKindFields
            kind={editingKind}
            
            targetBpm={targetBpm} setTargetBpm={setTargetBpm}
            startBpm={startBpm} setStartBpm={setStartBpm}
            noteVal={noteVal} setNoteVal={setNoteVal}
            techniqueIds={techniqueIds} setTechniqueIds={setTechniqueIds}
            segments={segments} setSegments={setSegments}
            techniqueOptions={techniqueOptions}
            layerOptions={layerOptions}
            collectionIds={collectionIds}
            setCollectionIds={setCollectionIds}
            collectionOptions={collectionOptions}
            onCreateCollection={() => setNewCollectionOpen(true)}
          />

          {saveError && <P role="alert" className="text-sm text-destructive">{saveError}</P>}
        </Div>

        <SheetFooter className="shrink-0 flex-col gap-2 px-6 py-4 pb-[calc(env(safe-area-inset-bottom)+1rem)] border-t border-border bg-background sm:flex-col sm:space-x-0">
          {errors.length > 0 && <P id="library-save-errors" aria-live="polite" className="text-xs text-muted-foreground">{errors.join(" · ")}</P>}
          <Div className="flex gap-3 w-full">
            <Button variant="ghost" onClick={() => onOpenChange(false)} className="flex-1">
              {t("common.cancel")}
            </Button>
            <Button onClick={save} disabled={!canSave} aria-describedby={errors.length ? "library-save-errors" : undefined} className="flex-1 whitespace-normal">
              {isEdit ? t("collections.saveChanges") : t("library.saveToLibrary")}
            </Button>
          </Div>
        </SheetFooter>
      </SheetContent>
      <NewCollectionSheet
        open={newCollectionOpen}
        onOpenChange={setNewCollectionOpen}
        collection={null}
        kind="collection"
        onSaved={(id) => setCollectionIds([...collectionIds, id])}
      />
    </Sheet>
  );
}
