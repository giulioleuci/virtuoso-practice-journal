import { useContext } from "react";
import { Pressable, StyleSheet, type StyleProp, type ViewStyle } from "react-native";
import { LabelCtx } from "@/ui/context";
import { labelledBy, useLabelPress } from "@/ui/focus";
import { Check, Minus } from "@/ui/icons";
import { colors, radius } from "@/ui/theme";

export interface CheckboxProps { checked?: boolean | "indeterminate"; onCheckedChange?: (checked: boolean) => void; disabled?: boolean; style?: StyleProp<ViewStyle>; id?: string; "aria-label"?: string }

export function Checkbox({ checked, onCheckedChange, disabled, style, id, "aria-label": label }: CheckboxProps) {
  const named = useContext(LabelCtx);
  const press = () => { if (!disabled) onCheckedChange?.(checked !== true); };
  useLabelPress(id, press);
  const Mark = checked === "indeterminate" ? Minus : Check;
  return (
    <Pressable role="checkbox" aria-checked={checked === "indeterminate" ? "mixed" : !!checked} aria-label={label ?? named} aria-labelledby={labelledBy(id, label ?? named)} disabled={disabled} nativeID={id} hitSlop={16} onPress={press}
      style={[styles.box, checked && styles.on, disabled && styles.disabled, style]}>
      {!!checked && <Mark size={14} color={colors.primaryForeground} />}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  box: { width: 18, height: 18, flexShrink: 0, alignItems: "center", justifyContent: "center", borderRadius: radius.sm, borderWidth: 2, borderColor: colors.mutedForeground, backgroundColor: colors.background },
  on: { borderColor: colors.primary, backgroundColor: colors.primary },
  disabled: { opacity: 0.5 },
});
