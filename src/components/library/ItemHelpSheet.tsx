import { useState } from "react";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useQuestionSections, useSegmentsByItem } from "@/presentation/hooks/useEntities";
import { nativeSelect } from "@/components/diary/WhenFields";
import { helpRequestsService } from "@/lib/services";
import { Sheet, SheetContent, SheetHeader, SheetTitle, SheetDescription } from "@/components/ui/sheet";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { Accordion, AccordionItem, AccordionTrigger, AccordionContent } from "@/components/ui/accordion";
import { MessageCircleQuestion, MessageSquareQuote, Plus, X, CheckCircle2 } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { EmptyState } from "@/components/shared/EmptyState";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { useBusyAction } from "@/hooks/useBusyAction";
import { Label, Div, Span, Button as HtmlButton } from "@/ui/html";
import { NativeSelect, Option } from "@/components/ui/select";

interface Props {
  open: boolean;
  onOpenChange: (o: boolean) => void;
  itemId: number;
  itemTitle: string;
  /** Section preselected for a new question, e.g. the one being practiced. */
  segmentId?: number;
}

/** Optional section a question is about; renders nothing for an item without sections. */
export function QuestionSectionSelect({ itemId, value, onChange }: { itemId?: number; value?: number; onChange: (segmentId: number | undefined) => void }) {
  const { t } = useI18n();
  const segments = useSegmentsByItem(itemId);
  if (!segments?.length) return null;
  return (
    <Label className="grid gap-1 text-sm">
      {t("help.section")}
      <NativeSelect className={nativeSelect} value={value ?? ""} onChange={(e) => onChange(e.target.value ? Number(e.target.value) : undefined)}>
        <Option value="">{t("progress.allSegments")}</Option>
        {segments.map((segment) => <Option key={segment.id} value={segment.id}>{segment.label}</Option>)}
      </NativeSelect>
    </Label>
  );
}

/** Question list and composer for one library item (used in the item page and in the sheet). */
export function ItemQuestions({ itemId, segmentId: initialSegment }: { itemId: number; segmentId?: number }) {
  const { t, lang } = useI18n();
  const reqs = usePresentationRead("helpRequests.item", [itemId]);
  const sectionOf = useQuestionSections(reqs);

  const [draft, setDraft] = useState("");
  const [segmentId, setSegmentId] = useState(initialSegment);
  const [answers, setAnswers] = useState<Record<number, string>>({});
  const [deleteId, setDeleteId] = useState<number | null>(null);
  const [pending, run] = useBusyAction();

  const addQuestion = () => {
    if (!draft.trim()) return;
    void run(async () => {
      await helpRequestsService.add(itemId, draft.trim(), segmentId);
      setDraft("");
      toast.success(t("help.questionSaved"));
    });
  };

  const saveAnswer = (id: number) => {
    const text = (answers[id] ?? "").trim();
    if (!text) return;
    void run(async () => {
      await helpRequestsService.answer(id, text);
      setAnswers((a) => { const c = { ...a }; delete c[id]; return c; });
      toast.success(t("toast.answerSaved"));
    });
  };

  const sorted = (reqs ?? []).toSorted((a, b) => Number(a.resolved) - Number(b.resolved) || b.createdAt - a.createdAt);

  return (
    <Div className="space-y-4">
          {/* New question composer */}
          <Div className="paper-card border-none p-4 space-y-3">
            <Div className="text-xs uppercase tracking-wider text-muted-foreground">
              {t("help.newQuestion")}
            </Div>
            <Textarea
              aria-label={t("help.newQuestion")}
              rows={3}
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
              placeholder={t("help.questionPlaceholder")}
              className="resize-none text-sm"
            />
            <QuestionSectionSelect itemId={itemId} value={segmentId} onChange={setSegmentId} />
            <Button
              onClick={addQuestion}
              disabled={pending || !draft.trim()}
              className="w-full h-11 gap-2"
            >
              <Plus className="h-4 w-4" />
              {t("help.newQuestion")}
            </Button>
          </Div>

          {reqs === undefined ? <Div className="paper-skeleton h-24" /> : sorted.length === 0 ? (
            <EmptyState title={t("help.noQuestions")} />
          ) : (
            <Accordion type="single" collapsible className="border-t border-border">
              {sorted.map((r) => {
                const isAnswering = answers[r.id!] !== undefined;
                return (
                  <AccordionItem
                    key={r.id}
                    value={String(r.id)}
                    className="overflow-hidden border-b border-border"
                  >
                    <AccordionTrigger className="group px-3 py-3 hover:no-underline gap-2">
                      <Div className="flex items-start gap-2 flex-1 min-w-0 text-left">
                        {r.resolved ? (
                          <CheckCircle2 className="h-4 w-4 mt-0.5 shrink-0 text-muted-foreground" />
                        ) : (
                          <MessageCircleQuestion className="h-4 w-4 mt-0.5 shrink-0 text-primary" />
                        )}
                        <Span className="flex-1 min-w-0">
                          {r.segmentId !== undefined && sectionOf.has(r.segmentId) && <Span className="block text-xs font-medium text-muted-foreground">{sectionOf.get(r.segmentId)}</Span>}
                          <Span className="block text-sm leading-snug group-data-[state=closed]:line-clamp-2 group-data-[state=open]:whitespace-pre-wrap group-data-[state=open]:wrap-break-word">
                            {r.question}
                          </Span>
                        </Span>
                      </Div>
                    </AccordionTrigger>
                    <AccordionContent className="p-0">
                      {r.answer && !isAnswering ? (
                        <Div className="px-4 py-3 bg-accent/30 space-y-1.5">
                          <Div className="text-xs uppercase tracking-wider text-muted-foreground inline-flex items-center gap-1.5">
                            <MessageSquareQuote className="h-3.5 w-3.5" />
                            {t("recap.saveAnswer")}
                          </Div>
                          <Div className="text-sm leading-relaxed whitespace-pre-wrap wrap-break-word">
                            {r.answer}
                          </Div>
                          {r.answeredAt && (
                            <Div className="text-xs text-muted-foreground tabular-nums pt-0.5">
                              {formatDate(new Date(r.answeredAt), lang, "medium")}
                            </Div>
                          )}
                        </Div>
                      ) : isAnswering ? (
                        <Div className="px-4 py-3 bg-accent/30 space-y-2">
                          <Textarea
                            aria-label={t("recap.editAnswer")}
                            rows={4}
                            value={answers[r.id!] ?? ""}
                            onChange={(e) => setAnswers((a) => ({ ...a, [r.id!]: e.target.value }))}
                            placeholder={t("help.answerPlaceholder")}
                            className="resize-none text-sm bg-background"
                            autoFocus
                          />
                          <Div className="flex gap-2">
                            <Button
                              variant="outline"
                              onClick={() => setAnswers((a) => { const c = { ...a }; delete c[r.id!]; return c; })}
                              className="flex-1 min-h-11"
                            >
                              {t("common.cancel")}
                            </Button>
                            <Button
                              onClick={() => r.id && saveAnswer(r.id)}
                              disabled={pending || !(answers[r.id!] ?? "").trim()}
                              className="flex-2 min-h-11"
                            >
                              {t("recap.saveAnswer")}
                            </Button>
                          </Div>
                        </Div>
                      ) : null}

                      {/* Action bar */}
                      <Div className="flex items-stretch border-t border-border/50 divide-x divide-border/50">
                        {!isAnswering && (
                          <HtmlButton
                            disabled={pending}
                            onClick={() => setAnswers((a) => ({ ...a, [r.id!]: r.answer ?? "" }))}
                            className="flex-1 min-h-11 inline-flex items-center justify-center gap-1.5 text-xs text-primary hover:bg-primary/10 active:bg-primary/15"
                          >
                            <MessageSquareQuote className="h-3.5 w-3.5" />
                            {r.answer ? t("recap.editAnswer") : t("recap.recordAnswer")}
                          </HtmlButton>
                        )}
                        <HtmlButton
                          disabled={pending}
                          onClick={() => r.id !== undefined && setDeleteId(r.id)}
                          className="flex-1 min-h-11 inline-flex items-center justify-center gap-1.5 text-xs text-muted-foreground hover:text-destructive hover:bg-destructive/10"
                        >
                          <X className="h-3.5 w-3.5" />
                          {t("common.delete")}
                        </HtmlButton>
                      </Div>
                    </AccordionContent>
                  </AccordionItem>
                );
              })}
            </Accordion>
          )}
      <ConfirmDialog open={deleteId !== null} onOpenChange={(open) => { if (!open) setDeleteId(null); }} title={t("help.deleteQuestion")} description={t("help.deleteQuestionDesc")} onConfirm={() => helpRequestsService.remove(deleteId!)} />
    </Div>
  );
}

export function ItemHelpSheet({ open, onOpenChange, itemId, itemTitle, segmentId }: Props) {
  const { t } = useI18n();
  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent
        side="bottom"
        className="h-[85vh] max-h-[85vh] rounded-t-lg bg-background p-0 flex flex-col"
      >
        <SheetHeader className="px-6 pt-6 text-left">
          <SheetTitle className="font-serif text-2xl">{t("recap.title")}</SheetTitle>
          <SheetDescription>{itemTitle}</SheetDescription>
        </SheetHeader>

        <Div className="flex-1 overflow-y-auto px-4 pb-[calc(env(safe-area-inset-bottom)+1rem)] mt-4">
          {open && <ItemQuestions itemId={itemId} segmentId={segmentId} />}
        </Div>
      </SheetContent>
    </Sheet>
  );
}
