/**
 * The web's cascade, as far as this app uses it. React Native resolves no media queries we can inspect,
 * inherits no text styles and defaults flex to a column, so class strings are resolved here before Uniwind sees them.
 */
import { clsx, type ClassValue } from "clsx";
import { extendTailwindMerge } from "tailwind-merge";

// As in CSS, a font size does not cancel a `leading-*` written before it (Tailwind 4 keeps it in `--tw-leading`).
const merge = extendTailwindMerge({ extend: { classGroups: { "font-family": [{ font: ["numeric", "control"] }] } }, override: { conflictingClassGroups: { "font-size": [] } } });
export const cn = (...inputs: ClassValue[]) => merge(clsx(inputs));

const SIZES: Record<string, number> = { sm: 640, md: 768, lg: 1024, xl: 1280 };
const KEPT = new Set(["active", "disabled", "focus", "android"]);

/** Splits `a:b:c` outside brackets and parentheses. */
function parts(token: string): string[] {
  const out: string[] = [];
  let depth = 0, from = 0;
  for (let i = 0; i < token.length; i++) {
    const c = token[i];
    if (c === "[" || c === "(") depth++;
    else if (c === "]" || c === ")") depth--;
    else if (c === ":" && !depth) { out.push(token.slice(from, i)); from = i + 1; }
  }
  out.push(token.slice(from));
  return out;
}

/** Cascade position of a variant on this screen; `null` when it does not apply. */
function rank(variant: string, width: number, height: number): number | null {
  if (KEPT.has(variant)) return 0;
  const min = /^min-\[(\d+)px\]$/.exec(variant)?.[1] ?? SIZES[variant];
  if (min !== undefined) return width >= Number(min) ? Number(min) : null;
  const max = /^max-\[(\d+)px\]$/.exec(variant)?.[1] ?? SIZES[variant.replace(/^max-/, "")];
  if (variant.startsWith("max-") && max !== undefined) return width < Number(max) ? 10_000 - Number(max) : null;
  if (variant === "short-landscape") return width > height && height <= 500 ? 20_000 : null;
  return null;
}

/** Applies responsive variants, drops the web-only ones (hover, focus-visible, pseudo-elements, selectors). */
export function resolve(className: string | undefined, width: number, height: number): string {
  if (!className) return "";
  const base: string[] = [];
  const late: [number, string][] = [];
  for (const token of className.split(/\s+/)) {
    if (!token) continue;
    const variants = parts(token);
    let utility = variants.pop()!;
    // `space-*` relies on child selectors; `gap` gives the same spacing inside a flex box.
    utility = utility.replace(/^(-?)space-([xy])-/, "$1gap-$2-").replace(/^place-(items|content)-center$/, "items-center justify-center");
    let at = 0, keep = "", ok = !utility.startsWith("[") && !variants.some((v) => v.startsWith("["));
    for (const v of variants) {
      const r = ok ? rank(v, width, height) : null;
      if (r === null) { ok = false; break; }
      if (KEPT.has(v)) keep += `${v}:`;
      at = Math.max(at, r);
    }
    if (!ok) continue;
    if (at) late.push([at, keep + utility]);
    else base.push(keep + utility);
  }
  return merge(...base, ...late.sort((a, b) => a[0] - b[0]).map(([, c]) => c));
}

const TEXT = /^(?:text-(?!ellipsis|clip)|font-|tracking-|leading-|uppercase$|lowercase$|capitalize$|normal-case$|italic$|not-italic$|underline(?:$|-offset)|line-through$|no-underline$|tabular-nums$|truncate$|line-clamp-|whitespace-|decoration-)/;

export const isText = (token: string) => TEXT.test(token.slice(token.lastIndexOf(":", token.indexOf("[") < 0 ? undefined : token.indexOf("[")) + 1));

/** `[box, text]` */
export function split(classes: string): [string, string] {
  const box: string[] = [], text: string[] = [];
  for (const token of classes.split(" ")) {
    if (!token) continue;
    (isText(token) ? text : box).push(token);
    if (token === "tabular-nums") text.push("font-numeric");
  }
  return [box.join(" "), text.join(" ")];
}

export const has = (classes: string, pattern: RegExp) => classes.split(" ").some((c) => pattern.test(c));

export type Layout = "block" | "row" | "col" | "grid";
export function layoutOf(box: string): Layout {
  if (has(box, /^(inline-)?grid$/)) return "grid";
  if (!has(box, /^(inline-)?flex$/)) return "block";
  return has(box, /^flex-col(-reverse)?$/) ? "col" : "row";
}

/** Grid tracks as flex weights (`fr`) or fixed widths (`px`). */
export type Track = { flex?: number; width?: number | "auto" };
export function tracks(box: string): Track[] | null {
  const token = box.split(" ").filter((c) => c.startsWith("grid-cols-")).pop();
  if (!token) return null;
  const value = token.slice("grid-cols-".length);
  if (/^\d+$/.test(value)) return Array.from({ length: Number(value) }, () => ({ flex: 1 }));
  if (value.includes("repeat(")) return null; // auto-fill grids wrap instead
  return value.slice(1, -1).split("_").map((t) => {
    const px = /^([\d.]+)(px|rem)$/.exec(t);
    if (px) return { width: Number(px[1]) * (px[2] === "rem" ? 16 : 1) };
    if (t === "auto") return { width: "auto" as const };
    return { flex: Number(/([\d.]+)fr/.exec(t)?.[1] ?? 1) };
  });
}

/** CSS paints positioned elements above their in-flow siblings; React Native paints in source order. */
const positioned = (classes: string) => /(?:^| )absolute(?: |$)/.test(classes) && !/(?:^| )-?z-/.test(classes) ? `${classes} z-[1]` : classes;

/** `aria-selected:` and friends: the element knows its state, so the variant is unwrapped while it holds. */
export const stateful = (className: string | undefined, on: unknown) => on ? className?.replace(/(?<=^| )(?:data-\[state=active\]|aria-selected|aria-\[current=page\]):/g, "") : className;

/** The classes a native view understands: the web's display keywords only steered the layout above. */
export const native = (classes: string) => positioned(classes).replace(/(^| |:)inline-flex(?=$| )/g, "$1flex").replace(/(?:^| )(?:[a-z]+:)*(?:block|grid|inline|inline-block|inline-grid|table)(?=$| )/g, "");
