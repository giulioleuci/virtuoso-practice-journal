import { Pressable } from "react-native";

import { cn } from "@/lib/utils";
import { labelledBy, useLabelPress } from "@/ui/focus";
import { Check, Minus } from "@/ui/icons";

export interface CheckboxProps {
  checked?: boolean | "indeterminate";
  onCheckedChange?: (checked: boolean) => void;
  disabled?: boolean;
  className?: string;
  id?: string;
  "aria-label"?: string;
}

export function Checkbox({ checked, onCheckedChange, disabled, className, id, ...props }: CheckboxProps) {
  const press = () => { if (!disabled) onCheckedChange?.(checked !== true); };
  useLabelPress(id, press);
  return (
    <Pressable role="checkbox" aria-checked={checked === "indeterminate" ? "mixed" : !!checked} disabled={disabled} nativeID={id} hitSlop={16} aria-labelledby={labelledBy(id, props["aria-label"])} onPress={press}
      className={cn("h-4 w-4 shrink-0 items-center justify-center rounded-sm border-2 border-muted-foreground bg-background", checked && "border-primary bg-primary", disabled && "opacity-50", className)} {...props}>
      {checked === "indeterminate" ? <Minus className="h-3 w-3 text-primary-foreground" /> : checked ? <Check className="h-3 w-3 text-primary-foreground" /> : null}
    </Pressable>
  );
}
