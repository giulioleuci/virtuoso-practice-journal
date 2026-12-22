import { useCallback, useContext, useEffect, useRef, type Ref } from "react";
import { AccessibilityInfo, findNodeHandle } from "react-native";
import { LabelPressCtx } from "./context";

type Focusable = { focus?: () => void };
const registry = new Map<string, Focusable>();

/** Moves keyboard and screen-reader focus to a field, button or message. */
export function focusNode(node: unknown): void {
  if (!node) return;
  (node as Focusable).focus?.();
  const handle = findNodeHandle?.(node as never);
  if (typeof handle === "number") AccessibilityInfo.setAccessibilityFocus(handle);
}

/** `document.getElementById(id)?.focus()` for React Native. */
export const focusById = (id: string) => focusNode(registry.get(id));

/** Ref that also registers the node under `id`. */
export function useIdRef<T>(id: string | undefined, forwarded: Ref<T> | undefined): (node: T | null) => void {
  const current = useRef<T | null>(null);
  useEffect(() => {
    if (!id || !current.current) return;
    const node = current.current as Focusable;
    registry.set(id, node);
    return () => { if (registry.get(id) === node) registry.delete(id); };
  });
  // Stable while `forwarded` is, so a callback ref that moves focus runs once, not on every render.
  return useCallback((node: T | null) => {
    current.current = node;
    if (typeof forwarded === "function") forwarded(node);
    else if (forwarded) forwarded.current = node;
  }, [forwarded]);
}

const presses = new Map<string, () => void>();
/** `<label for=id>`: pressing it presses the control, or focuses the field. */
export const pressById = (id: string) => (presses.get(id) ?? (() => focusById(id)))();
/** What a control does when its label is pressed. */
export function useLabelPress(id: string | undefined, press: () => void) {
  const label = useContext(LabelPressCtx);
  useEffect(() => {
    if (label) label.current = press;
    if (!id) return;
    presses.set(id, press);
    return () => { if (presses.get(id) === press) presses.delete(id); };
  });
}
/** Names a control after its `<label for=id>`; an explicit `aria-label` wins. */
export const labelledBy = (id: string | undefined, label: string | undefined) => (id && !label ? `label:${id}` : undefined);
