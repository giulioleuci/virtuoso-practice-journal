import { Pressable, View } from "react-native";

import { cn } from "@/lib/utils";
import { labelledBy, useLabelPress } from "@/ui/focus";

export interface SwitchProps {
  checked?: boolean;
  onCheckedChange?: (checked: boolean) => void;
  disabled?: boolean;
  className?: string;
  id?: string;
  "aria-label"?: string;
}

export function Switch({ checked, onCheckedChange, disabled, className, id, ...props }: SwitchProps) {
  const press = () => { if (!disabled) onCheckedChange?.(!checked); };
  useLabelPress(id, press);
  return (
    <Pressable role="switch" aria-checked={!!checked} disabled={disabled} nativeID={id} aria-labelledby={labelledBy(id, props["aria-label"])} onPress={press}
      className={cn("h-11 w-11 shrink-0 justify-center px-0.5", disabled && "opacity-50", className)} {...props}>
      <View className={cn("absolute left-0 right-0 h-6 rounded-full", checked ? "bg-primary" : "bg-input")} />
      <View className={cn("h-5 w-5 rounded-full bg-background shadow-raised", checked && "translate-x-5")} />
    </Pressable>
  );
}
