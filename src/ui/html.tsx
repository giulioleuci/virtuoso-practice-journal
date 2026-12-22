/**
 * The HTML elements the screens are written in, rendered with React Native views.
 * They reproduce what the web gave for free: inherited text styles, inline text flow, flex rows, grids and dividers.
 */
import { Children, cloneElement, createContext, Fragment, isValidElement, useContext, useId, useRef, useState, type ReactElement, type ReactNode, type Ref } from "react";
import { Image, Linking, Pressable, ScrollView, Text as RNText, View, useWindowDimensions, type LayoutChangeEvent, type StyleProp, type ViewStyle } from "react-native";
import { Portal } from "@rn-primitives/portal";
import { cn, has, layoutOf, native, resolve, stateful, split, tracks, type Layout } from "./cls";
import { ControlCtx, FlowCtx, FormCtx, HostCtx, IconSizeCtx, InTextCtx, LabelCtx, LabelPressCtx, TextCtx, useClasses } from "./context";
import { pressById, useIdRef } from "./focus";

/** A DOM-like event for the handlers written for the web. */
export interface PressEvent { preventDefault(): void; stopPropagation(): void; defaultPrevented: boolean; currentTarget: any; target: any }
export const pressEvent = (target: unknown = null): PressEvent => {
  const event: PressEvent = { defaultPrevented: false, preventDefault: () => { event.defaultPrevented = true; }, stopPropagation: () => undefined, currentTarget: target, target };
  return event;
};

export interface HtmlProps {
  className?: string;
  children?: ReactNode;
  style?: StyleProp<ViewStyle>;
  id?: string;
  ref?: Ref<any>;
  role?: string;
  /** Read by the tests; a native view ignores it. */
  href?: string;
  title?: string;
  tabIndex?: number;
  inert?: boolean;
  accessible?: boolean;
  nativeID?: string;
  onClick?: (event: PressEvent) => void;
  disabled?: boolean;
  onLayout?: (event: LayoutChangeEvent) => void;
  [key: `aria-${string}`]: any;
  [key: `data-${string}`]: any;
}

/** Translates the ARIA attributes React Native spells differently; it ignores the rest of the web's. */
function a11y(props: Record<string, any>) {
  const out: Record<string, any> = { ...props };
  if (props["aria-current"]) out["aria-selected"] = true;
  if (props["aria-pressed"] !== undefined) out["aria-selected"] = props["aria-pressed"] === true || props["aria-pressed"] === "true";
  if (props.inert) { out.pointerEvents = "none"; out["aria-hidden"] = true; }
  if (props["data-testid"]) out.testID = props["data-testid"];
  return out;
}

const INLINE = Symbol("inline");
const inline = <T,>(component: T): T => Object.assign(component as object, { [INLINE]: true }) as T;
const BOXY = /^(flex|inline-flex|grid|inline-grid|inline-block|block|absolute|relative|rounded.*|border.*|bg-.*|h-.*|w-.*|size-.*|min-[wh]-.*|max-w-.*|-?[pm][xytblr]?-.*|sr-only|hidden)$/;

const isWords = (node: ReactNode): node is string | number => typeof node === "string" || typeof node === "number";

/** Whether an element flows inside a line of text, as a web inline element would. */
function isInline(node: ReactNode): boolean {
  if (isWords(node)) return true;
  if (!isValidElement<{ className?: string; children?: ReactNode }>(node)) return false;
  // An icon set in a line of text.
  if (node.props.className && has(node.props.className, /^inline-block$/) && has(node.props.className, /^align-middle$/)) return true;
  if (node.type !== Fragment && !(node.type as { [INLINE]?: boolean })?.[INLINE]) return false;
  if (node.props.className && has(node.props.className, BOXY)) return false;
  return Children.toArray(node.props.children).every(isInline);
}

const unfragment = (children: ReactNode): ReactNode[] =>
  Children.toArray(children).flatMap((child) => isValidElement<{ children?: ReactNode }>(child) && child.type === Fragment ? unfragment(child.props.children) : [child]);

/** `position: fixed`: rendered in the nearest host, keeping the form and text styles of where it was written. */
function Fixed({ children }: { children: ReactNode }) {
  const host = useContext(HostCtx);
  const form = useContext(FormCtx);
  const text = useContext(TextCtx);
  return (
    <Portal name={useId()} hostName={host}>
      <FormCtx.Provider value={form}>
        <TextCtx.Provider value={text}>{children}</TextCtx.Provider>
      </FormCtx.Provider>
    </Portal>
  );
}

/** Text runs get a `<Text>` of their own; in block layout, inline elements join the run. */
export function flowChildren(children: ReactNode, layout: Layout): ReactNode[] {
  const out: ReactNode[] = [];
  let run: ReactNode[] = [];
  const flush = () => {
    if (run.some((n) => !isWords(n) || String(n).trim() !== "")) out.push(<Text key={`text-${out.length}`} flow={layout}>{run}</Text>);
    run = [];
  };
  for (const node of unfragment(children)) {
    if (isWords(node) || (layout === "block" && isInline(node))) run.push(node);
    else { flush(); out.push(node); }
  }
  flush();
  return out;
}

export interface TextProps extends Omit<HtmlProps, "style"> { style?: any; numberOfLines?: number; flow?: Layout }

export function Text({ className, children, onClick, flow, ref, ...rest }: TextProps) {
  const nested = useContext(InTextCtx);
  const inherited = useContext(TextCtx);
  const control = useContext(ControlCtx);
  const { parent } = useContext(FlowCtx);
  const [box, text] = split(useClasses(className));
  const all = cn(inherited, text);
  const clamp = /(?:^| )line-clamp-(\d+)/.exec(all)?.[1];
  const lines = clamp ? Number(clamp) : has(all, /^(truncate|whitespace-nowrap)$/) ? 1 : undefined;
  const classes = nested
    ? cn(box, text)
    : cn(control ? "font-control" : "font-sans", "text-base text-foreground", all, (flow ?? parent) === "row" && "shrink", box);
  // On the web an arbitrary size keeps the body's line height; a native one would take the font's full box.
  const leaded = /(?:^| )text-\[[\d.]+(?:rem|px)\]/.test(classes) && !/(?:^| )leading-/.test(classes) ? `${classes} leading-normal` : classes;
  return (
    <RNText ref={ref} className={native(leaded)} numberOfLines={rest["aria-hidden"] ? undefined : lines} onPress={onClick ? () => onClick(pressEvent()) : undefined} {...a11y(rest)}>
      <InTextCtx.Provider value={true}>
        <TextCtx.Provider value={all}>{children}</TextCtx.Provider>
      </InTextCtx.Provider>
    </RNText>
  );
}

const CONTENT = /^(flex-row.*|flex-col.*|flex-wrap|flex-nowrap|gap-.*|p[xytblr]?-.*|items-.*|justify-.*|content-.*)$/;
const NO_SHRINK = /^(shrink-0|flex-none|flex-1|flex-auto|size-.*|w-(?!full|auto).*)$/;

function cells(children: ReactNode[], columns: NonNullable<ReturnType<typeof tracks>>, box: string, screen: { width: number; height: number }) {
  const rowClass = cn("flex-row", box.split(" ").filter((c) => /^(gap-|items-)/.test(c)).join(" "));
  const center = has(box, /^(justify-items-center|place-items-center)$/);
  const rows: ReactNode[] = [];
  let row: ReactNode[] = [];
  const close = () => {
    if (!row.length) return;
    for (let i = row.length; i < columns.length; i++) row.push(<View key={`pad-${i}`} style={columns[i]} />);
    rows.push(<View key={`row-${rows.length}`} className={rowClass}>{row}</View>);
    row = [];
  };
  children.forEach((child, index) => {
    const span = isValidElement<{ className?: string }>(child) ? /(?:^| )col-span-(\d+|full)/.exec(resolve(child.props.className, screen.width, screen.height))?.[1] : undefined;
    if (span && (span === "full" || Number(span) >= columns.length)) { close(); rows.push(child); return; }
    const track = columns[row.length];
    // An `inline-grid` is as wide as its cells: shares of no width would stack them.
    row.push(<View key={`cell-${index}`} className={center ? "items-center" : undefined} style={has(box, /^inline-grid$/) ? undefined : { flex: track.flex, width: track.width, minWidth: 0 }}>{child}</View>);
    if (row.length === columns.length) close();
  });
  close();
  return rows;
}

export function Div({ className, children, style, onClick, disabled, id, ref, ...rest }: HtmlProps) {
  const screen = useWindowDimensions();
  const cls = useClasses(className);
  const outer = useContext(FlowCtx);
  const inherited = useContext(TextCtx);
  const inText = useContext(InTextCtx);
  const setRef = useIdRef(id, ref);
  let [box, text] = split(cls);
  if (has(box, /^hidden$/)) return null;

  const layout = layoutOf(box);
  const hidden = has(box, /^sr-only$/);
  if (hidden) box = "absolute h-px w-px overflow-hidden opacity-0";
  // Alignment does nothing in CSS block layout, but every native view is a flex box.
  if (layout === "block") box = box.split(" ").filter((c) => !/^(items-|justify-(?!self))/.test(c)).join(" ");
  if (layout === "row" && !has(box, /^flex-row(-reverse)?$/)) box = cn("flex-row", box);
  if (outer.parent === "row" && !has(box, NO_SHRINK)) box = cn(box, "shrink");
  if (outer.parent === "block" && has(box, /^inline-(flex|grid|block)$/)) box = cn(box, `self-${outer.align}`);
  const fixed = has(box, /^fixed$/);
  if (fixed) box = cn(box, "absolute");

  const align = has(text, /^text-center$/) ? "center" : has(text, /^text-right$|^text-end$/) ? "end" : has(text, /^text-(left|start)$/) ? "start" : outer.align;
  const columns = layout === "grid" ? tracks(box) : null;
  const divide = /(?:^| )divide-([xy])(?: |$)/.exec(box)?.[1];
  let content = flowChildren(children, columns && columns.length > 1 ? "grid" : layout === "grid" ? "col" : layout);
  if (divide) {
    const colour = /(?:^| )divide-(border(?:\/\d+)?)(?: |$)/.exec(box)?.[1] ?? "border";
    content = content.map((child, i) => i ? <View key={(child as ReactElement).key ?? i} className={cn(divide === "y" ? "border-t" : "border-l", `border-${colour.replace(/^border/, "border")}`)}>{child}</View> : child);
  }
  if (columns && columns.length > 1) content = cells(content, columns, box, screen);
  const own: Layout = columns && columns.length > 1 ? "col" : layout === "grid" ? "col" : layout;

  const scrollX = has(box, /^overflow-x-(auto|scroll)$/);
  const scrolls = scrollX || has(box, /^overflow-(y-)?(auto|scroll)$/);
  const press = onClick ? { onPress: () => onClick(pressEvent()), disabled } : null;
  const Box: any = press ? Pressable : View;
  const boxStyle = style;

  let node: ReactNode;
  if (scrolls) {
    const all = box.split(" ");
    node = (
      <ScrollView ref={setRef as never} horizontal={scrollX} keyboardShouldPersistTaps="handled" nestedScrollEnabled
        className={native(cn(all.filter((c) => !CONTENT.test(c)).join(" "), scrollX ? "grow-0 shrink" : "shrink"))}
        contentContainerClassName={native(all.filter((c) => CONTENT.test(c)).join(" "))} style={boxStyle} {...a11y(rest)}>
        {content}
      </ScrollView>
    );
  } else {
    node = <Box ref={setRef} className={native(cn(box, press && "active:opacity-80"))} style={boxStyle} {...press} {...a11y(rest)} nativeID={id ?? rest.nativeID}>{content}</Box>;
  }
  if (text || align !== outer.align || own !== outer.parent) {
    node = (
      <FlowCtx.Provider value={{ parent: own, align }}>
        <TextCtx.Provider value={text ? cn(inherited, text) : inherited}>{node}</TextCtx.Provider>
      </FlowCtx.Provider>
    );
  }
  if (inText) node = <InTextCtx.Provider value={false}>{node}</InTextCtx.Provider>;
  return fixed ? <Fixed>{node}</Fixed> : <>{node}</>;
}

/** Inline element: text unless its classes make it a box. */
export const Span = inline(function Span(props: HtmlProps) {
  const classes = useClasses(props.className);
  const boxed = has(classes, BOXY) || props.onClick !== undefined && has(classes, /^flex/) || !Children.toArray(props.children).every(isInline) || props.children === undefined;
  return boxed ? <Div {...props} /> : <Text {...(props as TextProps)} />;
});

const styled = (extra: string) => inline(function Styled(props: HtmlProps) { return <Span {...props} className={cn(extra, props.className)} />; });
export const Strong = styled("font-bold");
export const Em = styled("italic");
export const Small = styled("text-xs");
export const Code = styled("font-numeric");

const block = (role?: string, extra?: string) => function Block(props: HtmlProps) { return <Div role={role} {...props} className={extra ? cn(extra, props.className) : props.className} />; };
export const P = block();
/** As on the web, a `<section>` is a landmark only when it has a name. */
export function Section(props: HtmlProps) { return <Div role={props["aria-label"] ? "region" : undefined} {...props} />; }
export const Article = block();
export const Header = block();
export const Footer = block();
export const Aside = block();
export const Nav = block("navigation");
export const Main = block("main");
export const Ul = block("list");
export const Ol = block("list");
export const Li = block("listitem");
export const Dl = block();
export const Dt = block();
export const Dd = block();
export const Figure = block();
export const Figcaption = block();
export const Fieldset = block("group");
export const Legend = block();
export const Output = block("status");
/** `<progress>`: the fill takes the colour written for the web's `::-webkit-progress-value`. */
export function Progress({ value = 0, max = 1, className, ...props }: HtmlProps & { value?: number; max?: number }) {
  const fill = /progress-value\]:(bg-[\w-]+)/.exec(className ?? "")?.[1] ?? "bg-primary";
  const ratio = Math.min(Math.max(value / max, 0), 1);
  return (
    <Div role="progressbar" aria-valuenow={value} aria-valuemin={0} aria-valuemax={max} {...props} className={cn("h-1 overflow-hidden rounded-full bg-secondary", className)}>
      <View className={cn("h-full", fill)} style={{ width: `${ratio * 100}%` }} />
    </Div>
  );
}

const heading = (level: number) => function Heading(props: HtmlProps) { return <Div role="heading" aria-level={level} {...props} className={cn("font-serif", props.className)} />; };
export const H1 = heading(1);
export const H2 = heading(2);
export const H3 = heading(3);
export const H4 = heading(4);

export const Table = block("table");
export const Thead = block("rowgroup");
export const Tbody = block("rowgroup");
export const Tr = block("row", "flex flex-row");
export const Th = block("columnheader", "flex-1 font-semibold");
export const Td = block("cell", "flex-1");
export const Colgroup = (_: HtmlProps) => null;
export const Col = (_: HtmlProps & { span?: number }) => null;

const words = (node: ReactNode): string =>
  Children.toArray(node).map((n) => isWords(n) ? String(n) : isValidElement<{ children?: ReactNode }>(n) && isInline(n) ? words(n.props.children) : "").join("").trim();

/** `<label>`: names the field it wraps. */
export function Label({ children, htmlFor, onClick, ...props }: HtmlProps & { htmlFor?: string }) {
  const control = useRef<(() => void) | null>(null);
  return (
    <LabelCtx.Provider value={words(children) || undefined}>
      <LabelPressCtx.Provider value={control}>
        {/* Not `accessible`: the control stays its own stop for a screen reader. */}
        <Div accessible={false} nativeID={htmlFor ? `label:${htmlFor}` : undefined} {...props}
          onClick={(event) => { onClick?.(event); if (htmlFor) pressById(htmlFor); else control.current?.(); }}>{children}</Div>
      </LabelPressCtx.Provider>
    </LabelCtx.Provider>
  );
}

export interface ButtonHtmlProps extends HtmlProps {
  type?: "button" | "submit" | "reset";
  onPointerEnter?: () => void;
  onPointerLeave?: () => void;
  onLongPress?: () => void;
  onBlur?: () => void;
  onFocus?: () => void;
  onKeyDown?: (event: any) => void;
}

/** `<button>`: a Pressable that submits the surrounding form unless it is `type="button"`. */
export function Button({ className, children, style, onClick, onPointerEnter, onPointerLeave, onKeyDown: _onKeyDown, type, disabled, id, ref, ...rest }: ButtonHtmlProps) {
  const submit = useContext(FormCtx);
  const screen = useWindowDimensions();
  const outer = useContext(FlowCtx);
  const inherited = useContext(TextCtx);
  const setRef = useIdRef(id, ref);
  let [box, text] = split(useClasses(stateful(className, rest["aria-selected"])));
  if (has(box, /^hidden$/)) return null;
  const layout = layoutOf(box);
  // Targets the web stretched with a pseudo-element.
  const hitSlop = has(box, /^tap-44$/) ? { top: 8, bottom: 8 } : className?.includes("before:inset") ? 8 : undefined;
  if (has(box, /^sr-only$/)) box = "absolute h-px w-px overflow-hidden opacity-0";
  if (layout === "row" && !has(box, /^flex-row(-reverse)?$/)) box = cn("flex-row", box);
  if (layout === "block") box = cn("items-center justify-center", box);
  if (outer.parent === "block" && has(box, /^inline-(flex|grid|block)$/)) box = cn(box, `self-${outer.align}`);
  if (has(box, /^fixed$/)) box = cn(box, "absolute");
  const columns = layout === "grid" ? tracks(box) : null;
  const own: Layout = columns && columns.length > 1 ? "col" : layout === "row" ? "row" : "col";
  let content = flowChildren(children, own === "row" ? "row" : layout === "block" ? "block" : "col");
  if (columns && columns.length > 1) content = cells(content, columns, box, screen);
  const press = () => {
    const event = pressEvent();
    onClick?.(event);
    if (type !== "button" && type !== "reset" && submit && !event.defaultPrevented) submit();
  };
  const node = (
    <Pressable ref={setRef as never} role={(rest.role ?? "button") as never} nativeID={id} disabled={disabled} hitSlop={hitSlop}
      onPress={press} onPressIn={onPointerEnter} onPressOut={onPointerLeave}
      className={native(cn("active:opacity-80", box, disabled && "opacity-50"))} style={style} aria-disabled={disabled || undefined} {...a11y(rest)}>
      <ControlCtx.Provider value={true}>
        <IconSizeCtx.Provider value={16}>
          <FlowCtx.Provider value={{ parent: own, align: has(text, /^text-(left|start)$/) || layout === "row" ? "start" : "center" }}>
            <TextCtx.Provider value={cn(inherited, layout === "block" && "text-center", text)}>{content}</TextCtx.Provider>
          </FlowCtx.Provider>
        </IconSizeCtx.Provider>
      </ControlCtx.Provider>
    </Pressable>
  );
  return has(box, /^fixed$/) ? <Fixed>{node}</Fixed> : node;
}

/** `<form>`: Enter and submit buttons call `onSubmit`. */
export function Form({ onSubmit, children, noValidate: _noValidate, ...props }: HtmlProps & { onSubmit?: (event: PressEvent) => void; noValidate?: boolean }) {
  return (
    <FormCtx.Provider value={() => onSubmit?.(pressEvent())}>
      <Div {...props}>{children}</Div>
    </FormCtx.Provider>
  );
}

const DetailsCtx = createContext<{ open: boolean; toggle: () => void }>({ open: false, toggle: () => undefined });

/** `<details>`: everything but the summary stays mounted, hidden until opened. */
export function Details({ open: initial, onToggle, children, ...props }: HtmlProps & { open?: boolean; onToggle?: (event: { currentTarget: { open: boolean } }) => void }) {
  const [state, setState] = useState({ from: initial, open: !!initial });
  if (state.from !== initial) setState({ from: initial, open: !!initial });
  const toggle = () => { const open = !state.open; setState({ from: initial, open }); onToggle?.({ currentTarget: { open } }); };
  const items = unfragment(children);
  const isSummary = (n: ReactNode) => isValidElement(n) && n.type === Summary;
  return (
    <Div {...props}>
      <DetailsCtx.Provider value={{ open: state.open, toggle }}>
        {items.find(isSummary)}
        <View style={state.open ? undefined : { display: "none" }}>
          <Div>{items.filter((n) => !isSummary(n))}</Div>
        </View>
      </DetailsCtx.Provider>
    </Div>
  );
}

export function Summary({ children, className, onClick, ...props }: HtmlProps) {
  const { open, toggle } = useContext(DetailsCtx);
  const classes = useClasses(className);
  const marker = !has(classes, /^(flex|inline-flex|grid|list-none)$/);
  return (
    <Button type="button" aria-expanded={open} {...props}
      className={cn(marker ? "flex flex-row items-center justify-start gap-1.5 text-left" : "text-left", className)}
      onClick={(event) => { onClick?.(event); if (!event.defaultPrevented) toggle(); }}>
      {marker ? <Text aria-hidden>{open ? "▾" : "▸"}</Text> : null}
      {children}
    </Button>
  );
}

export function Img({ src, alt, className, ...rest }: { src: any; alt?: string; className?: string; [key: `aria-${string}`]: any }) {
  const classes = useClasses(className);
  return <Image source={typeof src === "string" ? { uri: src } : src} alt={alt} className={classes} {...rest} />;
}

/** `<a>` to the outside world; in-app navigation uses `Link` from `./router`. */
export const A = inline(function A({ href, ...props }: HtmlProps & { href: string; target?: string; rel?: string }) {
  return <Span role="link" {...props} onClick={() => void Linking.openURL(href)} />;
});

export const cloneWithClass = (child: ReactElement<{ className?: string }>, className: string) => cloneElement(child, { className: cn(className, child.props.className) });
export { inline };
