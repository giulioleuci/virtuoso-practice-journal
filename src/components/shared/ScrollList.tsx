import { useRef, useState, type ReactNode } from "react";
import { ChevronDown, ChevronUp } from "@/ui/icons";
import { type StyleProp, type ViewStyle, ScrollView, StyleSheet, View } from "react-native";
import { Slot } from "@/ui/elements";
import { colors } from "@/ui/theme";

/** Keep the scroll cues outside the viewport so they never cover an option. */
export function ScrollList({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  const size = useRef({ top: 0, view: 0, content: 0 });
  const [edges, setEdges] = useState({ above: false, below: false });
  const measure = (next: Partial<typeof size.current>) => {
    const { top, view, content } = Object.assign(size.current, next);
    const above = top > 1, below = top + view < content - 1;
    setEdges((old) => old.above === above && old.below === below ? old : { above, below });
  };
  const cued = edges.above || edges.below;
  return <View>
    <View aria-hidden data-scroll-cue="above" style={[cued ? styles.cue : styles.hidden, !edges.above && styles.off]}><ChevronUp size={16} color={colors.primary} /></View>
    <ScrollView nestedScrollEnabled keyboardShouldPersistTaps="handled" scrollEventThrottle={32}
      onScroll={(e) => measure({ top: e.nativeEvent.contentOffset.y })}
      onLayout={(e) => measure({ view: e.nativeEvent.layout.height })}
      onContentSizeChange={(_, content) => measure({ content })} style={[styles.list, style]}>
      <View><Slot>{children}</Slot></View>
    </ScrollView>
    <View aria-hidden data-scroll-cue="below" style={[cued ? styles.cue : styles.hidden, !edges.below && styles.off]}><ChevronDown size={16} color={colors.primary} /></View>
  </View>;
}

const styles = StyleSheet.create({
  cue: { height: 20, alignItems: "center", justifyContent: "center", flexDirection: "row" },
  hidden: { display: "none" },
  off: { opacity: 0 },
  list: { flexGrow: 0, maxHeight: 256 },
});
