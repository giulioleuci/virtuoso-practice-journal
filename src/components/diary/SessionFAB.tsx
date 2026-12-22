import { Link } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { useI18n } from "@/lib/i18n";
import { SessionIcon } from "@/lib/icons";
import { cn } from "@/lib/utils";

/** Labeled shortcut to log a free session without covering the task list. */
export function SessionFAB({ className }: { className?: string }) {
  const { t } = useI18n();
  return (
    <Button asChild className={cn("h-auto min-h-12 whitespace-normal", className)}>
      <Link to="/log"><SessionIcon aria-hidden />{t("diary.logSession")}</Link>
    </Button>
  );
}
