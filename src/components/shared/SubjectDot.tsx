import { type StyleProp, type ViewStyle, StyleSheet, View } from "react-native";
import type { Subject } from "@/domain/entities/common";
import { subjectColorCss } from "@/lib/subjectColors";
import { radius } from "@/ui/theme";

/** Color tab of a subject: a dot, never a fill. */
export function SubjectDot({ subject, style }: { subject?: Subject; style?: StyleProp<ViewStyle> }) {
  return <View style={[styles.box, style, { backgroundColor: subjectColorCss(subject?.color, subject?.type, subject?.customColor) }]} role="img" aria-label={subject?.name} />;
}

const styles = StyleSheet.create({
  box: { height: 10, width: 10, borderRadius: radius.full },
});
