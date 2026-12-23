import { useContext, useState, type ComponentRef, type Ref } from "react";
import { Pressable, StyleSheet, TextInput, View, type StyleProp, type TextInputProps, type TextStyle, type ViewStyle } from "react-native";
import { DateTimePickerAndroid } from "@react-native-community/datetimepicker";
import { useI18n } from "@/lib/i18n";
import { HostCtx, LabelCtx } from "@/ui/context";
import { Press, type PressProps } from "@/ui/elements";
import { focusNode, labelledBy, setTyping, useIdRef, useLabelPress } from "@/ui/focus";
import { CalendarDays, Clock } from "@/ui/icons";
import { alpha, colors, fonts, sizes, useWide } from "@/ui/theme";

export interface InputProps extends Omit<TextInputProps, "value" | "defaultValue"> {
  value?: string | number;
  defaultValue?: string | number;
  disabled?: boolean;
  /** Digits only; `decimal` also takes a decimal point. */
  number?: boolean | "decimal";
  search?: boolean;
  /** Runs on the keyboard's action key. A multi-line field without it keeps the key for line breaks. */
  onSubmit?: () => void;
  ref?: Ref<ComponentRef<typeof TextInput>>;
  "aria-invalid"?: boolean;
  "aria-describedby"?: string;
}

const text = (value: string | number | undefined) => value === undefined ? undefined : String(value);

export function Input({ value, defaultValue, disabled, number, search, onSubmit, onChangeText, multiline, id, ref, style, placeholder, "aria-label": label, ...props }: InputProps) {
  const named = useContext(LabelCtx);
  const node = useIdRef(id, ref);
  const [focused, setFocused] = useState(false);
  const roomy = useWide(768);
  const onPage = useContext(HostCtx) === "page";
  useLabelPress(id, () => focusNode(node.current));
  return (
    <TextInput
      ref={node}
      nativeID={id}
      {...(value !== undefined ? { value: text(value) } : { defaultValue: text(defaultValue) })}
      editable={!disabled}
      multiline={multiline}
      textAlignVertical={multiline ? "top" : "center"}
      onChangeText={number === "decimal" ? (typed) => onChangeText?.(typed.replace(",", ".")) : onChangeText}
      onSubmitEditing={onSubmit}
      submitBehavior={multiline ? onSubmit ? "submit" : "newline" : "blurAndSubmit"}
      keyboardType={number === "decimal" ? "decimal-pad" : number ? "number-pad" : undefined}
      role={number ? "spinbutton" : search ? "searchbox" : undefined}
      placeholder={placeholder}
      placeholderTextColor={colors.mutedForeground}
      selectionColor={colors.primary}
      cursorColor={colors.primary}
      underlineColorAndroid="transparent"
      aria-label={label ?? named ?? (id ? undefined : placeholder)}
      aria-labelledby={labelledBy(id, label ?? named)}
      style={[styles.field, multiline ? styles.multiline : styles.line, roomy && !multiline && styles.small, disabled && styles.disabled, style, focused && styles.focused]}
      {...props}
      onFocus={(event) => { setFocused(true); setTyping(onPage ? node.current : undefined); props.onFocus?.(event); }}
      onBlur={(event) => { setFocused(false); setTyping(undefined); props.onBlur?.(event); }}
    />
  );
}

interface PickerProps { value?: string; /** Empty when the user clears the field. */ onChange: (value: string) => void; disabled?: boolean; id?: string; ref?: PressProps["ref"]; style?: StyleProp<ViewStyle>; textStyle?: StyleProp<TextStyle>; "aria-label"?: string; "aria-invalid"?: boolean; "aria-describedby"?: string }

const pad = (n: number) => String(n).padStart(2, "0");

function PickerField({ mode, date, shown, format, min, max, onChange, disabled, id, ref, style, textStyle, "aria-label": label }: Omit<PickerProps, "value"> & { mode: "date" | "time"; date: Date; shown: string; format: (picked: Date) => string; min?: Date; max?: Date }) {
  const { t } = useI18n();
  const named = useContext(LabelCtx);
  const open = () => DateTimePickerAndroid.open({
    value: date, mode, is24Hour: true, minimumDate: min, maximumDate: max,
    neutralButton: { label: t("rating.clear") },
    onChange: (event, picked) => {
      if (event.type === "neutralButtonPressed") onChange("");
      else if (event.type === "set" && picked) onChange(format(picked));
    },
  });
  useLabelPress(id, open);
  const roomy = useWide(768);
  return (
    <Press id={id} ref={ref} onPress={open} disabled={disabled} aria-label={label ?? named} aria-labelledby={labelledBy(id, label ?? named)} aria-valuetext={shown}
      style={[styles.box, styles.picker, style]} textStyle={[sizes.base, roomy && styles.small, textStyle]}>
      {shown || "—"}
      {mode === "date" ? <CalendarDays /> : <Clock />}
    </Press>
  );
}

const noon = (day: string | undefined) => day ? new Date(`${day}T12:00`) : undefined;

/** Opens the platform's calendar; the value is `YYYY-MM-DD`. */
export function DateField({ value = "", min, max, ...props }: PickerProps & { min?: string; max?: string }) {
  const date = noon(value);
  return <PickerField mode="date" date={date ?? new Date()} min={noon(min)} max={noon(max)} {...props}
    shown={date ? date.toLocaleDateString(undefined, { day: "2-digit", month: "2-digit", year: "numeric" }) : ""}
    format={(d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`} />;
}

/** Opens the platform's clock; the value is `HH:MM`. */
export function TimeField({ value = "", ...props }: PickerProps) {
  return <PickerField mode="time" date={new Date(2000, 0, 1, Number(value.slice(0, 2) || 12), Number(value.slice(3, 5) || 0))} shown={value} {...props}
    format={(d) => `${pad(d.getHours())}:${pad(d.getMinutes())}`} />;
}

/** The round mark of a one-of-many choice; the row around it does the pressing through its label. */
export function Radio({ checked, onChange, disabled, id, "aria-label": label }: { checked: boolean; onChange: () => void; disabled?: boolean; id?: string; "aria-label"?: string }) {
  const named = useContext(LabelCtx);
  const press = () => { if (!disabled) onChange(); };
  useLabelPress(id, press);
  return (
    <Pressable role="radio" aria-checked={checked} aria-label={label ?? named} aria-labelledby={labelledBy(id, label ?? named)} nativeID={id} disabled={disabled} hitSlop={12} onPress={press} style={[styles.radio, checked && styles.radioOn]}>
      {checked && <View style={styles.dot} />}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  // `width` fills a column, `flexShrink` leaves room for what shares the row.
  box: { width: "100%", flexShrink: 1, borderTopLeftRadius: 8, borderTopRightRadius: 8, borderBottomWidth: 2, borderColor: colors.input, backgroundColor: colors.muted, paddingHorizontal: 12 },
  field: { width: "100%", flexShrink: 1, borderTopLeftRadius: 8, borderTopRightRadius: 8, borderBottomWidth: 2, borderColor: colors.input, backgroundColor: colors.muted, paddingHorizontal: 12, includeFontPadding: false, fontFamily: fonts.control, color: colors.foreground },
  line: { height: 44, paddingVertical: 0, fontSize: 16 },
  small: { fontSize: 13 },
  multiline: { minHeight: 80, paddingVertical: 8, fontSize: 13, lineHeight: 19.5 },
  picker: { height: 44, flexDirection: "row", alignItems: "center", justifyContent: "space-between", gap: 8 },
  focused: { borderColor: colors.primary, backgroundColor: alpha(colors.muted, 0.8) },
  disabled: { opacity: 0.5 },
  radio: { width: 20, height: 20, flexShrink: 0, alignItems: "center", justifyContent: "center", borderRadius: 10, borderWidth: 2, borderColor: colors.mutedForeground },
  radioOn: { borderColor: colors.primary },
  dot: { width: 10, height: 10, borderRadius: 5, backgroundColor: colors.primary },
});
