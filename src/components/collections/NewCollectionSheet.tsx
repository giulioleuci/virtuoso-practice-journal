import { useState } from "react";
import { color as themeColor } from "@/ui/theme";
import { useSubjects } from "@/presentation/hooks/useEntities";
import type { Collection } from "@/domain/entities/collection";
import type { ColorKey, CollectionKind } from "@/domain/entities/common";
import { useI18n } from "@/lib/i18n";
import { useOnChange } from "@/hooks/useOnChange";
import {
  Sheet, SheetContent, SheetHeader, SheetTitle, SheetDescription, SheetFooter,
} from "@/components/ui/sheet";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { Button } from "@/components/ui/button";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { collectionsService } from "@/lib/services";
import { collectionInputSchema } from "@/lib/schemas";
import { cn } from "@/lib/utils";
import { toast } from "@/ui/toast";
import { Div, Label as HtmlLabel, Button as HtmlButton } from "@/ui/html";

const COLORS: ColorKey[] = ["terracotta", "sage", "gold", "blue", "plum"];

interface FormValues {
  name: string;
  composer: string;
  catalog: string;
  edition: string;
  notes: string;
  color?: ColorKey;
  defaultSubjectId?: number;
}
const EMPTY: FormValues = { name: "", composer: "", catalog: "", edition: "", notes: "" };

interface Props {
  open: boolean;
  onOpenChange: (o: boolean) => void;
  collection?: Collection | null;
  /** Kind to assign on create. Ignored when editing (uses collection.kind). */
  kind?: CollectionKind;
  onSaved?: (id: number) => void;
}

export function NewCollectionSheet({ open, onOpenChange, collection, kind, onSaved }: Props) {
  const { t } = useI18n();
  const isEdit = !!collection?.id;
  const [effectiveKind, setEffectiveKind] = useState<CollectionKind>(collection?.kind ?? kind ?? "collection");
  const subjects = useSubjects();

  const [values, setValues] = useState<FormValues>(EMPTY);
  const [submitting, setSubmitting] = useState(false);
  const setField = <K extends keyof FormValues>(key: K, value: FormValues[K]) => setValues((prev) => ({ ...prev, [key]: value }));
  // Re-seed only when the sheet opens or closes, or another collection is edited, so live edits survive.
  useOnChange([open, collection?.id], () => {
    if (open) setEffectiveKind(collection?.kind ?? kind ?? "collection");
    setValues(open && collection ? {
      name: collection.name,
      composer: collection.composer ?? "",
      catalog: collection.catalog ?? "",
      edition: collection.edition ?? "",
      notes: collection.notes ?? "",
      color: collection.color,
      defaultSubjectId: collection.defaultSubjectId,
    } : EMPTY);
  });
  const { name, composer, catalog, edition, notes, color, defaultSubjectId } = values;
  const input = {
    kind: effectiveKind,
    name: name.trim(),
    composer: composer.trim() || undefined,
    catalog: catalog.trim() || undefined,
    edition: edition.trim() || undefined,
    notes: notes.trim() || undefined,
    color,
    defaultSubjectId,
  };
  const canSave = collectionInputSchema.safeParse(input).success;
  const save = async () => {
    if (!canSave || submitting) return;
    setSubmitting(true);
    try {
      if (isEdit && collection?.id) {
        await collectionsService.update(collection.id, input);
        toast.success(t("toast.collectionUpdated"));
        onSaved?.(collection.id);
      } else {
        const id = await collectionsService.create(input);
        toast.success(t("toast.collectionCreated"));
        onSaved?.(id);
      }
      onOpenChange(false);
    } catch (e) {
      toast.error(e instanceof Error && e.message.startsWith("collection.error.") ? t(e.message) : t("errors.couldNotSave"));
    }
    setSubmitting(false);
  };

  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent side="bottom" className="h-[88vh] rounded-t-lg bg-background p-0 flex flex-col">
        <SheetHeader className="px-6 pt-6 pb-2 text-left">
          <SheetTitle className="font-serif text-3xl">
            {isEdit ? t("collections.editCollection") : t(`collections.newByKind.${effectiveKind}`)}
          </SheetTitle>
          <SheetDescription className="italic">
            {t(`collections.groupHintByKind.${effectiveKind}`)}
          </SheetDescription>
        </SheetHeader>

        <Div className="flex-1 overflow-y-auto px-6 pb-6 space-y-5">
          <HtmlLabel className="grid gap-1.5 text-xs font-medium">{t("collections.kind")}
            <Select value={effectiveKind} onValueChange={(value) => setEffectiveKind(value as CollectionKind)} ><SelectTrigger aria-label={t("collections.kind")} className="h-11 rounded-t-[8px] rounded-b-none border-0 border-b-2 border-input bg-muted px-3 text-base"><SelectValue /></SelectTrigger><SelectContent>
              {(["manual", "collection"] as const).map(k => <SelectItem key={k} value={String(k)}>{t(`collections.kind.${k}`)}</SelectItem>)}
            </SelectContent></Select>
          </HtmlLabel>
          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">{t("common.name")}</Label>
            <Input
              aria-label={t("common.name")}
              maxLength={120}
              value={name}
              onChange={(e) => setField("name", e.target.value)}
              placeholder={t(`collections.namePlaceholder.${effectiveKind}`)}
              className="bg-card text-lg h-12"
              autoFocus
            />
          </Div>

          <Div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Div className="space-y-2">
              <Label className="text-xs font-medium text-foreground">
                {effectiveKind === "manual" ? t("library.labelAuthor") : t("library.labelComposer")}
              </Label>
              <Input aria-label={effectiveKind === "manual" ? t("library.labelAuthor") : t("library.labelComposer")} maxLength={120} value={composer} onChange={(e) => setField("composer", e.target.value)} placeholder={effectiveKind === "manual" ? "Hanon" : "Chopin"} className="bg-card" />
            </Div>
            <Div className="space-y-2">
              <Label className="text-xs font-medium text-foreground">{t("collections.labelCatalog")}</Label>
              <Input aria-label={t("collections.labelCatalog")} maxLength={60} value={catalog} onChange={(e) => setField("catalog", e.target.value)} placeholder="Op. 9" className="bg-card" />
            </Div>
          </Div>

          <HtmlLabel className="grid gap-1.5 text-xs font-medium">{t("collections.edition")}<Input maxLength={120} value={edition} onChange={e => setField("edition", e.target.value)} /></HtmlLabel>
          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">{t("collections.labelColor")}</Label>
            <Div className="flex flex-wrap gap-2">
              <HtmlButton
                type="button"
                aria-pressed={!color}
                onClick={() => setField("color", undefined)}
                className={cn("min-h-11 px-3 rounded-full text-xs border", !color ? "border-foreground" : "border-input text-muted-foreground")}
              >{t("common.none")}</HtmlButton>
              {COLORS.map((c) => (
                <HtmlButton
                  key={c}
                  type="button"
                  onClick={() => setField("color", c)}
                  aria-label={t(`subjects.color.${c}`)}
                  aria-pressed={color === c}
                  className={cn(
                    "h-11 w-11 rounded-full border-2 transition-colors",
                    color === c ? "border-foreground" : "border-transparent"
                  )}
                  style={{ backgroundColor: themeColor(`key-${c}`) }}
                />
              ))}
            </Div>
          </Div>

          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">{t("collections.labelDefaultSubject")}</Label>
            <SubjectSelect subjects={subjects} value={defaultSubjectId} noneLabel={t("common.none")} onChange={(id) => setField("defaultSubjectId", id)}
              placeholder={t("common.optional")} aria-label={t("collections.labelDefaultSubject")} className="bg-card" />
          </Div>

          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">{t("collections.labelNotesOptional")}</Label>
            <Textarea aria-label={t("collections.labelNotesOptional")} maxLength={2000} value={notes} onChange={(e) => setField("notes", e.target.value)} placeholder={t("collections.notesPlaceholder")} className="bg-card" rows={3} />
          </Div>
        </Div>

        <SheetFooter className="shrink-0 px-6 py-4 pb-[calc(env(safe-area-inset-bottom)+1rem)] border-t border-border bg-background">
          <Div className="flex gap-3 w-full">
            <Button variant="ghost" onClick={() => onOpenChange(false)} className="flex-1">{t("common.cancel")}</Button>
            <Button onClick={save} disabled={!canSave || submitting} className="flex-1 whitespace-normal">
              {isEdit ? t("collections.saveChanges") : t("collections.createCollection")}
            </Button>
          </Div>
        </SheetFooter>
      </SheetContent>
    </Sheet>
  );
}
