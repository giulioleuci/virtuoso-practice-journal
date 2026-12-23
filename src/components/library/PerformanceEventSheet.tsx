import { useLock } from "@/hooks/useLock";
import { matchesSearch } from "@/lib/domain/listFilters";
import { useEffect, useMemo, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { usePerformableLibrary, useSubjects } from "@/presentation/hooks/useEntities";
import type { PerformanceEvent, PerformanceKind } from "@/domain/entities/performance";
import { useI18n } from "@/lib/i18n";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { DateField, Input } from "@/components/ui/input";
import { Label, LabelRow } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { performancesService } from "@/lib/services";
import { today } from "@/lib/date";
import { toast } from "@/ui/toast";
import { useOnChange } from "@/hooks/useOnChange";
import { Grid, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

const KINDS: PerformanceKind[] = ["concert", "exam", "audition"];

interface Props {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  event?: PerformanceEvent | null;
  /** Item ids already in this event's programme. */
  programme?: number[];
}

export function PerformanceEventSheet({ open, onOpenChange, event, programme }: Props) {
  const { t } = useI18n();
  const subjects = useSubjects();
  const pieces = usePerformableLibrary();
  const isEdit = !!event?.id;

  const [name, setName] = useState("");
  const [kind, setKind] = useState<PerformanceKind>("concert");
  const [date, setDate] = useState(today());
  const [venue, setVenue] = useState("");
  const [subjectId, setSubjectId] = useState<number | undefined>();
  const [saving, setSaving] = useLock();
  const [itemIds, setItemIds] = useState<number[]>([]);
  // shortcut: retries keep the event ID only while open; atomic event/programme writes need repository work.
  const savedEvent = useRef<{ id?: number; createdAt: number }>({ createdAt: 0 });
  const [search, setSearch] = useState("");
  const [saveError, setSaveError] = useState<string>();

  useOnChange([open, event?.id], () => {
    if (!open) return;
    setSearch("");
    setSaveError(undefined);
    setName(event?.name ?? "");
    setKind(event?.kind ?? "concert");
    setDate(event?.date ?? today());
    setVenue(event?.venue ?? "");
    setSubjectId(event?.subjectId);
    setItemIds(programme ?? []);
  });
  useEffect(() => {
    if (open) savedEvent.current = { id: event?.id, createdAt: event?.createdAt ?? Date.now() };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, event?.id]);

  const sortedPieces = useMemo(
    () => (pieces ?? []).filter(piece => matchesSearch(search, piece.title, piece.composer)).sort((a, b) => a.title.localeCompare(b.title)),
    [pieces, search]
  );

  const canSave = name.trim().length > 0 && !!date;

  const save = async () => {
    if (!canSave || saving) return;
    if (!setSaving(true)) return;
    setSaveError(undefined);
    let metadataSaved = false;
    try {
    const id = await performancesService.upsertEvent({
      id: savedEvent.current.id,
      name: name.trim(),
      kind,
      date,
      venue: venue.trim() || undefined,
      subjectId,
      createdAt: savedEvent.current.createdAt,
    });
    savedEvent.current.id = id;
    metadataSaved = true;
    await performancesService.setEventItems(id, itemIds);
    toast.success(isEdit ? t("toast.updated") : t("toast.added"));
    onOpenChange(false);
    } catch (error) {
      const message = metadataSaved ? t("performances.programmeSaveFailed") : error instanceof Error && /^(library|performances)\.error\./.test(error.message) ? t(error.message) : t("errors.couldNotSave");
      setSaveError(message);
      toast.error(message);
    }
    finally { setSaving(false); }
  };

  const toggle = (id: number) =>
    setItemIds((current) => (current.includes(id) ? current.filter((value) => value !== id) : [...current, id]));

  return (
    <ResponsiveSheet
      open={open}
      onOpenChange={value => { if (!saving) onOpenChange(value); }}
      title={isEdit ? t("performances.edit") : t("performances.new")}
      description={t("performances.hint")}
      footer={<View style={styles.row}>
          <Button variant="ghost" disabled={saving} onPress={() => onOpenChange(false)} style={styles.grow}>{t("common.cancel")}</Button>
          <Button disabled={!canSave || saving} onPress={save} style={styles.grow}>{t("common.save")}</Button>
        </View>}>
      {saveError && <Text role="alert" style={styles.smallDestructive}>{saveError}</Text>}
      <View style={styles.stack}>
        <Label textStyle={styles.xsMediumForeground}>{t("common.name")}</Label>
        <Input aria-label={t("common.name")} value={name} placeholder={t("performances.namePlaceholder")} onChangeText={setName} style={styles.sized} />
      </View>

      <Grid columns={2} gap={12}>
        <View style={styles.stack}>
          <Label textStyle={styles.xsMediumForeground}>{t("performances.kind")}</Label>
          <Select value={kind} onValueChange={(value) => setKind(value as PerformanceKind)}>
            <SelectTrigger aria-label={t("performances.kind")} style={styles.card}><SelectValue /></SelectTrigger>
            <SelectContent>
              {KINDS.map((option) => (
                <SelectItem key={option} value={option}>{t(`performances.kind.${option}`)}</SelectItem>
              ))}
            </SelectContent>
          </Select>
        </View>
        <View style={styles.stack}>
          <Label textStyle={styles.xsMediumForeground}>{t("common.date")}</Label>
          <DateField aria-label={t("common.date")} value={date} onChange={setDate} />
        </View>
      </Grid>

      <View style={styles.stack}>
        <Label textStyle={styles.xsMediumForeground}>{t("performances.venue")}</Label>
        <Input aria-label={t("performances.venue")} value={venue} onChangeText={setVenue} />
      </View>

      <View style={styles.stack}>
        <Label textStyle={styles.xsMediumForeground}>{t("common.subject")}</Label>
        <Select value={subjectId !== undefined ? String(subjectId) : ""} onValueChange={(value) => setSubjectId(Number(value))}>
          <SelectTrigger aria-label={t("common.subject")} style={styles.card}><SelectValue placeholder={t("tasks.pickSubject")} /></SelectTrigger>
          <SelectContent>
            {(subjects ?? []).map((subject) => (
              <SelectItem key={subject.id} value={String(subject.id)}>{subject.name}</SelectItem>
            ))}
          </SelectContent>
        </Select>
      </View>

      <View style={styles.stack}>
        <Label textStyle={styles.xsMediumForeground}>
          {t("performances.programme")} · {itemIds.length}
        </Label>
        <Input aria-label={t("library.searchTitleComposer")} placeholder={t("library.searchTitleComposer")} value={search} search onChangeText={setSearch} />
        {pieces !== undefined && sortedPieces.length === 0 && <Text style={styles.smallMuted}>{t("common.noResults")}</Text>}
        <View style={styles.stack2} role="list">
          {sortedPieces.map((piece) => (
            <View key={piece.id} role="listitem">
              <LabelRow style={styles.cardRow}>
                <Checkbox
                  checked={piece.id !== undefined && itemIds.includes(piece.id)}
                  onCheckedChange={() => piece.id !== undefined && toggle(piece.id)} style={styles.spaced} />
                <View style={styles.box}>
                  <Text style={styles.serifBase}>{piece.title}</Text>
                  {piece.composer && <Text style={styles.xsMuted}>{piece.composer}</Text>}
                </View>
              </LabelRow>
            </View>
          ))}
        </View>
      </View>
    </ResponsiveSheet>
  );
}

const styles = StyleSheet.create({
  row: { width: "100%", flexDirection: "row", gap: 12 },
  grow: { flex: 1 },
  smallDestructive: { color: colors.destructive, ...sizes.sm },
  stack: { gap: 8 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  sized: { height: 48 },
  card: { backgroundColor: colors.card },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  stack2: { gap: 4 },
  cardRow: { backgroundColor: colors.card, borderWidth: 1, borderColor: colors.border, borderRadius: radius.md, alignItems: "flex-start", padding: 12, minHeight: 44, flexDirection: "row", gap: 12 },
  spaced: { marginTop: 4 },
  box: { flexShrink: 1 },
  serifBase: { fontFamily: fonts.serif, fontSize: 16, lineHeight: 20 },
  xsMuted: { color: colors.mutedForeground, fontStyle: "italic", ...sizes.xs },
});
