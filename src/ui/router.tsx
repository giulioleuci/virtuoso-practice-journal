/** react-router's memory history with links made of React Native elements. */
import { useLayoutEffect } from "react";
import { StyleSheet, type GestureResponderEvent } from "react-native";
import { useLocation, useNavigate, useNavigationType, type To } from "react-router";
import { Press, Text, type PressProps, type TextProps } from "./elements";
import { fonts } from "./theme";

export * from "react-router";

interface Destination { to: To; replace?: boolean; state?: unknown }
const hrefOf = (to: To) => typeof to === "string" ? to : `${to.pathname ?? ""}${to.search ?? ""}`;

/** `href` is read by the tests; a native view ignores it. */
function useLink({ to, replace, state }: Destination, onPress?: ((event: GestureResponderEvent) => void) | null) {
  const navigate = useNavigate();
  return { role: "link" as const, href: hrefOf(to), onPress: (event: GestureResponderEvent) => { onPress?.(event); void navigate(to, { replace, state }); } };
}

/** A pressable area that opens another screen. */
/** Its words are in the page's own face; buttons take the smaller one of controls. */
export function Link({ to, replace, state, onPress, textStyle, ...props }: PressProps & Destination) {
  return <Press {...props} textStyle={[styles.text, textStyle]} {...useLink({ to, replace, state }, onPress)} />;
}

/** A link inside a line of text. */
export function TextLink({ to, replace, state, onPress, ...props }: TextProps & Destination) {
  return <Text {...props} {...useLink({ to, replace, state }, onPress)} />;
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

const styles = StyleSheet.create({ text: { fontFamily: fonts.sans } });
