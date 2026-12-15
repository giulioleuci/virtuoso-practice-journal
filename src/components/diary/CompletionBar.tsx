import { useEffect, useRef, useState } from "react";
import { Check, ChevronRight, MessageCircleQuestion, X } from "lucide-react";
import { toast } from "sonner";
import type { Task } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { helpRequestsService } from "@/lib/services";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { FloatingActions } from "@/components/shared/FloatingActions";

const START_MS = 5000;
const BUMP_MS = 3000;
const TICK_MS = 100;

/** Shown after a one-tap completion. The task is only marked done: results are logged on the log page, never invented here. */
export function CompletionBar({ task, focusUndo = false, onClose, onUndo, onLog }: { task: Task; focusUndo?: boolean; onClose: () => void; onUndo: () => void; onLog: () => void }) {
  const { t } = useI18n();
  const [question, setQuestion] = useState("");
  const [asking, setAsking] = useState(false);
  const [hover, setHover] = useState(false);
  const [left, setLeft] = useState(START_MS);
  const peak = useRef(START_MS);
  const paused = hover || asking;

  useEffect(() => {
    if (paused) return;
    const id = setInterval(() => setLeft((l) => l - TICK_MS), TICK_MS);
    return () => clearInterval(id);
  }, [paused]);
  useEffect(() => {
    peak.current = Math.max(peak.current, left);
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
    // The countdown pauses while the bar is pointed at or a question is being written.
    <FloatingActions role="region" aria-label={t("rate.region")} className="flex-col items-stretch justify-normal gap-1 overflow-hidden p-3 pt-3.5 motion-safe:animate-fade-in min-[700px]:max-w-[560px]"
      onPointerEnter={() => setHover(true)} onPointerLeave={() => setHover(false)}>
      <div aria-hidden className="absolute inset-x-0 top-0 h-0.5 bg-secondary">
        <div className="h-full origin-left bg-success" style={{ transform: `scaleX(${Math.max(0, left) / peak.current})` }} />
      </div>
      <div className="flex min-w-0 items-center gap-2">
        <Check aria-hidden className="h-4 w-4 shrink-0 text-success" />
        <span role="status" className="min-w-0 flex-1 line-clamp-2 break-words text-sm font-semibold leading-snug text-success">{t("rate.completed", { title: task.title })}</span>
        <Button size="sm" variant="outline" className="shrink-0 max-sm:min-h-11" autoFocus={focusUndo} onClick={onUndo}>{t("common.undo")}</Button>
        <Button size="icon" variant="ghost" className="h-11 w-11 shrink-0" aria-label={t("common.close")} onClick={onClose}><X /></Button>
      </div>
      <div className="flex min-w-0 items-center justify-between gap-2">
        <button type="button" onClick={onLog} className="inline-flex min-h-11 min-w-0 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
          <span className="truncate">{t("rate.logResults")}</span> <ChevronRight className="h-4 w-4 shrink-0" />
        </button>
        {task.itemId !== undefined && (
          <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0" aria-label={t("rate.question")} aria-expanded={asking} onClick={() => setAsking((a) => !a)}><MessageCircleQuestion /></Button>
        )}
      </div>
      {asking && (
        <form className="flex min-w-0 gap-2" onSubmit={(e) => { e.preventDefault(); void ask(); }}>
          <Input autoFocus className="min-w-0 flex-1" value={question} onChange={(e) => setQuestion(e.target.value)} maxLength={1000} aria-label={t("rate.question")} placeholder={t("rate.question")} />
          <Button type="submit" size="sm" variant="outline" className="h-11 shrink-0" disabled={!question.trim()}>{t("rate.ask")}</Button>
        </form>
      )}
    </FloatingActions>
  );
}
