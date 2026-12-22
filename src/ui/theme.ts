/** The CSS custom properties of `global.css`, for the places that need a value: SVG paint, icons, native props. */
const hsl = {
  background: "40 30% 96%", foreground: "25 25% 18%", card: "38 28% 94%", popover: "38 28% 97%",
  primary: "16 48% 36%", "primary-foreground": "40 50% 96%", secondary: "36 20% 89%", muted: "38 18% 90%",
  "muted-foreground": "28 18% 33%", accent: "36 24% 87%", destructive: "0 60% 45%", success: "146 28% 30%",
  warning: "34 70% 30%", info: "207 35% 34%", border: "32 20% 81%", input: "32 25% 78%",
  "key-terracotta": "16 62% 38%", "key-sage": "146 28% 30%", "key-gold": "38 62% 32%", "key-blue": "207 35% 34%",
  "key-plum": "320 25% 42%", "key-coral": "8 70% 58%", "key-amber": "28 75% 50%", "key-teal": "178 45% 38%",
  "key-indigo": "235 40% 50%", "key-slate": "215 20% 45%",
};

export type ColorToken = keyof typeof hsl;
export const color = (token: ColorToken, alpha = 1) => `hsla(${hsl[token].replace(/ /g, ", ")}, ${alpha})`;
