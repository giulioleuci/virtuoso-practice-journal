import { StyleSheet } from "react-native";
import { Press, type PressProps } from "@/ui/elements";
import { Link, type To } from "@/ui/router";
import { colors, radius } from "@/ui/theme";

export interface ButtonProps extends PressProps {
  variant?: "default" | "destructive" | "outline" | "secondary" | "ghost" | "link";
  size?: "default" | "sm" | "lg" | "icon";
  /** Opens another screen: announced as a link. */
  to?: To;
  replace?: boolean;
  state?: unknown;
}

export function Button({ variant = "default", size = "default", to, replace, state, style, textStyle, ...props }: ButtonProps) {
  const look = {
    ...props,
    style: [styles.button, styles[size], boxes[variant], style],
    textStyle: [styles.text, size === "sm" && styles.textSm, texts[variant], textStyle],
  };
  return to === undefined ? <Press {...look} /> : <Link to={to} replace={replace} state={state} {...look} />;
}

const styles = StyleSheet.create({
  button: { minHeight: 48, flexDirection: "row", alignItems: "center", justifyContent: "center", gap: 8, borderRadius: radius.full },
  default: { paddingHorizontal: 16 },
  sm: { paddingHorizontal: 12 },
  lg: { paddingHorizontal: 32 },
  icon: { minWidth: 48 },
  text: { fontSize: 13, lineHeight: 19.5, fontWeight: "500", textAlign: "center", flexShrink: 1 },
  textSm: { fontSize: 12, lineHeight: 16 },
});
const boxes = StyleSheet.create({
  default: { backgroundColor: colors.primary },
  destructive: { backgroundColor: colors.destructive },
  outline: { borderWidth: 1, borderColor: colors.border, backgroundColor: colors.card },
  secondary: { backgroundColor: colors.secondary },
  ghost: {},
  link: {},
});
const texts = StyleSheet.create({
  default: { color: colors.primaryForeground },
  destructive: { color: colors.primaryForeground },
  outline: { color: colors.foreground },
  secondary: { color: colors.foreground },
  ghost: { color: colors.mutedForeground },
  link: { color: colors.primary },
});
