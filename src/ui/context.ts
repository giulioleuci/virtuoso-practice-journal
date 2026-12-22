import { createContext, useContext } from "react";
import { useWindowDimensions } from "react-native";
import { resolve, type Layout } from "./cls";

/** Text classes inherited from ancestors (CSS inheritance). */
export const TextCtx = createContext("");
/** True inside a `<Text>`: nested text inherits natively. */
export const InTextCtx = createContext(false);
/** True inside buttons and fields, which the web exempts from `font-size-adjust`. */
export const ControlCtx = createContext(false);
/** Default icon size (buttons size their icons to 16px). */
export const IconSizeCtx = createContext(24);
/** The parent's layout and text alignment. */
export const FlowCtx = createContext<{ parent: Layout; align: "start" | "center" | "end" }>({ parent: "block", align: "start" });
/** The portal host `fixed` elements render into. */
export const HostCtx = createContext("root");
export const FormCtx = createContext<(() => void) | null>(null);
/** The text of the enclosing `<label>`, naming the field inside it. */
export const LabelCtx = createContext<string | undefined>(undefined);
/** Where the control inside a `<label>` leaves what a press on the label does. */
export const LabelPressCtx = createContext<{ current: (() => void) | null } | null>(null);

export function useClasses(className: string | undefined): string {
  const { width, height } = useWindowDimensions();
  return resolve(className, width, height);
}

export const useInheritedText = () => useContext(TextCtx);

/** The page's scroller, for the screens that restore or reset their position. */
export const PageScrollCtx = createContext<{ scrollTo: (y: number) => void; offset: () => number }>({ scrollTo: () => undefined, offset: () => 0 });
