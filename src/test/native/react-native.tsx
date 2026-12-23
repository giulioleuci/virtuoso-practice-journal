/** `react-native` for the tests: the same component API drawn with DOM elements, so testing-library can query it. */
import { Children, createElement, forwardRef, useImperativeHandle, useRef, useState, useEffect, useLayoutEffect } from "react";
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

/** RN props a DOM element cannot take are dropped; `aria-*`, `data-*`, `role` pass through. */
function dom({ style, nativeID, testID, accessibilityLabel, accessible: _a, collapsable: _c, pointerEvents: _p, numberOfLines: _n, adjustsFontSizeToFit: _f, maxFontSizeMultiplier: _m, hitSlop: _h, onLayout: _l, inert, ...props }: any) {
  const { transform, ...css } = flat(style) ?? {};
  return {
    ...Object.fromEntries(Object.entries(props).filter(([key]) => !/^(keyboardShouldPersistTaps|nestedScrollEnabled|contentContainerStyle|accessibilityActions|onStartShouldSetResponder|onMoveShouldSetResponder|onResponderGrant|onResponderMove|underlineColorAndroid|statusBarTranslucent|navigationBarTranslucent|showsVerticalScrollIndicator|showsHorizontalScrollIndicator|scrollEventThrottle|onScroll|onScrollBeginDrag|onContentSizeChange|placeholderTextColor|allowFontScaling|selectionColor|cursorColor)$/.test(key))),
    style: typeof transform === "string" ? { ...css, transform } : css,
    id: nativeID,
    "data-testid": testID ?? props["data-testid"],
    "aria-label": props["aria-label"] ?? accessibilityLabel,
    inert: inert || undefined,
  };
}

/** Loose words crash the app on a device: only `<Text>` may hold them. */
function noWords(children: any) {
  Children.forEach(children, (child) => { if ((typeof child === "string" && child) || typeof child === "number") throw new Error(`Text strings must be rendered within a <Text>: "${child}"`); });
  return children;
}

/** A slider moves with the arrow keys, which stand for the screen reader's adjust gestures. */
const adjust = (act?: (e: unknown) => void) => act && ((e: any) => { const actionName = { ArrowRight: "increment", ArrowLeft: "decrement" }[e.key as string]; if (actionName) act({ nativeEvent: { actionName } }); });

export const View = forwardRef(({ onAccessibilityAction, ...props }: any, ref) => createElement("div", { ref: useLayout(ref, props.onLayout), ...dom(props), onKeyDown: adjust(onAccessibilityAction) }, noWords(props.children)));
/** An icon is a letter of the icon font: a drawing, not words. */
const isGlyph = (children: unknown) => typeof children === "string" && /^[\uE000-\uF8FF]$/.test(children);
export const Text = forwardRef(({ onPress, children, ...props }: any, ref) => createElement("span", { ref, ...dom(props), onClick: onPress, "data-icon": isGlyph(children?.props?.children ?? children) ? "" : undefined }, isGlyph(children) ? null : children));
export const Image = ({ source, alt, ...props }: any) => createElement("img", { src: source?.uri, alt: alt ?? "", ...dom(props) });

export const Pressable = forwardRef(({ onPress, onPressIn, onPressOut, onLongPress, disabled, children, style, ...props }: any, ref) => {
  const tag = props.role ? "button" : "div";
  return createElement(tag, {
    ref, ...dom({ ...props, style: typeof style === "function" ? style({ pressed: false }) : style }), disabled: tag === "button" ? disabled : undefined, type: tag === "button" ? "button" : undefined,
    onClick: disabled ? undefined : (e: Event) => { e.stopPropagation(); onPress?.(e); },
    onPointerEnter: onPressIn, onPointerLeave: onPressOut, onContextMenu: onLongPress,
  }, noWords(typeof children === "function" ? children({ pressed: false }) : children));
});

/** jsdom has no layout: a test gives the element its sizes, and they are reported at each scroll. */
export const ScrollView = forwardRef(({ children, horizontal: _h, onScroll, onLayout, onContentSizeChange, ...props }: any, ref) => {
  const node = useRef<HTMLDivElement>(null);
  useImperativeHandle(ref, () => Object.assign(node.current!, {
    scrollTo: ({ x = 0, y = 0 } = {}) => { node.current!.scrollLeft = x; node.current!.scrollTop = y; },
    scrollToEnd: () => undefined,
  }));
  const report = () => {
    const { clientWidth, clientHeight, scrollWidth, scrollHeight, scrollLeft, scrollTop } = node.current!;
    onLayout?.({ nativeEvent: { layout: { x: 0, y: 0, width: clientWidth, height: clientHeight } } });
    onContentSizeChange?.(scrollWidth, scrollHeight);
    onScroll?.({ nativeEvent: { contentOffset: { x: scrollLeft, y: scrollTop }, contentSize: { width: scrollWidth, height: scrollHeight }, layoutMeasurement: { width: clientWidth, height: clientHeight } } });
  };
  return createElement("div", { ref: node, ...dom(props), "data-scroll": "", onScroll: report }, createElement("div", null, noWords(children)));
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
  addEventListener: () => subscription, setAccessibilityFocus: (handle: number) => { const node = handles[handle]; if (!node.hasAttribute("tabindex") && !node.matches("button,input,textarea,a[href]")) node.tabIndex = -1; node.focus(); },
  announceForAccessibility: () => undefined,
};
/** What the device tells the app: `device.emit("keyboardDidShow", …)`, `device.emit("hardwareBackPress")`. */
export const device = new class {
  listeners: { name: string; run: (event?: any) => unknown }[] = [];
  on = (name: string, run: (event?: any) => unknown) => { const entry = { name, run }; this.listeners.push(entry); return { remove: () => { this.listeners = this.listeners.filter((l) => l !== entry); } }; };
  /** Like Android, the last listener is asked first and one that answers true ends it. */
  emit = (name: string, event?: unknown) => this.listeners.filter((l) => l.name === name).reverse().some((l) => l.run(event) === true);
}();
export const Keyboard = { addListener: device.on, dismiss: () => undefined };
export const BackHandler = { addEventListener: device.on, exitApp: () => undefined };
export const Dimensions = { get: () => ({ width: window.innerWidth, height: window.innerHeight, scale: 1, fontScale: 1 }) };
export const AppState = {
  get currentState() { return document.hidden || document.visibilityState === "hidden" ? "background" : "active"; },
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
const handles: HTMLElement[] = [];
export const findNodeHandle = (node: HTMLElement) => handles.push(node) - 1;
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
