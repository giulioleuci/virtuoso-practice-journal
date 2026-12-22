/** Short messages above the navigation, with an optional action; only the topmost `<Toaster>` (app or open modal) draws. */
import { useEffect, useState, useSyncExternalStore } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { colors, fonts, radius, shadows, sizes } from "./theme";

type Options = { description?: string; duration?: number; id?: string | number; action?: { label: string; onPress: () => void } };
type Item = Options & { id: string | number; message: string; kind: "plain" | "success" | "error" };

let items: Item[] = [];
let hosts: symbol[] = [];
let next = 0;
const listeners = new Set<() => void>();
const timers = new Map<string | number, ReturnType<typeof setTimeout>>();
const emit = () => listeners.forEach((l) => l());
const subscribe = (l: () => void) => { listeners.add(l); return () => { listeners.delete(l); }; };

function dismiss(id?: string | number) {
  if (id === undefined) { timers.forEach(clearTimeout); timers.clear(); items = []; }
  else { clearTimeout(timers.get(id)); timers.delete(id); items = items.filter((i) => i.id !== id); }
  emit();
}

function add(kind: Item["kind"], message: string, options: Options = {}) {
  const id = options.id ?? ++next;
  dismiss(id);
  items = [...items, { ...options, id, message, kind }].slice(-3);
  const duration = options.duration ?? 4000;
  if (Number.isFinite(duration)) timers.set(id, setTimeout(() => dismiss(id), duration));
  emit();
  return id;
}

export const toast = Object.assign((message: string, options?: Options) => add("plain", message, options), {
  success: (message: string, options?: Options) => add("success", message, options),
  error: (message: string, options?: Options) => add("error", message, options),
  dismiss,
});

export function Toaster() {
  const insets = useSafeAreaInsets();
  const state = useSyncExternalStore(subscribe, () => items, () => items);
  const top = useSyncExternalStore(subscribe, () => hosts[hosts.length - 1], () => hosts[hosts.length - 1]);
  const [self] = useState(() => Symbol("toaster"));
  useEffect(() => {
    hosts = [...hosts, self];
    emit();
    return () => { hosts = hosts.filter((h) => h !== self); emit(); };
  }, [self]);
  if (top !== self || !state.length) return null;
  return (
    <View pointerEvents="box-none" style={[styles.host, { bottom: insets.bottom + 88 }]}>
      {state.map((item) => (
        <View key={item.id} role="status" aria-live="polite" style={styles.toast}>
          <Pressable style={styles.body} onPress={() => dismiss(item.id)}>
            <Text style={styles.message}>{item.message}</Text>
            {!!item.description && <Text style={styles.description}>{item.description}</Text>}
          </Pressable>
          {item.action && (
            <Pressable role="button" style={styles.action} onPress={() => { item.action!.onPress(); dismiss(item.id); }}>
              <Text style={styles.actionText}>{item.action.label}</Text>
            </Pressable>
          )}
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  host: { position: "absolute", left: 16, right: 16, gap: 8, zIndex: 1 },
  toast: { flexDirection: "row", alignItems: "center", gap: 12, borderRadius: radius.lg, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.background, padding: 16, boxShadow: shadows.raised },
  body: { flex: 1, gap: 2 },
  message: { fontFamily: fonts.control, fontSize: 13, lineHeight: 19.5, fontWeight: "500", color: colors.foreground },
  description: { fontFamily: fonts.control, fontSize: 13, lineHeight: 19.5, color: colors.mutedForeground },
  action: { height: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.full, backgroundColor: colors.primary, paddingHorizontal: 16 },
  actionText: { fontFamily: fonts.control, ...sizes.xs, fontWeight: "500", color: colors.primaryForeground },
});
