import { nameTaken } from "@/lib/domain/listFilters";
import { useContext, useLayoutEffect, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { Link, useLocation, useNavigate, useParams } from "@/ui/router";
import { useSubjects, useTechniques } from "@/presentation/hooks/useEntities";
import { getSubjectLayers, getSubjectLayerLabel } from "@/lib/domain/subjectLayers";
import type { Subject, SubjectType, Technique } from "@/domain/entities/common";
import { subjectsService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { COLOR_KEYS, getSubjectColor, subjectColorCss } from "@/lib/subjectColors";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { PageHeader } from "@/components/shared/PageHeader";
import { StateNotice } from "@/components/shared/StateNotice";
import { EditSection, RowButton, RowTail } from "@/components/schedule/EditSection";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { AlertDialog, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle } from "@/components/ui/alert-dialog";
import { ChevronLeft, Plus, Trash2, ChevronRight, MoreVertical, Pencil, Check } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { PageScrollCtx } from "@/ui/context";
import { focusNode } from "@/ui/focus";
import { alpha, colors, fonts, keyColors, radius, sizes, shared } from "@/ui/theme";
import { Grid, Press, Text } from "@/ui/elements";
import { LabelRow } from "@/components/ui/label";

export function SubjectsEditor() {
  const { t } = useI18n();
  const subjects = useSubjects();
  const techniques = useTechniques();
  const { id } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const listPosition = useRef(0);
  const previousId = useRef(id);
  const heading = useRef<any>(null);
  const pageScroll = useContext(PageScrollCtx);

  useLayoutEffect(() => {
    if (id !== previousId.current) {
      pageScroll.scrollTo(id ? 0 : listPosition.current);
      focusNode(heading.current);
      previousId.current = id;
    }
  }, [id, pageScroll]);

  const back = () => {
    if (location.state?.fromStudySetup) navigate(-1);
    else navigate("/study-setup", { replace: true });
  };

  if (!subjects || !techniques)
    return (
      <View aria-label={t("common.loading")} role="status" style={styles.stack}>
        <View style={styles.panel} />
        <View style={styles.panel2} />
      </View>
    );
  const subject = subjects.find((s) => String(s.id) === id);

  return (
    <View ref={heading} style={styles.padded}>
      {id ? (<>
          <Button
            variant="ghost"
            onPress={back} style={[shared.start, styles.box]} textStyle={styles.muted}>
            <ChevronLeft />
            {t("nav.studySetup")}
          </Button>
          {subject ? (<SubjectDetail
              key={subject.id}
              subject={subject}
              all={subjects}
              techniques={techniques.filter((tech) => tech.subjectId === subject.id)}
              onDeleted={() => navigate("/study-setup", { replace: true })} />) : (<StateNotice>{t("subjects.notFound")}</StateNotice>)}
        </>) : (<>
          <PageHeader title={t("nav.studySetup")} />
          <View style={styles.stack2}>
            <SubjectGroup
              title={t("onb.subjects.instruments")}
              addLabel={t("onb.subjects.addInstrument")}
              type="instrument"
              items={subjects.filter((s) => s.type === "instrument")}
              techniques={techniques}
              all={subjects}
              onOpen={() => {
                listPosition.current = pageScroll.offset();
              }} />
            <SubjectGroup
              title={t(subjects.some(s => s.type === "composition" || s.type === "other") ? "reps.otherSubjects" : "onb.subjects.theory")}
              addLabel={t("onb.subjects.addTheory")}
              type="theory"
              items={subjects.filter((s) => s.type !== "instrument")}
              techniques={techniques}
              all={subjects}
              onOpen={() => {
                listPosition.current = pageScroll.offset();
              }} />
          </View>
        </>)}
    </View>
  );
}

function SubjectGroup({
  title,
  addLabel,
  type,
  items,
  techniques,
  all,
  onOpen,
}: {
  title: string;
  addLabel: string;
  type: SubjectType;
  items: Subject[];
  techniques: Technique[];
  all: Subject[];
  onOpen: () => void;
}) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [adding, setAdding] = useState(false);

  const submit = async (name: string) => {
    if (nameTaken(all, name))
      throw new Error(t("errors.subjectExists"));
    const id = await subjectsService.create(name, type);
    onOpen();
    navigate(`/study-setup/${id}`, { state: { fromStudySetup: true } });
  };

  return (
    <View aria-label={title} role="region">
      <View style={styles.rowBetween} role="heading" aria-level={2}>
        <Text style={styles.serifDisplaySemibold}>{title}</Text>
        <Text style={styles.numericSmallMuted}>{items.length}</Text>
      </View>
      <View style={styles.bordered} role="list">
        {items.map((subject) => (
          <View key={subject.id} role="listitem">
            <Link to={`/study-setup/${subject.id}`} state={{ fromStudySetup: true }} onPress={onOpen} style={styles.ruledRow} textStyle={styles.text}>
              <View style={[styles.box2, { backgroundColor: subjectColorCss(subject.color, subject.type, subject.customColor) }]} aria-hidden />
              <View style={styles.grow}>
                <Text style={styles.serifDisplay}>{subject.name}</Text>
                <Text style={styles.xsMuted}>
                  {t("subjects.layers")}: <Text style={styles.numeric}>{getSubjectLayers(subject).length}</Text> · {t("subjects.techniques")}: <Text style={styles.numeric}>{techniques.filter((tech) => tech.subjectId === subject.id).length}</Text> · {t("reps.modifiers")}: <Text style={styles.numeric}>{subject.practiceModifiers?.length ?? 0}</Text>
                </Text>
              </View>
              <RowTail icon={ChevronRight} />
            </Link>
          </View>
        ))}
      </View>
      {!items.length && <Text style={styles.smallMuted}>{t("common.noneDefinedYet")}</Text>}
      <View>
        {adding ? (<InlineEdit label={addLabel} onSave={submit} onCancel={() => setAdding(false)} adding />) : (<RowButton label={addLabel} icon={Plus} onPress={() => setAdding(true)} style={styles.bordered2} />)}
      </View>
    </View>
  );
}

function InlineEdit({
  value = "",
  label,
  onSave,
  onCancel,
  adding = false,
  maxLength,
}: {
  value?: string;
  label: string;
  onSave: (value: string) => Promise<void>;
  onCancel?: () => void;
  adding?: boolean;
  maxLength?: number;
}) {
  const { t } = useI18n();
  const [draft, setDraft] = useState(value);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const save = async () => {
    if (!draft.trim() || saving) return;
    setSaving(true);
    setError("");
    try { await onSave(draft.trim()); }
    catch (cause) { setError(cause instanceof Error && cause.message === t("errors.subjectExists") ? cause.message : t("errors.couldNotSave")); }
    finally { setSaving(false); }
  };
  return (
    <View
      style={styles.stack3}>
      <Input
        autoFocus
        aria-label={label}
        value={draft}
        maxLength={maxLength}
        disabled={saving} onChangeText={setDraft} onSubmit={() => void save()} style={styles.sized} />
      {error && (<Text role="alert" style={styles.smallDestructive}>
          {error}
        </Text>)}
      <View style={styles.rowWrap}>
        <Button disabled={saving || !draft.trim()} onPress={() => void save()}>
          {saving ? t("common.loading") : adding ? t("common.add") : t("common.save")}
        </Button>
        {onCancel && <Button variant="ghost" disabled={saving} onPress={onCancel}>
          {t("common.cancel")}
        </Button>}
      </View>
    </View>
  );
}

function OptionRow({
  label,
  onSave,
  onRemove,
  disabled,
}: {
  label: string;
  onSave: (value: string) => Promise<void>;
  onRemove: () => void;
  disabled: boolean;
}) {
  const { t } = useI18n();
  const [editing, setEditing] = useState(false);
  return (
    <View style={styles.bordered} role="listitem">
      {editing ? (<InlineEdit
          value={label}
          label={t("common.name")}
          onSave={async (value) => {
            await onSave(value);
            setEditing(false);
          }}
          onCancel={() => setEditing(false)} />) : (<View style={styles.row}>
          <Press
            disabled={disabled}
            onPress={() => setEditing(true)}
            style={styles.row2} textStyle={styles.base}>
            <Text style={styles.box3}>{label}</Text>
            <Pencil size={14} color={colors.mutedForeground} />
          </Press>
          <DropdownMenu>
            <DropdownMenuTrigger>
              <Button
                variant="ghost"
                size="icon"
                disabled={disabled}
                aria-label={`${t("common.more")}: ${label}`}>
                <MoreVertical size={20} />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem
                onPress={onRemove} textStyle={styles.destructive}>
                <Trash2 />
                {t("common.remove")}
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        </View>)}
    </View>
  );
}

function SubjectDetail({
  subject,
  all,
  techniques,
  onDeleted,
}: {
  subject: Subject;
  all: Subject[];
  techniques: Technique[];
  onDeleted: () => void;
}) {
  const { t } = useI18n();
  const [addingLayer, setAddingLayer] = useState(false);
  const [addingModifier, setAddingModifier] = useState(false);
  const [addingTechnique, setAddingTechnique] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const layers = getSubjectLayers(subject);
  const modifiers = subject.practiceModifiers ?? [];
  const layerLabel = (layer: string) => getSubjectLayerLabel(subject, layer, t);
  const dotColor = subjectColorCss(subject.color, subject.type, subject.customColor);
  const id = subject.id!;

  const update = async (action: () => Promise<void>) => {
    setSaving(true);
    setError("");
    try {
      await action();
    } catch {
      setError(t("errors.couldNotSave"));
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <PageHeader title={subject.name} />
      {error && (<StateNotice tone="error" style={styles.spaced}>
          {error}
        </StateNotice>)}
      <View style={styles.bordered}>
        <EditSection label={t("common.name")} title={t("subjects.editSubjectName")} summary={subject.name}>
          <InlineEdit
            label={t("subjects.editSubjectName")}
            value={subject.name}
            onSave={async (name) => {
              if (nameTaken(all, name, id))
                throw new Error(t("errors.subjectExists"));
              await subjectsService.rename(id, name);
            }} />
        </EditSection>
        <EditSection label={`${t("subjects.layers")} · ${layers.length}`} title={t("subjects.layers")}
          summary={<Text numberOfLines={2}>{layers.length ? layers.map(layerLabel).join(", ") : t("subjects.layersHint")}</Text>}>
          <Text style={styles.smallMuted2}>{t("subjects.layersHelp")}</Text>
          <View role="list">
            {layers.map((layer) => (
              <OptionRow key={layer} label={layerLabel(layer)} disabled={saving}
                onSave={(name) => subjectsService.renameLayer(id, layer, name)}
                onRemove={() => void update(() => subjectsService.removeLayer(id, layer))} />
            ))}
          </View>
          {addingLayer ? (
            <InlineEdit label={t("subjects.addLayer")} adding onCancel={() => setAddingLayer(false)}
              onSave={async (name) => { await subjectsService.addLayer(id, name); setAddingLayer(false); }} />
          ) : (
            <Button variant="outline" onPress={() => setAddingLayer(true)}><Plus />{t("subjects.addLayer")}</Button>
          )}
        </EditSection>
        <EditSection label={`${t("subjects.techniques")} · ${techniques.length}`} title={t("subjects.techniques")}
          summary={<Text numberOfLines={2}>{techniques.length ? techniques.map((tech) => tech.name).join(", ") : t("subjects.techniquesHint")}</Text>}>
          {!techniques.length && <Text style={styles.smallMuted2}>{t("subjects.techniquesHint")}</Text>}
          <View role="list">
            {techniques.map((tech) => (
              <OptionRow key={tech.id} label={tech.name} disabled={saving}
                onSave={(name) => subjectsService.renameTechnique(tech.id, name)}
                onRemove={() => void update(() => subjectsService.removeTechnique(tech.id))} />
            ))}
          </View>
          {addingTechnique ? (
            <InlineEdit label={t("subjects.addTechnique")} adding onCancel={() => setAddingTechnique(false)}
              onSave={async (name) => {
                if (!nameTaken(techniques, name))
                  await subjectsService.addTechnique(id, name);
                setAddingTechnique(false);
              }} />
          ) : (
            <Button variant="outline" onPress={() => setAddingTechnique(true)}><Plus />{t("subjects.addTechnique")}</Button>
          )}
        </EditSection>
        <EditSection label={`${t("reps.modifiers")} · ${modifiers.length}`} title={t("reps.modifiers")}
          summary={<Text numberOfLines={2}>{modifiers.length ? modifiers.join(", ") : t("reps.modifierHint")}</Text>}>
          <Text style={styles.smallMuted2}>{t("reps.modifierHint")}</Text>
          <View role="list">
            {modifiers.map((name) => <OptionRow key={name} label={name} disabled={saving}
              onSave={(value) => subjectsService.setPracticeModifiers(id, modifiers.map((modifier) => modifier === name ? value : modifier))}
              onRemove={() => void update(() => subjectsService.setPracticeModifiers(id, modifiers.filter((modifier) => modifier !== name)))} />)}
          </View>
          {addingModifier ? <InlineEdit label={t("reps.addModifier")} adding maxLength={120} onCancel={() => setAddingModifier(false)} onSave={async (name) => {
            await subjectsService.setPracticeModifiers(id, [...modifiers, name]);
            setAddingModifier(false);
          }} /> : <Button variant="outline" onPress={() => setAddingModifier(true)}><Plus />{t("reps.addModifier")}</Button>}
        </EditSection>
        <EditSection label={t("subjects.appearance")}
          summary={<View style={styles.row}><View style={[styles.box2, { backgroundColor: dotColor }]} aria-hidden /><Text style={styles.box3}>{subject.customColor ?? t(`subjects.color.${getSubjectColor(subject.color, subject.type)}`)}</Text></View>}>
          <Text style={styles.smallMuted2}>{t("subjects.colorLabel")}</Text>
          <Grid style={styles.column} columns={5} gap={12}>
            {COLOR_KEYS.map((color) => {
              const selected = !subject.customColor && getSubjectColor(subject.color, subject.type) === color;
              return (
                <Press key={color} disabled={saving} onPress={() => void update(() => subjectsService.setColor(id, color))}
                  style={[styles.row3, selected && styles.box4, { backgroundColor: keyColors[color] }]} aria-label={t(`subjects.color.${color}`)} aria-pressed={selected}>
                  {selected && <Check size={20} color="#fff" />}
                </Press>
              );
            })}
          </Grid>
          <LabelRow style={styles.row4} textStyle={styles.small}>
            <View aria-hidden style={[styles.bordered3, { backgroundColor: dotColor }]} />
            <Input key={subject.customColor ?? ""} disabled={saving} defaultValue={subject.customColor ?? ""} placeholder="#a0522d" maxLength={7}
              onEndEditing={(e) => { const hex = e.nativeEvent.text.trim().toLowerCase(); if (/^#[0-9a-f]{6}$/.test(hex) && hex !== subject.customColor) void update(() => subjectsService.setCustomColor(id, hex)); }} style={styles.bordered4} />
            {t("subjects.customColor")}
          </LabelRow>
          {subject.customColor && <Button variant="ghost" disabled={saving} onPress={() => void update(() => subjectsService.setCustomColor(id, undefined))}>{t("common.reset")}</Button>}
        </EditSection>
      </View>
      <View style={styles.bordered5}>
        <RowButton label={t("subjects.deleteSubject")} icon={Trash2} destructive disabled={saving} onPress={() => setConfirmDelete(true)} />
      </View>
      <AlertDialog
        open={confirmDelete}
        onOpenChange={(open) => {
          if (!saving) setConfirmDelete(open);
        }}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>{t("dialog.deleteSubject", { name: subject.name })}</AlertDialogTitle>
            <AlertDialogDescription>{t("dialog.deleteSubjectDesc")}</AlertDialogDescription>
          </AlertDialogHeader>
          {error && (
            <Text role="alert" style={styles.smallDestructive}>
              {error}
            </Text>
          )}
          <AlertDialogFooter>
            <AlertDialogCancel disabled={saving} style={styles.sized2}>{t("common.cancel")}</AlertDialogCancel>
            <Button
              disabled={saving}
              variant="destructive"
              onPress={() =>
                void update(async () => {
                  await subjectsService.remove(id);
                  toast.success(t("toast.subjectDeleted"));
                  onDeleted();
                })}>
              {saving ? t("common.loading") : t("common.delete")}
            </Button>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 16 },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 80 },
  panel2: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160 },
  padded: { paddingBottom: 32 },
  box: { marginBottom: 16, paddingHorizontal: 0 },
  muted: { textAlign: "left", color: colors.mutedForeground },
  stack2: { gap: 32 },
  rowBetween: { marginBottom: 8, alignItems: "center", justifyContent: "space-between", flexDirection: "row" },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl2, flexShrink: 1 },
  numericSmallMuted: { fontFamily: fonts.numeric, fontWeight: "400", ...sizes.sm, color: colors.mutedForeground, flexShrink: 1 },
  bordered: { borderBottomWidth: 1, borderColor: colors.border },
  ruledRow: { width: "100%", alignItems: "center", borderTopWidth: 1, borderColor: colors.border, paddingVertical: 12, minHeight: 72, flexDirection: "row", gap: 12 },
  text: { textAlign: "left" },
  box2: { height: 12, width: 12, borderRadius: radius.full },
  grow: { flex: 1 },
  serifDisplay: { fontFamily: fonts.serif, fontSize: 20, lineHeight: 27.5 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, marginTop: 2 },
  numeric: { fontFamily: fonts.numeric },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, paddingVertical: 12 },
  bordered2: { borderTopWidth: 0 },
  stack3: { paddingVertical: 8, gap: 12 },
  sized: { height: 48 },
  smallDestructive: { color: colors.destructive, ...sizes.sm },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  row: { alignItems: "center", flexDirection: "row", gap: 8 },
  row2: { minHeight: 48, flex: 1, alignItems: "center", borderRadius: radius.md, paddingVertical: 12, flexDirection: "row", gap: 8 },
  base: { textAlign: "left", ...sizes.base },
  box3: { flexShrink: 1 },
  destructive: { color: colors.destructive },
  spaced: { marginBottom: 16 },
  smallMuted2: { color: colors.mutedForeground, ...sizes.sm },
  column: { maxWidth: 384 },
  row3: { height: 48, width: 48, alignItems: "center", justifyContent: "center", borderRadius: radius.full, flexDirection: "row" },
  box4: { outlineWidth: 2, outlineColor: colors.foreground, outlineOffset: 2 },
  row4: { minHeight: 48, alignItems: "center", flexDirection: "row", gap: 12 },
  small: { ...sizes.sm },
  bordered3: { height: 48, width: 48, borderRadius: 4, borderWidth: 1, borderColor: colors.border },
  bordered4: { height: 48, width: 112, borderRadius: 4, borderWidth: 1, borderColor: colors.border, paddingHorizontal: 8 },
  bordered5: { marginTop: 32, borderBottomWidth: 1, borderColor: colors.border },
  sized2: { minHeight: 44 },
});
