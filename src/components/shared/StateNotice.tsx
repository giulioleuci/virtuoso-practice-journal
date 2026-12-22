import { AlertCircle, CheckCircle2, Info } from "@/ui/icons";
import type { ComponentRef, ReactNode } from "react";
import { type StyleProp, type ViewStyle, StyleSheet, View } from "react-native";
import { Slot, Text } from "@/ui/elements";
import { useIdRef } from "@/ui/focus";
import { colors, radius, sizes, alpha } from "@/ui/theme";

const TONES = {
  info: { icon: Info, color: colors.foreground, role: "status" },
  success: { icon: CheckCircle2, color: colors.foreground, role: "status" },
  error: { icon: AlertCircle, color: colors.destructive, role: "alert" },
} as const;

/** Inline message for a state the user should read: info, success or a recoverable error. */
export function StateNotice({ tone = "info", children, action, style }: { tone?: keyof typeof TONES; children: ReactNode; action?: ReactNode; style?: StyleProp<ViewStyle> }) {
  const { icon: Icon, color, role } = TONES[tone];
  return (
    <View role={role} style={[styles.notice, styles[tone], style]}>
      <Icon style={styles.icon} size={16} color={color} />
      <View style={styles.grow}><Slot style={[styles.small, { color }]}>{children}</Slot></View>
      {action}
    </View>
  );
}

/** Validation summary under a form: one line per problem, announced politely. */
export function FormErrors({ errors, style, id }: { errors: string[]; style?: StyleProp<ViewStyle>; id?: string }) {
  const ref = useIdRef<ComponentRef<typeof View>>(id, undefined);
  if (!errors.length) return null;
  return (
    <View ref={ref} role="status" style={[styles.stack, style]}>
      {errors.map((e) => <Text key={e} style={styles.xsDestructive} role="listitem">• {e}</Text>)}
    </View>
  );
}

const styles = StyleSheet.create({
  notice: { alignItems: "flex-start", borderRadius: radius.md, borderWidth: 1, paddingHorizontal: 16, paddingVertical: 12, flexDirection: "row", gap: 12 },
  info: { borderColor: colors.border, backgroundColor: colors.card },
  success: { borderColor: alpha(colors.primary, 0.3), backgroundColor: alpha(colors.primary, 0.05) },
  error: { borderColor: alpha(colors.destructive, 0.3), backgroundColor: alpha(colors.destructive, 0.05) },
  icon: { marginTop: 2 },
  grow: { flex: 1 },
  small: { ...sizes.sm },
  stack: { gap: 2 },
  xsDestructive: { color: colors.destructive, ...sizes.xs },
});
