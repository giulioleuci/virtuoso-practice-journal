import type { Subject } from "@/domain/entities/common";
import { subjectColorCss } from "@/lib/subjectColors";
import { cn } from "@/lib/utils";
import { Span } from "@/ui/html";

/** Color tab of a subject: a dot, never a fill. */
export function SubjectDot({ subject, className }: { subject?: Subject; className?: string }) {
  return <Span className={cn("inline-block h-2.5 w-2.5 shrink-0 rounded-full", className)} style={{ backgroundColor: subjectColorCss(subject?.color, subject?.type, subject?.customColor) }} title={subject?.name} role="img" aria-label={subject?.name} />;
}
