import { createContext, useContext } from "react";

import { cn } from "@/lib/utils";
import { Check } from "@/ui/icons";
import { Anchored, Popover, PopoverCtx, PopoverTrigger, type AnchoredProps } from "@/components/ui/popover";
import { Button as HtmlButton, Div, type HtmlProps, type PressEvent } from "@/ui/html";

export const DropdownMenu = Popover;
export const DropdownMenuTrigger = PopoverTrigger;

export function DropdownMenuContent({ className, align = "center", ...props }: AnchoredProps) {
  const { open, setOpen, anchor } = useContext(PopoverCtx);
  if (!open) return null;
  return <Anchored anchor={anchor} onClose={() => setOpen(false)} role="menu" align={align} className={cn("w-auto min-w-32 p-1", className)} {...props} />;
}

const item = "relative flex min-h-11 w-full flex-row items-center justify-start rounded-sm px-2 py-1.5 text-left text-sm";

type ItemProps = HtmlProps & { inset?: boolean; asChild?: boolean; onSelect?: (event: PressEvent) => void };

export function DropdownMenuItem({ className, inset, onClick, onSelect, asChild: _asChild, ...props }: ItemProps) {
  const { setOpen } = useContext(PopoverCtx);
  return (
    <HtmlButton type="button" role="menuitem" className={cn(item, inset && "pl-8", className)} {...props}
      onClick={(event) => { onClick?.(event); onSelect?.(event); if (!event.defaultPrevented) setOpen(false); }} />
  );
}

const Mark = ({ on, boxed }: { on: boolean; boxed?: boolean }) => (
  <Div className={cn("absolute left-2 flex h-4 w-4 items-center justify-center", boxed && "rounded-sm border-2 border-muted-foreground")}>
    {on ? <Check className={boxed ? "h-3 w-3" : "h-4 w-4"} /> : null}
  </Div>
);

export function DropdownMenuCheckboxItem({ className, children, checked, onCheckedChange, onSelect, ...props }: ItemProps & { checked?: boolean; onCheckedChange?: (checked: boolean) => void }) {
  const { setOpen } = useContext(PopoverCtx);
  return (
    <HtmlButton type="button" role="menuitemcheckbox" aria-checked={!!checked} className={cn(item, "pl-8", className)} {...props}
      onClick={(event) => { onCheckedChange?.(!checked); onSelect?.(event); if (!event.defaultPrevented) setOpen(false); }}>
      <Mark on={!!checked} boxed />
      {children}
    </HtmlButton>
  );
}

const RadioCtx = createContext<{ value?: string; onValueChange?: (value: string) => void }>({});

export function DropdownMenuRadioGroup({ value, onValueChange, className, children }: HtmlProps & { value?: string; onValueChange?: (value: string) => void }) {
  return <RadioCtx.Provider value={{ value, onValueChange }}><Div role="group" className={className}>{children}</Div></RadioCtx.Provider>;
}

export function DropdownMenuRadioItem({ value, className, children, onSelect, ...props }: ItemProps & { value: string }) {
  const group = useContext(RadioCtx);
  const { setOpen } = useContext(PopoverCtx);
  const on = group.value === value;
  return (
    <HtmlButton type="button" role="menuitemradio" aria-checked={on} className={cn(item, "gap-2 pl-8", on && "font-medium text-primary", className)} {...props}
      onClick={(event) => { group.onValueChange?.(value); onSelect?.(event); if (!event.defaultPrevented) setOpen(false); }}>
      <Mark on={on} />
      {children}
    </HtmlButton>
  );
}

export const DropdownMenuLabel = ({ className, ...props }: HtmlProps) => <Div className={cn("px-2 py-1.5 text-xs text-muted-foreground", className)} {...props} />;
export const DropdownMenuSeparator = ({ className, ...props }: HtmlProps) => <Div className={cn("-mx-1 my-1 h-px bg-muted", className)} {...props} />;
