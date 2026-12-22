import { useContext } from "react";
import { Pressable, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { LabelCtx } from "@/ui/context";
import { labelledBy, useLabelPress } from "@/ui/focus";
import { colors, shadows } from "@/ui/theme";

export interface SwitchProps { checked?: boolean; onCheckedChange?: (checked: boolean) => void; disabled?: boolean; style?: StyleProp<ViewStyle>; id?: string; "aria-label"?: string }

/** React Native's own switch is drawn by the platform and takes neither this size nor a label's press. */
export function Switch({ checked, onCheckedChange, disabled, style, id, "aria-label": label }: SwitchProps) {
  const named = useContext(LabelCtx);
  const press = () => { if (!disabled) onCheckedChange?.(!checked); };
  useLabelPress(id, press);
  return (
    <Pressable role="switch" aria-checked={!!checked} aria-label={label ?? named} aria-labelledby={labelledBy(id, label ?? named)} disabled={disabled} nativeID={id} onPress={press} style={[styles.switch, disabled && styles.disabled, style]}>
      <View style={[styles.track, checked && styles.trackOn]} />
      <View style={[styles.thumb, checked && styles.thumbOn]} />
    </Pressable>
  );
}

const styles = StyleSheet.create({
  switch: { width: 44, height: 44, flexShrink: 0, justifyContent: "center", paddingHorizontal: 2 },
  track: { position: "absolute", left: 0, right: 0, height: 24, borderRadius: 12, backgroundColor: colors.input },
  trackOn: { backgroundColor: colors.primary },
  thumb: { width: 20, height: 20, borderRadius: 10, backgroundColor: colors.background, boxShadow: shadows.raised },
  thumbOn: { transform: [{ translateX: 20 }] },
  disabled: { opacity: 0.5 },
});
