/** The web's CSS keyframes, on React Native's `Animated`. */
import { useEffect, useState, type ReactNode } from "react";
import { Animated, Easing, type ViewStyle } from "react-native";

type Style = Animated.WithAnimatedValue<ViewStyle>;

/** One tween of 0..1 on mount; remount (a new `key`) to play it again. */
export function Tween({ ms, delay = 0, loop, style, children }: { ms: number; delay?: number; loop?: boolean; style: (progress: Animated.Value) => Style; children?: ReactNode }) {
  const [progress] = useState(() => new Animated.Value(0));
  const [timing] = useState(() => ({ ms, delay, loop }));
  useEffect(() => {
    const run = Animated.timing(progress, { toValue: 1, duration: timing.ms, delay: timing.delay, easing: Easing.linear, useNativeDriver: true });
    const animation = timing.loop ? Animated.loop(run) : run;
    animation.start();
    return () => animation.stop();
  }, [progress, timing]);
  return <Animated.View pointerEvents="none" style={style(progress)}>{children}</Animated.View>;
}

export const fade = (progress: Animated.Value, from: number, to: number) => progress.interpolate({ inputRange: [0, 1], outputRange: [from, to] });
export const turn = (progress: Animated.Value) => [{ rotate: progress.interpolate({ inputRange: [0, 1], outputRange: ["0deg", "360deg"] }) }];
