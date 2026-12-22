import { createContext } from "react";

/** The portal host that floating elements render into. */
export const HostCtx = createContext("root");
/** The words of the enclosing `<Label>`, naming the field inside it. */
export const LabelCtx = createContext<string | undefined>(undefined);
/** Where the control inside a `<Label>` leaves what a press on the label does. */
export const LabelPressCtx = createContext<{ current: (() => void) | null } | null>(null);
/** The page's scroller, for the screens that restore or reset their position. */
export const PageScrollCtx = createContext<{ scrollTo: (y: number) => void; offset: () => number }>({ scrollTo: () => undefined, offset: () => 0 });
