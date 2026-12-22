import { useMemo, useState } from "react";
import { useNavigate } from "@/ui/router";
import { MessageCircleQuestion, FileText } from "@/ui/icons";
import { useLibrary, useHelpRequests } from "@/presentation/hooks/useEntities";
import { TeacherRecapSheet } from "@/components/lessons/TeacherRecapSheet";
import { useI18n } from "@/lib/i18n";
import { Div, Button, Span } from "@/ui/html";

interface Props {
  subjectId: number;
}

/** Secondary row of lesson-card actions: open questions for the subject + weekly summary. */
export function LessonExtraActions({ subjectId }: Props) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [recapOpen, setRecapOpen] = useState(false);
  const helpRequests = useHelpRequests();
  const items = useLibrary();

  const openCount = useMemo(() => {
    const bySubject = new Map((items ?? []).map((i) => [i.id, i.subjectId]));
    return (helpRequests ?? []).filter((h) => !h.resolved && h.itemId !== undefined && bySubject.get(h.itemId) === subjectId).length;
  }, [helpRequests, items, subjectId]);

  const link = "inline-flex min-h-11 items-center gap-1.5 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4";

  return (
    <>
      <Div className="flex flex-wrap items-center gap-x-5">
        <Button onClick={() => setRecapOpen(true)} className={link}>
          <MessageCircleQuestion className="h-4 w-4" /> {t("lessons.questionsShort")}
          {openCount > 0 && (
            <Span className="rounded-full bg-primary px-1.5 py-0.5 font-numeric text-xs text-primary-foreground">{openCount}</Span>
          )}
        </Button>
        <Button onClick={() => navigate(`/print/weekly?subject=${subjectId}`)} className={link}>
          <FileText className="h-4 w-4" /> {t("lessons.summaryShort")}
        </Button>
      </Div>
      {recapOpen && <TeacherRecapSheet open onOpenChange={setRecapOpen} subjectId={subjectId} />}
    </>
  );
}
