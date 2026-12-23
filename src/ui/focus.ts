import { useContext, useEffect, useImperativeHandle, useRef, type Ref, type RefObject } from "react";
import { AccessibilityInfo, Dimensions, findNodeHandle } from "react-native";
import { LabelPressCtx } from "./context";

type Focusable = { focus?: () => void; compareDocumentPosition?: (other: unknown) => number; measureInWindow?: (done: (x: number, y: number, width: number, height: number) => void) => void };
const registry = new Map<Focusable, string>();

let page: { scrollTo: (y: number) => void; offset: () => number } | undefined;
/** The app shell's scroller, which brings a focused node into view as a browser does. */
export const setPageScroller = (scroller: typeof page) => { page = scroller; };

let typing: Focusable | undefined;
/** Remembers the page's field that holds the text cursor. */
export const setTyping = (node: unknown) => { typing = node as Focusable | undefined; };
/** Scrolls the page until that field clears the keyboard and the save bar resting on it. */
export const revealTyping = (keyboard: number) => typing?.measureInWindow?.((_x, y, _width, height) => {
  const hidden = y + height - (Dimensions.get("window").height - keyboard - 96);
  if (page && hidden > 0) page.scrollTo(page.offset() + hidden);
});

/** Moves keyboard and screen-reader focus to a field, button or message, and scrolls the page to it. */
export function focusNode(node: unknown): void {
  if (!node) return;
  (node as Focusable).measureInWindow?.((_x, y, _width, height) => {
    // Under the header or the floating bars counts as out of view.
    if (page && (y < 80 || y + height > Dimensions.get("window").height - 160)) page.scrollTo(Math.max(0, page.offset() + y - 120));
  });
  (node as Focusable).focus?.();
  const handle = findNodeHandle?.(node as never);
  if (typeof handle === "number") AccessibilityInfo.setAccessibilityFocus(handle);
}

/** `document.getElementById(id)?.focus()` for React Native: the first on the page when several share the id. */
export const focusById = (id: string) =>
  focusNode([...registry.keys()].filter((node) => registry.get(node) === id).sort((a, b) => a.compareDocumentPosition!(b) & 4 ? -1 : 1)[0]);

/** Ref that also registers the node under `id`. */
export function useIdRef<T>(id: string | undefined, forwarded: Ref<T> | undefined): RefObject<T | null> {
  const current = useRef<T | null>(null);
  useImperativeHandle(forwarded, () => current.current!, []);
  useEffect(() => {
    if (!id || !current.current) return;
    const node = current.current as Focusable;
    registry.set(node, id);
    return () => { registry.delete(node); };
  });
  return current;
}

const presses = new Map<string, () => void>();
/** `<label for=id>`: pressing it presses the control, or focuses the field. */
export const pressById = (id: string) => (presses.get(id) ?? (() => focusById(id)))();
/** What a control does when its label is pressed. */
export function useLabelPress(id: string | undefined, press: () => void) {
  const labelRef = useContext(LabelPressCtx);
  useEffect(() => {
    if (labelRef) labelRef.current = press;
    if (!id) return;
    presses.set(id, press);
    return () => { if (presses.get(id) === press) presses.delete(id); };
  });
}
/** Names a control after its `<label for=id>`; an explicit `aria-label` wins. */
export const labelledBy = (id: string | undefined, label: string | undefined) => (id && !label ? `label:${id}` : undefined);
