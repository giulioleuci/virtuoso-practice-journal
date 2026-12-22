import { useEffect, useState } from "react";
import { focusNode } from "@/ui/focus";
import { Check, ChevronRight, MessageCircleQuestion, X } from "@/ui/icons";
import { toast } from "@/ui/toast";
import type { Task } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { helpRequestsService } from "@/lib/services";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { Div, Span, Button as HtmlButton, Form } from "@/ui/html";

const START_MS = 5000;
const BUMP_MS = 3000;
const TICK_MS = 100;

/** Shown after a one-tap completion. The task is only marked done: results are logged on the log page, never invented here. */
export function CompletionBar({ task, focusUndo = false, onClose, onUndo, onLog }: { task: Task; focusUndo?: boolean; onClose: () => void; onUndo: () => void; onLog: () => void }) {
  const { t } = useI18n();
  const [question, setQuestion] = useState("");
  const [asking, setAsking] = useState(false);
  const [left, setLeft] = useState(START_MS);
  const [peak, setPeak] = useState(START_MS);
  if (left > peak) setPeak(left);
  const paused = asking;

  useEffect(() => {
    if (paused) return;
    const id = setInterval(() => setLeft((l) => l - TICK_MS), TICK_MS);
    return () => clearInterval(id);
  }, [paused]);
  useEffect(() => {
    if (left <= 0) onClose();
  }, [left, onClose]);

  const ask = async () => {
    const text = question.trim();
    if (!text || task.itemId === undefined) return;
    await helpRequestsService.add(task.itemId, text);
    setQuestion("");
    setAsking(false);
    setLeft((l) => l + BUMP_MS);
    toast.success(t("rate.asked"));
  };

  return (
    // The countdown pauses while a question is being written.
    <FloatingActions role="region" aria-label={t("rate.region")} className="flex-col items-stretch justify-normal gap-1 overflow-hidden p-3 pt-3.5 min-[700px]:max-w-[560px]">
      <Div aria-hidden className="absolute inset-x-0 top-0 h-0.5 bg-secondary">
        <Div className="h-full bg-success" style={{ width: `${(Math.max(0, left) / peak) * 100}%` }} />
      </Div>
      <Div className="flex min-w-0 items-center gap-2">
        <Check aria-hidden className="h-4 w-4 shrink-0 text-success" />
        <Span role="status" className="min-w-0 flex-1 line-clamp-2 wrap-break-word text-sm font-semibold leading-snug text-success">{t("rate.completed", { title: task.title })}</Span>
        <Button size="sm" variant="outline" className="shrink-0 max-sm:min-h-11" ref={focusUndo ? focusNode : undefined} onClick={onUndo}>{t("common.undo")}</Button>
        <Button size="icon" variant="ghost" className="h-11 w-11 shrink-0" aria-label={t("common.close")} onClick={onClose}><X /></Button>
      </Div>
      <Div className="flex min-w-0 items-center justify-between gap-2">
        <HtmlButton type="button" onClick={onLog} className="inline-flex min-h-11 min-w-0 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
          <Span className="truncate">{t("rate.logResults")}</Span> <ChevronRight className="h-4 w-4 shrink-0" />
        </HtmlButton>
        {task.itemId !== undefined && (
          <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0" aria-label={t("rate.question")} aria-expanded={asking} onClick={() => setAsking((a) => !a)}><MessageCircleQuestion /></Button>
        )}
      </Div>
      {asking && (
        <Form className="flex min-w-0 gap-2" onSubmit={(e) => { e.preventDefault(); void ask(); }}>
          <Input autoFocus className="min-w-0 flex-1" value={question} onChange={(e) => setQuestion(e.target.value)} maxLength={1000} aria-label={t("rate.question")} placeholder={t("rate.question")} />
          <Button type="submit" size="sm" variant="outline" className="h-11 shrink-0" disabled={!question.trim()}>{t("rate.ask")}</Button>
        </Form>
      )}
    </FloatingActions>
  );
}
