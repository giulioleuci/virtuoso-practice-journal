import { useId, useRef, useState } from "react";
import { Pencil, Plus, Trash2 } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { readLessonDraft, writeLessonDraft } from "@/lib/liveLesson";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { Button } from "@/components/ui/button";
import { Textarea, type TextareaProps } from "@/components/ui/textarea";
import { focusById, focusNode } from "@/ui/focus";
import { Div, Label, Form, P, Section, H2, Ul, Li, Button as HtmlButton } from "@/ui/html";

/** Text stays in view while typing: grows with its content up to 40% of the screen, notes retain line breaks. */
function GrowField({ className, ...props }: TextareaProps) {
  return <Textarea rows={1} {...props} className={cn("min-h-11 max-h-[40vh] py-2.5 text-base leading-snug md:text-[0.8125rem]", className)} />;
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
    <Div>
      <Label htmlFor={id} className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">{label}</Label>
      <Form className="mt-1.5 flex items-end gap-2" onSubmit={(e) => { e.preventDefault(); void add(); }}>
        <GrowField id={id} value={draft} onChange={(e) => type(e.target.value)} placeholder={placeholder} enterKeyHint={multiline ? "enter" : "send"} className="min-w-0 flex-1" />
        <Button type="submit" variant="outline" className="min-h-11 shrink-0" disabled={!draft.trim()} aria-label={addLabel}><Plus aria-hidden="true" /></Button>
      </Form>
      <P role="status" className="sr-only">{added}</P>
    </Div>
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

const iconBtn = "inline-flex h-12 w-12 shrink-0 items-center justify-center rounded-md text-muted-foreground hover:text-foreground";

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
    <Section>
      <H2 className="text-xl font-semibold leading-snug">{title}</H2>
      <Ul className="mt-1 divide-y divide-border/60">
        {/* Newest first; index stays the stored position for undo. */}
        {entries.map((entry, index) => [entry, index] as const).reverse().map(([entry, index]) => (
          <Li key={entry.id}>
            {editing?.id === entry.id ? (
              <Form className="flex flex-wrap gap-2 py-2" onSubmit={(e) => { e.preventDefault(); void saveEdit(); }}>
                <GrowField autoFocus value={editing.text} aria-invalid={editing.invalid} aria-describedby={editing.invalid ? errorId : undefined} aria-label={`${t("common.edit")}: ${entry.text}`} disabled={savingEdit} enterKeyHint={multiline ? "enter" : "done"}
                  onChange={(e) => setEditing({ id: entry.id, text: e.target.value })} className={cn("min-w-0 basis-full", editing.invalid && "border-destructive")} />
                <Button type="button" variant="outline" className="ml-auto min-h-11" disabled={savingEdit} onClick={closeEdit}>{t("common.cancel")}</Button>
                <Button type="submit" className="min-h-11" disabled={savingEdit}>{t("common.save")}</Button>
                {editing.invalid && <P id={errorId} role="alert" className="basis-full text-xs text-destructive">{t("lessonLive.emptyEdit")}</P>}
              </Form>
            ) : (
              <Div className="flex items-start gap-1">
                <P className="min-w-0 flex-1 py-2.5 text-sm leading-snug whitespace-pre-wrap wrap-anywhere">{entry.text}</P>
                <HtmlButton type="button" ref={(el) => { if (el && returnFocus.current === entry.id) { returnFocus.current = undefined; focusNode(el); } }} className={iconBtn} aria-label={`${t("common.edit")}: ${entry.text}`} onClick={() => setEditing({ id: entry.id, text: entry.text })}><Pencil className="h-4 w-4" /></HtmlButton>
                <HtmlButton type="button" className={`${iconBtn} hover:text-destructive`} aria-label={`${t("common.delete")}: ${entry.text}`}
                  onClick={() => {
                    // Focus moves to the add field when the last row goes, instead of falling to the page.
                    if (entries.length === 1) focusById(addFieldId);
                    void deleteWithUndo({ remove: () => onRemove(entry.id), restore: () => onRestore(entry, index), message: t("lessonLive.removed") });
                  }}><Trash2 className="h-4 w-4" /></HtmlButton>
              </Div>
            )}
          </Li>
        ))}
      </Ul>
    </Section>
  );
}
