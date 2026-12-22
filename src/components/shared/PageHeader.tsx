import type { ReactNode } from "react";
import { Header, Div, H1 } from "@/ui/html";

/** Shared page title and actions. */
export function PageHeader({ title, actions }: { title: string; actions?: ReactNode }) {
  return (
    <Header className="mb-4 flex min-[700px]:mb-6 flex-wrap items-start justify-between gap-x-4 gap-y-3">
      <Div className="min-w-38 flex-1">
        <H1 className="text-balance wrap-break-word font-serif text-[2.25rem] font-semibold leading-[1.15] tracking-tight max-[699px]:text-[1.75rem]">{title}</H1>
      </Div>
      {actions && <Div className="mt-1.5 flex max-w-full flex-wrap items-center gap-2">{actions}</Div>}
    </Header>
  );
}
