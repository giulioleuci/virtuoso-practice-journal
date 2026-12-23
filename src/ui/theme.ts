/** Virtuoso's "Practice Taccuino" tokens (see DESIGN.md), for `StyleSheet`, SVG paint and native props. */
import { Dimensions, StyleSheet, useWindowDimensions } from "react-native";

export const colors = {
  background: "hsl(40, 30%, 96%)", foreground: "hsl(25, 25%, 18%)", card: "hsl(38, 28%, 94%)", popover: "hsl(38, 28%, 97%)",
  primary: "hsl(16, 48%, 36%)", primaryForeground: "hsl(40, 50%, 96%)", secondary: "hsl(36, 20%, 89%)",
  muted: "hsl(38, 18%, 90%)", mutedForeground: "hsl(28, 18%, 33%)", accent: "hsl(36, 24%, 87%)", destructive: "hsl(0, 60%, 45%)",
  success: "hsl(146, 28%, 30%)", successSubtle: "hsl(130, 20%, 90%)", warning: "hsl(34, 70%, 30%)", warningSubtle: "hsl(40, 65%, 88%)",
  info: "hsl(207, 35%, 34%)", infoSubtle: "hsl(205, 30%, 91%)", border: "hsl(32, 20%, 81%)", input: "hsl(32, 25%, 78%)", transparent: "transparent",
};

/** The colours a subject, teacher or collection can take. */
export const keyColors = {
  terracotta: "hsl(16, 62%, 38%)", sage: "hsl(146, 28%, 30%)", gold: "hsl(38, 62%, 32%)", blue: "hsl(207, 35%, 34%)", plum: "hsl(320, 25%, 42%)",
  coral: "hsl(8, 70%, 58%)", amber: "hsl(28, 75%, 50%)", teal: "hsl(178, 45%, 38%)", indigo: "hsl(235, 40%, 50%)", slate: "hsl(215, 20%, 45%)",
};

export const alpha = (color: string, opacity: number) => color.replace("hsl(", "hsla(").replace(")", `, ${opacity})`);

export const fonts = {
  sans: "Atkinson",
  /** Buttons and fields: the same face, not size-matched to the serif. */
  control: "AtkinsonUI",
  serif: "Cormorant",
  numeric: "Manrope",
};

export const sizes = {
  xs: { fontSize: 12, lineHeight: 16 }, sm: { fontSize: 14, lineHeight: 20 }, base: { fontSize: 16, lineHeight: 24 }, lg: { fontSize: 18, lineHeight: 28 },
  xl: { fontSize: 20, lineHeight: 28 }, xl2: { fontSize: 24, lineHeight: 32 }, xl3: { fontSize: 30, lineHeight: 36 }, /* Room for the serif's descenders, which Android clips. */ xl4: { fontSize: 36, lineHeight: 43 },
  xl5: { fontSize: 48, lineHeight: 48 }, xl8: { fontSize: 96, lineHeight: 96 },
};

export const radius = { sm: 4, md: 6, lg: 10, full: 9999 };

export const shadows = { soft: "0 2px 6px hsla(25, 25%, 18%, 0.05)", raised: "0 6px 20px -4px hsla(25, 25%, 18%, 0.12)" };

/** Tablets and landscape: the sidebar layout. */
const WIDE = 700;
/** The sidebar grows with the window. */
export const useSidebarWidth = () => { const { width } = useWindowDimensions(); return width >= 1600 ? 250 : width >= 1151 ? 208 : width >= WIDE ? 195 : 0; };
export const useWide = (from = WIDE) => useWindowDimensions().width >= from;
/** A phone on its side. */
export const useShortLandscape = () => { const { width, height } = useWindowDimensions(); return width > height && height <= 500; };
/** A share of the window's height, fixed at launch: for limits, not for layouts that follow a rotation. */
export const vh = (percent: number) => (Dimensions.get("window").height * percent) / 100;

export const shared = StyleSheet.create({
  /** Read by a screen reader, never drawn. */
  /** Keeps its own width in a column, as an inline button did. */
  start: { alignSelf: "flex-start" },
  srOnly: { position: "absolute", width: 1, height: 1, overflow: "hidden", opacity: 0 },
});
