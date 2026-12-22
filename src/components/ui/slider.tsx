import { View } from "react-native";
import RNSlider from "@react-native-community/slider";

import { cn } from "@/lib/utils";
import { color } from "@/ui/theme";

export interface SliderProps {
  value: number[];
  min?: number;
  max?: number;
  step?: number;
  disabled?: boolean;
  onValueChange?: (value: number[]) => void;
  className?: string;
  "aria-label"?: string;
  "aria-valuetext"?: string;
}

export function Slider({ value, min = 0, max = 100, step = 1, disabled, onValueChange, className, ...props }: SliderProps) {
  return (
    <View className={cn("w-full", className)}>
    <RNSlider style={{ width: "100%", height: 44 }} value={value[0]} minimumValue={min} maximumValue={max} step={step} disabled={disabled}
      onValueChange={(next) => onValueChange?.([next])}
      minimumTrackTintColor={color("primary")} maximumTrackTintColor={color("secondary")} thumbTintColor={color("primary")}
      accessibilityLabel={props["aria-label"]} aria-valuetext={props["aria-valuetext"]} />
    </View>
  );
}
