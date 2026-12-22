import { Children, isValidElement, useRef, type ReactNode } from "react";
import { Pressable, StyleSheet, View, type StyleProp, type TextStyle, type ViewStyle } from "react-native";
import { LabelCtx, LabelPressCtx } from "@/ui/context";
import { Slot, Text, TextStyleCtx } from "@/ui/elements";
import { pressById } from "@/ui/focus";

const words = (node: ReactNode): string =>
  Children.toArray(node).map((n) => typeof n === "string" || typeof n === "number" ? String(n) : isValidElement<{ children?: ReactNode }>(n) && (n.type === Text || n.type === View) ? words(n.props.children) : "").join("").trim();

interface LabelProps { htmlFor?: string; id?: string; style?: StyleProp<ViewStyle>; textStyle?: StyleProp<TextStyle>; children?: ReactNode }

/** Names the field it wraps, or the one with the id `htmlFor`; a press on it reaches that field. */
export function LabelRow({ children, htmlFor, id, style, textStyle }: LabelProps) {
  const control = useRef<(() => void) | null>(null);
  return (
    <LabelCtx.Provider value={words(children) || undefined}>
      <LabelPressCtx.Provider value={control}>
        {/* Not `accessible`: the control stays its own stop for a screen reader. */}
        <Pressable accessible={false} nativeID={id ?? (htmlFor && `label:${htmlFor}`)} style={style} onPress={() => { if (htmlFor) pressById(htmlFor); else control.current?.(); }}>
          <TextStyleCtx.Provider value={{ style: textStyle }}><Slot>{children}</Slot></TextStyleCtx.Provider>
        </Pressable>
      </LabelPressCtx.Provider>
    </LabelCtx.Provider>
  );
}

export const Label = ({ textStyle, ...props }: LabelProps) => <LabelRow textStyle={[styles.label, textStyle]} {...props} />;

const styles = StyleSheet.create({ label: { fontSize: 14, lineHeight: 14 * 1.25, fontWeight: "500" } });
