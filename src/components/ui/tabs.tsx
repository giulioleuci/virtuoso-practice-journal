import { createContext, useContext, useState, type ReactNode } from "react";

import { stateful } from "@/ui/cls";
import { cn } from "@/lib/utils";
import { Button as HtmlButton, Div, type HtmlProps } from "@/ui/html";

// Underline tabs: on phones the columns share the width and labels wrap between words; a left-aligned row from 700px.
export const underlineTabList = "mb-5 flex h-auto flex-row justify-start gap-x-2 rounded-none bg-transparent p-0 border-b border-border min-[700px]:gap-x-6";
export const underlineTab = "flex min-h-11 flex-row flex-wrap items-center justify-center gap-x-1.5 rounded-none border-b-2 border-transparent bg-transparent px-0 pb-1.5 text-center text-[0.6875rem] font-medium min-[360px]:text-xs leading-tight text-muted-foreground min-[700px]:text-sm max-[699px]:grow data-[state=active]:border-primary data-[state=active]:text-primary aria-selected:border-primary aria-selected:text-primary aria-[current=page]:border-primary aria-[current=page]:text-primary";

const TabsCtx = createContext<{ value?: string; select: (value: string) => void }>({ select: () => undefined });

export function Tabs({ value, defaultValue, onValueChange, className, children }: HtmlProps & { value?: string; defaultValue?: string; onValueChange?: (value: string) => void; children: ReactNode }) {
  const [own, setOwn] = useState(defaultValue);
  const current = value ?? own;
  const select = (next: string) => { setOwn(next); onValueChange?.(next); };
  return <TabsCtx.Provider value={{ value: current, select }}><Div className={className}>{children}</Div></TabsCtx.Provider>;
}

export const TabsList = ({ className, ...props }: HtmlProps) => (
  <Div role="tablist" className={cn("flex h-10 flex-row items-center justify-center rounded-md bg-muted p-1 text-muted-foreground", className)} {...props} />
);

export function TabsTrigger({ value, className, onClick, ...props }: HtmlProps & { value: string }) {
  const tabs = useContext(TabsCtx);
  const on = tabs.value === value;
  // Active classes come after the resting ones in `className`, so they win once unwrapped.
  const classes = cn("flex flex-row items-center justify-center rounded-sm px-3 py-1.5 text-center text-sm font-medium leading-tight", stateful(className, on));
  return (
    <HtmlButton type="button" role="tab" aria-selected={on} className={cn(classes, on && !className?.includes("data-[state=active]") && "bg-background text-foreground shadow-soft")}
      onClick={(event) => { onClick?.(event); tabs.select(value); }} {...props} />
  );
}

export function TabsContent({ value, className, children, ...props }: HtmlProps & { value: string }) {
  const tabs = useContext(TabsCtx);
  if (tabs.value !== value) return null;
  return <Div role="tabpanel" className={cn("mt-2", className)} {...props}>{children}</Div>;
}
