/** `<input>`, `<textarea>`, `<select>` with their web-shaped events, on native fields and pickers. */
import { useContext, useRef, type Ref } from "react";
import { Pressable, Text as RNText, TextInput, View } from "react-native";
import { DateTimePickerAndroid } from "@react-native-community/datetimepicker";
import { Calendar, Check, Clock } from "lucide-react-native";
import { cn, native, split } from "./cls";
import { FormCtx, InTextCtx, LabelCtx, useClasses, useInheritedText } from "./context";
import { focusNode, labelledBy, useIdRef, useLabelPress } from "./focus";

export interface FieldEvent { target: any; currentTarget: any; preventDefault(): void; stopPropagation(): void; key?: string; shiftKey?: boolean; nativeEvent: { isComposing: boolean } }
const event = (target: Record<string, unknown>, key?: string): FieldEvent & { prevented: boolean } => {
  const e = { target, currentTarget: target, key, shiftKey: false, nativeEvent: { isComposing: false }, prevented: false, preventDefault: () => { e.prevented = true; }, stopPropagation: () => undefined };
  return e;
};

export interface InputProps {
  type?: string;
  value?: string | number;
  defaultValue?: string | number;
  checked?: boolean;
  onChange?: (event: any) => void;
  onBlur?: (event: any) => void;
  onFocus?: (event: any) => void;
  onKeyDown?: (event: any) => void;
  onSelect?: (event: any) => void;
  placeholder?: string;
  disabled?: boolean;
  readOnly?: boolean;
  required?: boolean;
  min?: string | number;
  max?: string | number;
  step?: string | number;
  maxLength?: number;
  rows?: number;
  autoFocus?: boolean;
  autoComplete?: string;
  inputMode?: "numeric" | "decimal" | "text" | "search" | "email";
  enterKeyHint?: "enter" | "done" | "go" | "next" | "search" | "send";
  name?: string;
  id?: string;
  className?: string;
  ref?: Ref<any>;
  "aria-label"?: string;
  "aria-invalid"?: boolean | "true" | "false";
  "aria-describedby"?: string;
  "aria-labelledby"?: string;
}

const pad = (n: number) => String(n).padStart(2, "0");

/** Date and time fields open the platform picker; the value keeps the web's `YYYY-MM-DD` / `HH:MM`. */
function PickerField({ type, value, onChange, onBlur, disabled, min, max, className, id, ref, "aria-label": label }: InputProps) {
  const named = useContext(LabelCtx);
  const setRef = useIdRef(id, ref);
  const [box, text] = split(useClasses(className));
  const raw = String(value ?? "");
  const date = type === "date"
    ? (raw ? new Date(`${raw}T12:00`) : new Date())
    : new Date(2000, 0, 1, Number(raw.slice(0, 2) || 12), Number(raw.slice(3, 5) || 0));
  const shown = !raw ? "" : type === "date" ? date.toLocaleDateString(undefined, { day: "2-digit", month: "2-digit", year: "numeric" }) : raw;
  const bound = (v?: string | number) => v ? new Date(`${v}T12:00`) : undefined;
  const open = () => DateTimePickerAndroid.open({
    value: date, mode: type as "date" | "time", is24Hour: true,
    minimumDate: type === "date" ? bound(min) : undefined, maximumDate: type === "date" ? bound(max) : undefined,
    onChange: (e, picked) => {
      if (e.type !== "set" || !picked) return;
      const next = type === "date" ? `${picked.getFullYear()}-${pad(picked.getMonth() + 1)}-${pad(picked.getDate())}` : `${pad(picked.getHours())}:${pad(picked.getMinutes())}`;
      onChange?.(event({ value: next }));
      onBlur?.(event({ value: next }));
    },
  });
  useLabelPress(id, open);
  const Icon = type === "date" ? Calendar : Clock;
  return (
    <Pressable ref={setRef as never} role="button" onPress={open} disabled={disabled} aria-label={label ?? named} aria-labelledby={labelledBy(id, label ?? named)}
      className={cn("h-11 w-full flex-row items-center justify-between gap-2 rounded-t-[8px] border-b-2 border-input bg-muted px-3", disabled && "opacity-50", box)}>
      <RNText className={cn("font-control text-base text-foreground", text)}>{shown || "—"}</RNText>
      <Icon size={16} color="#3e342f" />
    </Pressable>
  );
}

/** Radio and checkbox: the mark itself; the surrounding label row does the pressing. */
function Choice({ type, checked, onChange, disabled, className, id, "aria-label": label }: InputProps) {
  const named = useContext(LabelCtx);
  const [box] = split(useClasses(className));
  const radio = type === "radio";
  const press = () => { if (!disabled) onChange?.(event({ checked: !checked, value: "on" })); };
  useLabelPress(id, press);
  return (
    <Pressable role={radio ? "radio" : "checkbox"} aria-checked={!!checked} aria-label={label ?? named} aria-labelledby={labelledBy(id, label ?? named)} nativeID={id} disabled={disabled} hitSlop={12}
      onPress={press}
      className={cn("h-5 w-5 shrink-0 items-center justify-center border-2", radio ? "rounded-full" : "rounded-sm", checked ? "border-primary" : "border-muted-foreground", !radio && checked && "bg-primary", box.replace(/accent-\S+/g, ""))}>
      {checked ? radio ? <View className="h-2.5 w-2.5 rounded-full bg-primary" /> : <Check size={14} color="#f9f6f0" strokeWidth={3} /> : null}
    </Pressable>
  );
}

export function Input(props: InputProps) {
  const { type = "text" } = props;
  if (type === "date" || type === "time") return <PickerField {...props} />;
  if (type === "checkbox" || type === "radio") return <Choice {...props} />;
  return <Field {...props} />;
}

function Field(props: InputProps) {
  const { type = "text", value, defaultValue, onChange, onBlur, onFocus, onKeyDown, onSelect, placeholder, disabled, readOnly, maxLength, rows, autoFocus, inputMode, enterKeyHint, min, max, step, id, name, ref, className } = props;
  const submit = useContext(FormCtx);
  const named = useContext(LabelCtx);
  const inText = useContext(InTextCtx);
  const inherited = useInheritedText();
  const classes = useClasses(className);
  const current = useRef(String(value ?? defaultValue ?? ""));
  if (value !== undefined) current.current = String(value);
  const setRef = useIdRef(id, ref);
  const node = useRef<unknown>(null);
  useLabelPress(id, () => focusNode(node.current));

  const [box, text] = split(classes);
  const multiline = type === "textarea";
  const number = type === "number";
  const numeric = number || inputMode === "numeric" || inputMode === "decimal";
  const target = () => {
    const n = Number(current.current);
    const valid = !number || (current.current !== "" && Number.isFinite(n) && (min === undefined || n >= Number(min)) && (max === undefined || n <= Number(max)) && (step !== "1" && step !== 1 || Number.isInteger(n)));
    return { value: current.current, name, validity: { valid }, valueAsNumber: n };
  };
  // Enter submits, except in a multi-line field that keeps it for line breaks.
  const submits = !multiline || (!!enterKeyHint && enterKeyHint !== "enter");
  const enter = () => {
    const e = event(target(), "Enter");
    onKeyDown?.(e);
    if (!e.prevented) submit?.();
  };
  const field = (
    <TextInput
      ref={(el) => { node.current = el; setRef(el); }}
      className={native(cn("font-control text-base text-foreground", inherited, text, box, disabled && "opacity-50"))}
      placeholderTextColorClassName="accent-muted-foreground"
      selectionColorClassName="accent-primary"
      cursorColorClassName="accent-primary"
      {...(value !== undefined ? { value: String(value) } : { defaultValue: defaultValue === undefined ? undefined : String(defaultValue) })}
      onChangeText={(next) => { current.current = next; onChange?.(event(target())); }}
      onBlur={() => onBlur?.(event(target()))}
      onFocus={() => onFocus?.(event(target()))}
      onSelectionChange={onSelect ? (e) => onSelect(event({ ...target(), selectionStart: e.nativeEvent.selection.start, selectionEnd: e.nativeEvent.selection.end })) : undefined}
      onSubmitEditing={submits ? enter : undefined}
      onKeyPress={onKeyDown ? (e) => { if (e.nativeEvent.key !== "Enter") onKeyDown(event(target(), e.nativeEvent.key)); } : undefined}
      submitBehavior={!submits ? "newline" : enterKeyHint === "send" ? "submit" : "blurAndSubmit"}
      returnKeyType={enterKeyHint === "next" || enterKeyHint === "search" || enterKeyHint === "send" || enterKeyHint === "go" ? enterKeyHint : "done"}
      placeholder={placeholder}
      editable={!disabled && !readOnly}
      maxLength={maxLength}
      autoFocus={autoFocus}
      multiline={multiline}
      numberOfLines={rows}
      textAlignVertical={multiline ? "top" : "center"}
      keyboardType={numeric ? (inputMode === "decimal" || step === "any" ? "decimal-pad" : "number-pad") : type === "email" ? "email-address" : "default"}
      role={number ? "spinbutton" : type === "search" ? "searchbox" : undefined}
      aria-label={props["aria-label"] ?? named ?? (id ? undefined : placeholder)}
      aria-labelledby={labelledBy(id, props["aria-label"] ?? named)}
      nativeID={id}
      underlineColorAndroid="transparent"
    />
  );
  return inText ? <InTextCtx.Provider value={false}>{field}</InTextCtx.Provider> : field;
}

export function Textarea(props: InputProps) {
  return <Input {...props} type="textarea" />;
}
