import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useQuestionSections } from "@/presentation/hooks/useEntities";
import { Sheet, SheetContent, SheetHeader, SheetTitle, SheetDescription } from "@/components/ui/sheet";
import { MessageSquareQuote, BookMarked } from "@/ui/icons";
import { EmptyState } from "@/components/shared/EmptyState";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { helpRequestsService } from "@/lib/services";
import { toast } from "@/ui/toast";
import { Div, Article, P } from "@/ui/html";

interface Props {
  open: boolean;
  onOpenChange: (o: boolean) => void;
  itemId: number;
  itemTitle?: string;
}

/**
 * Quick reference and editing of the teacher's recorded answers
 * for a library item. Designed for one-handed mobile use during practice.
 */
export function TeacherAnswersSheet({ open, onOpenChange, itemId, itemTitle }: Props) {
  const { t, lang } = useI18n();
  const [editing, setEditing] = useState<{ id: number; answer: string } | null>(null);
  const [saving, setSaving] = useState(false);
  const save = async () => {
    if (!editing?.answer.trim() || saving) return;
    setSaving(true);
    try {
      await helpRequestsService.answer(editing.id, editing.answer.trim());
      setEditing(null);
      toast.success(t("toast.answerSaved"));
    } catch {
      toast.error(t("rate.failed"));
    } finally {
      setSaving(false);
    }
  };
  const item = usePresentationRead("library.item", [itemId]);
  const label = itemTitle ?? item?.title ?? "";
  const answered = usePresentationRead("helpRequests.answeredItem", [itemId])
    ?.toSorted((a, b) => (b.answeredAt ?? 0) - (a.answeredAt ?? 0));
  const sectionOf = useQuestionSections(answered);

  return (
    <Sheet open={open} onOpenChange={(value) => { if (!value) setEditing(null); onOpenChange(value); }}>
      <SheetContent
        side="bottom"
        className="h-[85vh] max-h-[85vh] rounded-t-lg bg-background p-0 flex flex-col"
      >
        <SheetHeader className="px-4 pt-6 text-left">
          <Div className="text-xs text-muted-foreground inline-flex items-center gap-1.5 wrap-anywhere">
            <BookMarked className="h-3.5 w-3.5" />
            {label}
          </Div>
          <SheetTitle className="font-serif text-2xl">{t("teacherAnswers.title")}</SheetTitle>
          <SheetDescription className="text-[0.8125rem]">
            {t("teacherAnswers.subtitle")}
          </SheetDescription>
        </SheetHeader>

        <Div className="flex-1 overflow-y-auto px-4 pt-4 pb-[calc(env(safe-area-inset-bottom)+1rem)] space-y-2.5">
          {answered === undefined ? (
            <>
              <Div className="paper-skeleton h-24" />
              <Div className="paper-skeleton h-24" />
            </>
          ) : answered.length === 0 ? (
            <EmptyState title={t("teacherAnswers.empty")} />
          ) : (
            answered.map((r) => (
              <Article
                key={r.id}
                className="paper-card border-none overflow-hidden"
              >
                <Div className="px-4 py-3 space-y-1">
                  <Div className="text-xs uppercase tracking-wider text-muted-foreground">
                    {t("teacherAnswers.question")}
                  </Div>
                  {r.segmentId !== undefined && sectionOf.has(r.segmentId) && <P className="text-xs font-medium text-muted-foreground">{sectionOf.get(r.segmentId)}</P>}
                  <P className="text-sm leading-snug whitespace-pre-wrap wrap-break-word">
                    {r.question}
                  </P>
                </Div>
                <Div className="px-4 py-3 bg-accent/30 space-y-1.5">
                  <Div className="text-xs uppercase tracking-wider text-muted-foreground inline-flex items-center gap-1.5">
                    <MessageSquareQuote className="h-3.5 w-3.5" />
                    {t("teacherAnswers.answer")}
                  </Div>
                  {editing?.id === r.id ? (
                    <Div className="space-y-2">
                      <Textarea autoFocus aria-label={t("recap.editAnswer")} rows={4} value={editing.answer} onChange={(e) => setEditing({ ...editing, answer: e.target.value })} />
                      <Div className="flex gap-2">
                        <Button variant="outline" disabled={saving} onClick={() => setEditing(null)}>{t("common.cancel")}</Button>
                        <Button disabled={saving || !editing.answer.trim()} onClick={save}>{t("recap.saveAnswer")}</Button>
                      </Div>
                    </Div>
                  ) : <>
                  <P className="text-sm leading-relaxed whitespace-pre-wrap wrap-break-word">
                    {r.answer}
                  </P>
                  <Button variant="outline" size="sm" className="min-h-11" onClick={() => r.id !== undefined && setEditing({ id: r.id, answer: r.answer ?? "" })}>{t("recap.editAnswer")}</Button>
                  </>}
                  {r.answeredAt && (
                    <Div className="text-xs text-muted-foreground tabular-nums pt-0.5">
                      {formatDate(new Date(r.answeredAt), lang, "medium")}
                    </Div>
                  )}
                </Div>
              </Article>
            ))
          )}
        </Div>
      </SheetContent>
    </Sheet>
  );
}
