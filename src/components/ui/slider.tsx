import { useRef } from "react";
import { StyleSheet, View, type AccessibilityActionEvent, type GestureResponderEvent, type StyleProp, type ViewStyle } from "react-native";
import { colors } from "@/ui/theme";

export interface SliderProps { value: number[]; min?: number; max?: number; step?: number; disabled?: boolean; onValueChange?: (value: number[]) => void; style?: StyleProp<ViewStyle>; "aria-label"?: string; "aria-valuetext"?: string }

/** A track that answers to taps, drags and the screen reader's "adjust" gestures. */
export function Slider({ value: [value], min = 0, max = 100, step = 1, disabled, onValueChange, style, ...props }: SliderProps) {
  const width = useRef(1);
  const set = (next: number) => {
    const snapped = Math.min(max, Math.max(min, min + Math.round((next - min) / step) * step));
    if (snapped !== value) onValueChange?.([snapped]);
  };
  const follow = (event: GestureResponderEvent) => set(min + (event.nativeEvent.locationX - THUMB / 2) / Math.max(1, width.current - THUMB) * (max - min));
  const share = max > min ? Math.min(1, Math.max(0, (value - min) / (max - min))) : 0;
  return (
    <View role="slider" accessible aria-label={props["aria-label"]} aria-disabled={disabled} aria-valuemin={min} aria-valuemax={max} aria-valuenow={value} aria-valuetext={props["aria-valuetext"]}
      accessibilityActions={[{ name: "increment" }, { name: "decrement" }]}
      onAccessibilityAction={(event: AccessibilityActionEvent) => set(value + (event.nativeEvent.actionName === "increment" ? 1 : -1) * Math.max(step, (max - min) / 100))}
      onLayout={(event) => { width.current = event.nativeEvent.layout.width; }}
      onStartShouldSetResponder={() => !disabled} onMoveShouldSetResponder={() => !disabled} onResponderGrant={follow} onResponderMove={follow}
      style={[styles.root, disabled && styles.disabled, style]}>
      <View pointerEvents="none" style={styles.track}><View style={[styles.range, { width: `${share * 100}%` }]} /></View>
      <View pointerEvents="none" style={styles.rail}><View style={[styles.thumb, { left: `${share * 100}%` }]} /></View>
    </View>
  );
}

const THUMB = 20;

const styles = StyleSheet.create({
  // As tall as the track for the layout around it, but with room for a finger.
  root: { width: "100%", height: 32, marginVertical: -12, justifyContent: "center" },
  disabled: { opacity: 0.5 },
  track: { height: 8, borderRadius: 4, overflow: "hidden", backgroundColor: colors.secondary },
  range: { height: "100%", backgroundColor: colors.primary },
  rail: { position: "absolute", top: 6, bottom: 6, left: 0, right: THUMB },
  thumb: { width: THUMB, height: THUMB, borderRadius: THUMB / 2, borderWidth: 2, borderColor: colors.primary, backgroundColor: colors.background },
});
