import { AlertCircle, CheckCircle2, Info } from "@/ui/icons";
import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
import { Div, Ul, Li } from "@/ui/html";

const TONES = {
  info: { icon: Info, cls: "border-border bg-card text-foreground", role: "status" },
  success: { icon: CheckCircle2, cls: "border-primary/30 bg-primary/5 text-foreground", role: "status" },
  error: { icon: AlertCircle, cls: "border-destructive/30 bg-destructive/5 text-destructive", role: "alert" },
} as const;

/** Inline message for a state the user should read: info, success or a recoverable error. */
export function StateNotice({ tone = "info", children, action, className }: { tone?: keyof typeof TONES; children: ReactNode; action?: ReactNode; className?: string }) {
  const { icon: Icon, cls, role } = TONES[tone];
  return (
    <Div role={role} className={cn("flex items-start gap-3 rounded-paper border px-4 py-3 text-sm", cls, className)}>
      <Icon className="mt-0.5 h-4 w-4 shrink-0" aria-hidden />
      <Div className="min-w-0 flex-1 wrap-break-word">{children}</Div>
      {action}
    </Div>
  );
}

/** Validation summary under a form: one line per problem, announced politely. */
export function FormErrors({ errors, className, id }: { errors: string[]; className?: string; id?: string }) {
  if (!errors.length) return null;
  return (
    <Ul id={id} tabIndex={-1} role="status" className={cn("space-y-0.5 text-xs text-destructive focus-visible:outline-none", className)}>
      {errors.map((e) => <Li key={e}>• {e}</Li>)}
    </Ul>
  );
}
