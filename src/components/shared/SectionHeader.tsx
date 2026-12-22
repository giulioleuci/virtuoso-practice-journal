import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
import { Div, H2 } from "@/ui/html";

interface Props {
  title: string;
  action?: ReactNode;
  className?: string;
}

export function SectionHeader({ title, action, className }: Props) {
  return (
    <Div className={cn("mb-3 flex flex-wrap items-center justify-between gap-x-4 gap-y-2", className)}>
      <H2 className="min-w-0 wrap-break-word font-serif text-2xl">{title}</H2>
      {action && <Div className="flex max-w-full flex-wrap items-center gap-1">{action}</Div>}
    </Div>
  );
}
