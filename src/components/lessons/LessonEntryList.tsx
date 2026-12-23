import { useId, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { Pencil, Plus, Trash2 } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { useI18n } from "@/lib/i18n";
import { readLessonDraft, writeLessonDraft } from "@/lib/liveLesson";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { Button } from "@/components/ui/button";
import { Textarea, type TextareaProps } from "@/components/ui/textarea";
import { focusById, focusNode } from "@/ui/focus";
import { Press, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, shared, sizes, vh } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** Text stays in view while typing: grows with its content up to 40% of the screen, notes retain line breaks. */
function GrowField({ style, ...props }: TextareaProps) {
  return <Textarea {...props} style={[styles.text, style]} />;
}

type EntryId = string | number;
// Add and edit keep the text in the field, so the message can say so; a failed delete or undo uses the generic one.
const notSaved = (t: (key: string) => string) => toast.error(t("lessonLive.notSaved"));

/** Add field of a live lesson list: unsent text survives a reload under `draftScope`. */
export function LessonEntryField({ id, label, placeholder, addLabel, draftScope, multiline, onAdd }: { id: string; label: string; placeholder: string; addLabel: string; draftScope: string; multiline?: boolean; onAdd(text: string): Promise<unknown> }) {
  const { t } = useI18n();
  const [draft, setDraft] = useState(() => readLessonDraft(draftScope));
  const latest = useRef(draft);
  const [added, setAdded] = useState(""); // spoken after each add: the field just empties otherwise

  const type = (value: string) => { latest.current = value; setDraft(value); writeLessonDraft(draftScope, value); };
  const add = async () => {
    const text = latest.current.trim();
    if (!text) return;
    // Field and stored draft cleared before awaiting: a second Enter or a quick Finish finds nothing to add twice.
    type("");
    try { await onAdd(text); setAdded(`${t("toast.added")}: ${text}`); }
    catch { notSaved(t); if (!latest.current.trim()) type(text); }
  };

  return (
    <View>
      <LabelRow htmlFor={id} textStyle={styles.xsSemiboldMutedCaps}>{label}</LabelRow>
      <View style={styles.row}>
        <GrowField id={id} value={draft} onChangeText={type} placeholder={placeholder} enterKeyHint={multiline ? "enter" : "send"} onSubmit={multiline ? undefined : () => void add()} style={styles.grow} />
        <Button variant="outline" disabled={!draft.trim()} aria-label={addLabel} onPress={() => void add()}><Plus /></Button>
      </View>
      <Text role="status" style={shared.srOnly}>{added}</Text>
    </View>
  );
}

interface ListProps<T extends { id: EntryId; text: string }> {
  title: string;
  multiline?: boolean;
  /** The list's add field: focus goes there when the last row is deleted. */
  addFieldId: string;
  entries: T[];
  onEdit(id: EntryId, text: string): Promise<unknown>;
  onRemove(id: EntryId): Promise<unknown>;
  /** Undo of a removal: gets the removed entry as it was and its position. */
  onRestore(entry: T, index: number): Promise<unknown>;
}


/** Entries of a live lesson list (homework or notes), newest first: edit in place, delete with undo. */
export function LessonEntryList<T extends { id: EntryId; text: string }>({ title, multiline, addFieldId, entries, onEdit, onRemove, onRestore }: ListProps<T>) {
  const { t } = useI18n();
  const deleteWithUndo = useDeleteWithUndo();
  const errorId = useId();
  const returnFocus = useRef<EntryId | undefined>(undefined);
  const [editing, setEditing] = useState<{ id: EntryId; text: string; invalid?: boolean }>();
  const [savingEdit, setSavingEdit] = useState(false);
  const closeEdit = () => { returnFocus.current = editing?.id; setEditing(undefined); };

  const saveEdit = async () => {
    if (!editing || savingEdit) return;
    if (!editing.text.trim()) { setEditing({ ...editing, invalid: true }); return; }
    setSavingEdit(true);
    try { await onEdit(editing.id, editing.text); closeEdit(); } catch { notSaved(t); } finally { setSavingEdit(false); }
  };

  if (!entries.length) return null;
  return (
    <View>
      <Text style={styles.serifDisplaySemibold} role="heading" aria-level={2}>{title}</Text>
      <Rows style={styles.spaced} role="list" line={alpha(colors.border, 0.6)}>
        {/* Newest first; index stays the stored position for undo. */}
        {entries.map((entry, index) => [entry, index] as const).reverse().map(([entry, index]) => (
          <View key={entry.id} role="listitem">
            {editing?.id === entry.id ? (<View style={styles.rowWrap}>
                <GrowField autoFocus value={editing.text} aria-invalid={editing.invalid} aria-describedby={editing.invalid ? errorId : undefined} aria-label={`${t("common.edit")}: ${entry.text}`} disabled={savingEdit} enterKeyHint={multiline ? "enter" : "done"} onSubmit={multiline ? undefined : () => void saveEdit()}
                  onChangeText={(text) => setEditing({ id: entry.id, text })} style={[styles.box, editing.invalid && styles.box2]} />
                <Button variant="outline" disabled={savingEdit} onPress={closeEdit} style={styles.spaced2}>{t("common.cancel")}</Button>
                <Button disabled={savingEdit} onPress={() => void saveEdit()}>{t("common.save")}</Button>
                {editing.invalid && <Text id={errorId} role="alert" style={styles.xsDestructive}>{t("lessonLive.emptyEdit")}</Text>}
              </View>) : (<View style={styles.row2}>
                <Text style={styles.small}>{entry.text}</Text>
                <Press ref={(el) => { if (el && returnFocus.current === entry.id) { returnFocus.current = undefined; focusNode(el); } }} style={styles.row3} aria-label={`${t("common.edit")}: ${entry.text}`} onPress={() => setEditing({ id: entry.id, text: entry.text })} textStyle={styles.muted}><Pencil /></Press>
                <Press style={styles.row3} aria-label={`${t("common.delete")}: ${entry.text}`}
                  onPress={() => {
                    // Focus moves to the add field when the last row goes, instead of falling to the page.
                    if (entries.length === 1) focusById(addFieldId);
                    void deleteWithUndo({ remove: () => onRemove(entry.id), restore: () => onRestore(entry, index), message: t("lessonLive.removed") });
                  }} textStyle={styles.muted}><Trash2 /></Press>
              </View>)}
          </View>
        ))}
      </Rows>
    </View>
  );
}

const styles = StyleSheet.create({
  text: { minHeight: 44, fontSize: 16, lineHeight: 22, maxHeight: vh(40), paddingVertical: 10 },
  xsSemiboldMutedCaps: { fontWeight: "600", textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6 },
  row: { marginTop: 6, alignItems: "flex-end", flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 20, lineHeight: 27.5 },
  spaced: { marginTop: 4 },
  rowWrap: { flexWrap: "wrap", paddingVertical: 8, flexDirection: "row", gap: 8 },
  box: { flexBasis: "100%" },
  box2: { borderColor: colors.destructive },
  spaced2: { marginLeft: "auto" },
  xsDestructive: { color: colors.destructive, ...sizes.xs, flexBasis: "100%", flexShrink: 1 },
  row2: { alignItems: "flex-start", flexDirection: "row", gap: 4 },
  small: { fontSize: 14, lineHeight: 19.25, flex: 1, paddingVertical: 10 },
  row3: { height: 48, width: 48, alignItems: "center", justifyContent: "center", borderRadius: radius.md, flexDirection: "row" },
  muted: { color: colors.mutedForeground },
});
