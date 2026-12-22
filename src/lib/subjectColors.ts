import { color as themeColor } from "@/ui/theme";
import type { ColorKey, SubjectType } from "@/domain/entities/common";

/** Ordered palette for assigning default colors to subjects. */
export const COLOR_KEYS: ColorKey[] = [
  "terracotta", "gold", "coral", "amber",
  "sage", "blue", "plum", "teal", "indigo", "slate",
];

/** Default color by subject type for new subjects without an assigned color. */
const DEFAULT_COLOR_BY_TYPE: Record<SubjectType, ColorKey> = {
  instrument: "terracotta",
  theory: "blue",
  composition: "gold",
  other: "sage",
};

export function getSubjectColor(color?: ColorKey, type?: SubjectType): ColorKey {
  if (color) return color;
  if (type) return DEFAULT_COLOR_BY_TYPE[type];
  return "terracotta";
}

/** Resolve a CSS color string for a subject, preferring a custom color when set. */
export function subjectColorCss(color?: ColorKey, type?: SubjectType, customColor?: string): string {
  if (customColor) return customColor;
  return themeColor(`key-${getSubjectColor(color, type)}`);
}
