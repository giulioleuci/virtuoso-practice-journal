import { useLock } from "@/hooks/useLock";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { colors, fonts, keyColors, radius, sizes, useWide } from "@/ui/theme";
import { useSubjects } from "@/presentation/hooks/useEntities";
import type { Collection } from "@/domain/entities/collection";
import type { ColorKey, CollectionKind } from "@/domain/entities/common";
import { useI18n } from "@/lib/i18n";
import { useOnChange } from "@/hooks/useOnChange";
import { Sheet, SheetContent, SheetHeader, SheetTitle, SheetDescription, SheetFooter, SheetBody } from "@/components/ui/sheet";
import { Input } from "@/components/ui/input";
import { Label, LabelRow } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { Button } from "@/components/ui/button";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { collectionsService } from "@/lib/services";
import { collectionInputSchema } from "@/lib/schemas";
import { toast } from "@/ui/toast";
import { Grid, Press } from "@/ui/elements";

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
  const wide = useWide();
  const { t } = useI18n();
  const isEdit = !!collection?.id;
  const [effectiveKind, setEffectiveKind] = useState<CollectionKind>(collection?.kind ?? kind ?? "collection");
  const subjects = useSubjects();

  const [values, setValues] = useState<FormValues>(EMPTY);
  const [submitting, setSubmitting] = useLock();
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
    if (!setSubmitting(true)) return;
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
      <SheetContent height={0.88} scroll={false}>
        <SheetHeader style={styles.padded}>
          <SheetTitle style={styles.serifDisplay}>
            {isEdit ? t("collections.editCollection") : t(`collections.newByKind.${effectiveKind}`)}
          </SheetTitle>
          <SheetDescription style={styles.italic}>
            {t(`collections.groupHintByKind.${effectiveKind}`)}
          </SheetDescription>
        </SheetHeader>

        <SheetBody style={styles.stack}>
          <LabelRow style={styles.stack2} textStyle={styles.xsMedium}>{t("collections.kind")}
            <Select value={effectiveKind} onValueChange={(value) => setEffectiveKind(value as CollectionKind)}><SelectTrigger aria-label={t("collections.kind")} style={styles.panel2} textStyle={styles.base}><SelectValue /></SelectTrigger><SelectContent>
              {(["manual", "collection"] as const).map(k => <SelectItem key={k} value={String(k)}>{t(`collections.kind.${k}`)}</SelectItem>)}
            </SelectContent></Select>
          </LabelRow>
          <View style={styles.stack3}>
            <Label textStyle={styles.xsMediumForeground}>{t("common.name")}</Label>
            <Input
              aria-label={t("common.name")}
              maxLength={120}
              value={name}
              placeholder={t(`collections.namePlaceholder.${effectiveKind}`)}
              autoFocus onChangeText={(value) => setField("name", value)} style={styles.large} />
          </View>

          <Grid columns={wide ? 2 : 1} gap={12}>
            <View style={styles.stack3}>
              <Label textStyle={styles.xsMediumForeground}>
                {effectiveKind === "manual" ? t("library.labelAuthor") : t("library.labelComposer")}
              </Label>
              <Input aria-label={effectiveKind === "manual" ? t("library.labelAuthor") : t("library.labelComposer")} maxLength={120} value={composer} placeholder={effectiveKind === "manual" ? "Hanon" : "Chopin"} onChangeText={(value) => setField("composer", value)} />
            </View>
            <View style={styles.stack3}>
              <Label textStyle={styles.xsMediumForeground}>{t("collections.labelCatalog")}</Label>
              <Input aria-label={t("collections.labelCatalog")} maxLength={60} value={catalog} placeholder="Op. 9" onChangeText={(value) => setField("catalog", value)} />
            </View>
          </Grid>

          <LabelRow style={styles.stack2} textStyle={styles.xsMedium}>{t("collections.edition")}<Input maxLength={120} value={edition} onChangeText={(value) => setField("edition", value)} /></LabelRow>
          <View style={styles.stack3}>
            <Label textStyle={styles.xsMediumForeground}>{t("collections.labelColor")}</Label>
            <View style={styles.rowWrap}>
              <Press
                aria-pressed={!color}
                onPress={() => setField("color", undefined)}
                style={[styles.bordered, !color ? styles.box : styles.box2]} textStyle={[styles.xs, !(!color) && styles.muted]}>{t("common.none")}</Press>
              {COLORS.map((c) => (
                <Press
                  key={c}
                  onPress={() => setField("color", c)}
                  aria-label={t(`subjects.color.${c}`)}
                  aria-pressed={color === c}
                  style={[styles.bordered2, color === c ? styles.box : styles.box3, { backgroundColor: keyColors[c] }]}></Press>
              ))}
            </View>
          </View>

          <View style={styles.stack3}>
            <Label textStyle={styles.xsMediumForeground}>{t("collections.labelDefaultSubject")}</Label>
            <SubjectSelect subjects={subjects} value={defaultSubjectId} noneLabel={t("common.none")} onChange={(id) => setField("defaultSubjectId", id)}
              placeholder={t("common.optional")} aria-label={t("collections.labelDefaultSubject")} style={styles.card} />
          </View>

          <View style={styles.stack3}>
            <Label textStyle={styles.xsMediumForeground}>{t("collections.labelNotesOptional")}</Label>
            <Textarea aria-label={t("collections.labelNotesOptional")} maxLength={2000} value={notes} placeholder={t("collections.notesPlaceholder")} onChangeText={(value) => setField("notes", value)} />
          </View>
        </SheetBody>

        <SheetFooter style={styles.panel3}>
          <View style={styles.row}>
            <Button variant="ghost" onPress={() => onOpenChange(false)} style={styles.grow}>{t("common.cancel")}</Button>
            <Button onPress={save} disabled={!canSave || submitting} style={styles.grow}>
              {isEdit ? t("collections.saveChanges") : t("collections.createCollection")}
            </Button>
          </View>
        </SheetFooter>
      </SheetContent>
    </Sheet>
  );
}

const styles = StyleSheet.create({
  padded: { paddingHorizontal: 24, paddingTop: 24, paddingBottom: 8 },
  text: { textAlign: "left" },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl3 },
  italic: { fontStyle: "italic" },
  stack: { paddingHorizontal: 24, paddingBottom: 24, gap: 20 },
  stack2: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  panel2: { height: 44, borderTopLeftRadius: 8, borderTopRightRadius: 8, borderBottomLeftRadius: 0, borderBottomRightRadius: 0, borderTopWidth: 0, borderRightWidth: 0, borderBottomWidth: 2, borderLeftWidth: 0, borderColor: colors.input, backgroundColor: colors.muted, paddingHorizontal: 12 },
  base: { ...sizes.base },
  stack3: { gap: 8 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  large: { ...sizes.lg, height: 48 },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  bordered: { minHeight: 44, paddingHorizontal: 12, borderRadius: radius.full, borderWidth: 1, borderColor: colors.border, alignItems: "center", justifyContent: "center", flexShrink: 1 },
  box: { borderColor: colors.foreground },
  box2: { borderColor: colors.input },
  xs: { ...sizes.xs },
  muted: { color: colors.mutedForeground },
  bordered2: { height: 44, width: 44, borderRadius: radius.full, borderWidth: 2, borderColor: colors.border, alignItems: "center", justifyContent: "center" },
  box3: { borderColor: colors.transparent },
  card: { backgroundColor: colors.card },
  panel3: { paddingHorizontal: 24 },
  row: { width: "100%", flexDirection: "row", gap: 12 },
  grow: { flex: 1 },
});
