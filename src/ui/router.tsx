/** react-router, with `Link` and `NavLink` drawn as native pressables. */
import { useLayoutEffect } from "react";
import { useLocation, useNavigate, useNavigationType, type To } from "react-router";
import { Span, type HtmlProps, type PressEvent } from "./html";
import { inline } from "./html";
import { stateful } from "./cls";

export * from "react-router";

export interface LinkProps extends HtmlProps {
  to: To;
  replace?: boolean;
  state?: unknown;
  onClick?: (event: PressEvent) => void;
}

export const Link = inline(function Link({ to, replace, state, onClick, ...props }: LinkProps) {
  const navigate = useNavigate();
  return <Span role="link" href={typeof to === "string" ? to : `${to.pathname ?? ""}${to.search ?? ""}`} {...props} onClick={(event) => { onClick?.(event); if (!event.defaultPrevented) void navigate(to, { replace, state }); }} />;
});

export function NavLink({ to, end, className, children, ...props }: Omit<LinkProps, "className" | "children"> & { end?: boolean; className?: string | ((s: { isActive: boolean }) => string); children?: LinkProps["children"] }) {
  const { pathname } = useLocation();
  const path = typeof to === "string" ? to.split("?")[0] : to.pathname ?? "";
  const isActive = end || path === "/" ? pathname === path : pathname === path || pathname.startsWith(`${path}/`);
  return <Link to={to} aria-current={isActive ? "page" : undefined} className={typeof className === "function" ? className({ isActive }) : stateful(className, isActive)} {...props}>{children}</Link>;
}

const stack: string[] = [];
/** MemoryRouter does not say whether there is a screen to go back to: keep the stack of visited entries. */
export function HistoryTracker() {
  const { key } = useLocation();
  const type = useNavigationType();
  useLayoutEffect(() => {
    if (type === "REPLACE") stack.splice(-1, 1, key);
    else if (type === "PUSH") stack.push(key);
    else {
      const at = stack.indexOf(key);
      if (at >= 0) stack.length = at + 1;
      else stack.splice(0, stack.length, key);
    }
  }, [key, type]);
  return null;
}
export const canGoBack = () => stack.length > 1;
