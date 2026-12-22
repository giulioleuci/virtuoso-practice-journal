import { createContext, useContext, useState, type ReactNode } from "react";

import { cn } from "@/lib/utils";
import { ChevronDown, ChevronUp } from "@/ui/icons";
import { Button as HtmlButton, Div, type HtmlProps } from "@/ui/html";

const AccordionCtx = createContext<{ open: string[]; toggle: (value: string) => void }>({ open: [], toggle: () => undefined });
const ItemCtx = createContext("");

export function Accordion({ type, collapsible: _collapsible, defaultValue, className, children }: { type: "single" | "multiple"; collapsible?: boolean; defaultValue?: string | string[]; className?: string; children: ReactNode }) {
  const [open, setOpen] = useState<string[]>(() => defaultValue === undefined ? [] : [defaultValue].flat());
  const toggle = (value: string) => setOpen((now) => now.includes(value) ? now.filter((v) => v !== value) : type === "single" ? [value] : [...now, value]);
  return <AccordionCtx.Provider value={{ open, toggle }}><Div className={className}>{children}</Div></AccordionCtx.Provider>;
}

export function AccordionItem({ value, className, ...props }: HtmlProps & { value: string }) {
  return <ItemCtx.Provider value={value}><Div className={cn("border-b border-border", className)} {...props} /></ItemCtx.Provider>;
}

export function AccordionTrigger({ className, children, ...props }: HtmlProps) {
  const { open, toggle } = useContext(AccordionCtx);
  const value = useContext(ItemCtx);
  const on = open.includes(value);
  const Chevron = on ? ChevronUp : ChevronDown;
  return (
    <HtmlButton type="button" aria-expanded={on} onClick={() => toggle(value)}
      className={cn("flex min-w-0 flex-row items-center justify-between py-4 text-left font-medium", className)} {...props}>
      {children}
      <Chevron className="h-4 w-4 shrink-0" />
    </HtmlButton>
  );
}

export function AccordionContent({ className, children }: HtmlProps) {
  const { open } = useContext(AccordionCtx);
  const value = useContext(ItemCtx);
  if (!open.includes(value)) return null;
  return <Div className={cn("pb-4 pt-0 text-sm", className)}>{children}</Div>;
}
