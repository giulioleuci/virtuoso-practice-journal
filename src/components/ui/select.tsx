import { Children, createContext, isValidElement, useContext, useRef, useState, type ReactElement, type ReactNode , type ComponentRef } from "react";
import { View } from "react-native";

import { cn } from "@/lib/utils";
import { Check, ChevronDown } from "@/ui/icons";
import { LabelCtx } from "@/ui/context";
import { Anchored } from "@/components/ui/popover";
import { Button as HtmlButton, Div, Span, type HtmlProps } from "@/ui/html";

interface SelectState { value?: string; open: boolean; disabled?: boolean; setOpen: (open: boolean) => void; pick: (value: string) => void; label: ReactNode; anchor: { current: ComponentRef<typeof View> | null } }
const SelectCtx = createContext<SelectState>({ open: false, setOpen: () => undefined, pick: () => undefined, label: null, anchor: { current: null } });

/** The label of the item holding `value`, read from the element tree: items are unmounted while closed. */
function labelOf(children: ReactNode, value: string | undefined): ReactNode {
  for (const child of Children.toArray(children)) {
    if (!isValidElement<{ value?: string; children?: ReactNode }>(child)) continue;
    if (child.type === SelectItem) { if (child.props.value === value) return child.props.children; continue; }
    const found = labelOf(child.props.children, value);
    if (found !== null) return found;
  }
  return null;
}

export function Select({ value, defaultValue, onValueChange, disabled, children }: { value?: string; defaultValue?: string; onValueChange?: (value: string) => void; disabled?: boolean; children: ReactNode }) {
  const [own, setOwn] = useState(defaultValue);
  const [open, setOpen] = useState(false);
  const anchor = useRef<ComponentRef<typeof View> | null>(null);
  const current = value ?? own;
  const pick = (next: string) => { setOwn(next); setOpen(false); if (next !== current) onValueChange?.(next); };
  return <SelectCtx.Provider value={{ value: current, open, setOpen, disabled, pick, label: labelOf(children, current), anchor }}>{children}</SelectCtx.Provider>;
}

export function SelectValue({ placeholder, children }: { placeholder?: ReactNode; children?: ReactNode }) {
  const { label } = useContext(SelectCtx);
  return <Span className={cn("shrink line-clamp-1", label === null && "text-muted-foreground")}>{children ?? label ?? placeholder}</Span>;
}

export function SelectTrigger({ className, children, "aria-label": name, ...props }: HtmlProps) {
  const { open, setOpen, disabled, anchor } = useContext(SelectCtx);
  const labelled = useContext(LabelCtx);
  return (
    <View ref={anchor} collapsable={false} className={cn(/(?:^| )w-/.test(className ?? "") ? "" : "w-full")}>
      <HtmlButton type="button" role="combobox" aria-expanded={open} aria-label={name ?? labelled} disabled={disabled} onClick={() => setOpen(true)}
        className={cn("flex h-11 w-full flex-row items-center justify-between gap-2 rounded-t-[8px] rounded-b-none border-b-2 border-input bg-muted px-3 py-2 text-[0.8125rem]", open && "border-primary", className)} {...props}>
        {children}
        <ChevronDown className="h-4 w-4 opacity-50" />
      </HtmlButton>
    </View>
  );
}

export function SelectContent({ className, children }: HtmlProps) {
  const { open, setOpen, anchor } = useContext(SelectCtx);
  if (!open) return null;
  return (
    <Anchored anchor={anchor} onClose={() => setOpen(false)} role="listbox" align="start" className={cn("max-h-80 w-auto min-w-48 p-1", className)}>
      {children}
    </Anchored>
  );
}

export function SelectItem({ value, className, children, disabled, ...props }: HtmlProps & { value: string }) {
  const select = useContext(SelectCtx);
  const on = select.value === value;
  return (
    <HtmlButton type="button" role="option" aria-selected={on} disabled={disabled} onClick={() => select.pick(value)}
      className={cn("relative flex min-h-11 w-full flex-row items-center justify-start rounded-sm py-1.5 pl-8 pr-2 text-left text-sm", on && "bg-accent", className)} {...props}>
      <Div className="absolute left-2 flex h-3.5 w-3.5 items-center justify-center">{on ? <Check className="h-4 w-4" /> : null}</Div>
      {children}
    </HtmlButton>
  );
}

export function Option(_: { value: string | number; children?: ReactNode }) {
  return null;
}

/** A plain `<select>` with `<option>` children, keeping the web's `onChange` event. */
export function NativeSelect({ value, onChange, disabled, className, children, "aria-label": name }: { value?: string | number; onChange?: (event: { target: { value: string } }) => void; disabled?: boolean; className?: string; children?: ReactNode; "aria-label"?: string }) {
  const options = Children.toArray(children).filter(isValidElement) as ReactElement<{ value: string | number; children?: ReactNode }>[];
  return (
    <Select value={String(value ?? "")} disabled={disabled} onValueChange={(next) => onChange?.({ target: { value: next } })}>
      <SelectTrigger aria-label={name} className={className}><SelectValue /></SelectTrigger>
      <SelectContent>
        {options.map((option) => <SelectItem key={option.props.value} value={String(option.props.value)}>{option.props.children}</SelectItem>)}
      </SelectContent>
    </Select>
  );
}
