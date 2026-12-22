/** `react-native` for the tests: the same component API drawn with DOM elements, so testing-library can query it. */
import { createElement, forwardRef, useImperativeHandle, useRef, useState, useEffect, useLayoutEffect } from "react";
import { createPortal } from "react-dom";

// What a native view can be asked; jsdom lays nothing out, so every answer is the DOM's zero.
Object.assign(HTMLElement.prototype, {
  measureInWindow(this: HTMLElement, done: (x: number, y: number, w: number, h: number) => void) { const r = this.getBoundingClientRect(); done(r.x, r.y, r.width, r.height); },
});

/** `onLayout` fires once mounted, as it does on a device. */
function useLayout(ref: any, onLayout?: (e: unknown) => void) {
  const node = useRef<HTMLElement>(null);
  useImperativeHandle(ref, () => node.current!);
  useEffect(() => { const r = node.current!.getBoundingClientRect(); onLayout?.({ nativeEvent: { layout: { x: r.x, y: r.y, width: r.width, height: r.height } } }); }, []);
  return node;
}

const flat = (style: any): any => Array.isArray(style) ? Object.assign({}, ...style.map(flat)) : style || undefined;

/** RN props a DOM element cannot take are dropped; `aria-*`, `data-*`, `role`, `className` pass through. */
function dom({ style, nativeID, testID, accessibilityLabel, accessible: _a, collapsable: _c, pointerEvents: _p, numberOfLines: _n, hitSlop: _h, onLayout: _l, inert, ...props }: any) {
  const { transform, ...css } = flat(style) ?? {};
  return {
    ...Object.fromEntries(Object.entries(props).filter(([key]) => !/ClassName$|^(keyboardShouldPersistTaps|nestedScrollEnabled|contentContainerStyle|underlineColorAndroid|statusBarTranslucent|navigationBarTranslucent|showsVerticalScrollIndicator|showsHorizontalScrollIndicator|scrollEventThrottle|onScroll|onContentSizeChange)$/.test(key))),
    style: typeof transform === "string" ? { ...css, transform } : css,
    id: nativeID,
    "data-testid": testID ?? props["data-testid"],
    "aria-label": props["aria-label"] ?? accessibilityLabel,
    inert: inert || undefined,
  };
}

export const View = forwardRef((props: any, ref) => createElement("div", { ref: useLayout(ref, props.onLayout), ...dom(props) }));
export const Text = forwardRef(({ onPress, ...props }: any, ref) => createElement("span", { ref, ...dom(props), onClick: onPress }));
export const Image = ({ source, alt, ...props }: any) => createElement("img", { src: source?.uri, alt: alt ?? "", ...dom(props) });

export const Pressable = forwardRef(({ onPress, onPressIn, onPressOut, onLongPress, disabled, className, children, ...props }: any, ref) => {
  const tag = props.role ? "button" : "div";
  return createElement(tag, {
    ref, ...dom(props), className, disabled: tag === "button" ? disabled : undefined, type: tag === "button" ? "button" : undefined,
    onClick: disabled ? undefined : (e: Event) => { e.stopPropagation(); onPress?.(e); },
    onPointerEnter: onPressIn, onPointerLeave: onPressOut, onContextMenu: onLongPress,
  }, typeof children === "function" ? children({ pressed: false }) : children);
});

export const ScrollView = forwardRef(({ children, contentContainerClassName, horizontal: _h, ...props }: any, ref) => {
  const node = useRef<HTMLDivElement>(null);
  useImperativeHandle(ref, () => Object.assign(node.current!, {
    scrollTo: ({ x = 0, y = 0 } = {}) => { node.current!.scrollLeft = x; node.current!.scrollTop = y; },
    scrollToEnd: () => undefined,
  }));
  return createElement("div", { ref: node, ...dom(props) }, createElement("div", { className: contentContainerClassName }, children));
});

export const TextInput = forwardRef((raw: any, ref) => {
  const { onChangeText, onSubmitEditing, onKeyPress, onSelectionChange, editable = true, multiline, numberOfLines, keyboardType, returnKeyType: _r, submitBehavior, textAlignVertical: _t, autoFocus, ...props } = raw;
  const node = useRef<HTMLInputElement>(null);
  useImperativeHandle(ref, () => Object.assign(node.current!, { setSelection: (a: number, b: number) => node.current!.setSelectionRange(a, b) }));
  return createElement(multiline ? "textarea" : "input", {
    ref: node, ...dom(props), autoFocus, type: props.role === "spinbutton" ? "number" : undefined, readOnly: !editable, disabled: !editable, rows: multiline ? numberOfLines : undefined,
    inputMode: /pad|numeric/.test(keyboardType ?? "") ? "numeric" : undefined,
    onChange: (e: any) => onChangeText?.(e.target.value),
    onSelect: (e: any) => onSelectionChange?.({ nativeEvent: { selection: { start: e.target.selectionStart, end: e.target.selectionEnd } } }),
    onKeyDown: (e: any) => {
      if (e.key === "Enter" && !e.shiftKey && submitBehavior !== "newline") { e.preventDefault(); onSubmitEditing?.(); }
      else onKeyPress?.({ nativeEvent: { key: e.key } });
    },
  });
});

/** The hardware back button, which Escape stands for: it closes the topmost modal. */
const open: (() => void)[] = [];
document.addEventListener("keydown", (e) => { if (e.key === "Escape") open.at(-1)?.(); });

/** A modal covers the screen: what was there before is out of reach of a screen reader until it closes. */
function Window({ onRequestClose, children }: any) {
  const [host] = useState(() => document.createElement("div"));
  const close = useRef(onRequestClose);
  close.current = onRequestClose;
  useLayoutEffect(() => {
    const back = () => close.current?.();
    open.push(back);
    const behind = [...document.body.children].filter((el) => !el.hasAttribute("aria-hidden"));
    behind.forEach((el) => el.setAttribute("aria-hidden", "true"));
    document.body.appendChild(host);
    return () => { open.splice(open.indexOf(back), 1); host.remove(); behind.forEach((el) => el.removeAttribute("aria-hidden")); };
  }, [host]);
  return createPortal(children, host);
}
export const Modal = ({ visible = true, ...props }: any) => (visible ? createElement(Window, props) : null);
export const KeyboardAvoidingView = View;

export function useWindowDimensions() {
  const read = () => ({ width: window.innerWidth, height: window.innerHeight, scale: 1, fontScale: 1 });
  const [size, setSize] = useState(read);
  useEffect(() => { const on = () => setSize(read()); window.addEventListener("resize", on); return () => window.removeEventListener("resize", on); }, []);
  return size;
}

const subscription = { remove: () => undefined };
export const AccessibilityInfo = {
  isScreenReaderEnabled: () => Promise.resolve(false), isReduceMotionEnabled: () => Promise.resolve(false),
  addEventListener: () => subscription, setAccessibilityFocus: (node: HTMLElement) => { if (!node.hasAttribute("tabindex") && !node.matches("button,input,textarea,a[href]")) node.tabIndex = -1; node.focus(); },
  announceForAccessibility: () => undefined,
};
export const Keyboard = { addListener: () => subscription, dismiss: () => undefined };
export const BackHandler = { addEventListener: () => subscription, exitApp: () => undefined };
export const AppState = {
  get currentState() { return document.visibilityState === "hidden" ? "background" : "active"; },
  addEventListener: (_: string, listener: (state: string) => void) => {
    const on = () => listener(AppState.currentState);
    document.addEventListener("visibilitychange", on);
    return { remove: () => document.removeEventListener("visibilitychange", on) };
  },
};
export const Alert = {
  alert: (_title: string, message?: string, buttons?: { text?: string; style?: string; onPress?: () => void }[]) =>
    buttons?.find((b) => (b.style === "cancel") !== window.confirm(message))?.onPress?.(),
};
export const Linking = { openURL: (url: string) => { window.open(url); return Promise.resolve(); } };
export const findNodeHandle = (node: unknown) => node;
export const Platform = { OS: "android", select: (o: any) => o.android ?? o.default };

const done = { start: (end?: (r: { finished: boolean }) => void) => end?.({ finished: true }), stop: () => undefined, reset: () => undefined };
class Value {
  constructor(public value: number) {}
  setValue(value: number) { this.value = value; }
  interpolate() { return this.value; }
  stopAnimation() {}
}
export const Animated = { Value, View, Text, timing: () => done, spring: () => done, delay: () => done, loop: () => done, sequence: () => done, parallel: () => done };
export const Easing = { linear: (t: number) => t, ease: (t: number) => t, inOut: (f: unknown) => f, out: (f: unknown) => f, in: (f: unknown) => f, bezier: () => (t: number) => t, quad: (t: number) => t, cubic: (t: number) => t };
export const StyleSheet = { create: <T,>(s: T) => s, flatten: flat, absoluteFill: {} };
