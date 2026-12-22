/** The subset of `sonner` the app uses; only the topmost `<Toaster>` (app or open modal) draws. */
import { useEffect, useState, useSyncExternalStore } from "react";
import { Pressable, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

type Options = { description?: string; duration?: number; id?: string | number; action?: { label: string; onClick: () => void } };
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
    <View pointerEvents="box-none" className="absolute inset-x-4 gap-2" style={{ bottom: insets.bottom + 88 }}>
      {state.map((item) => (
        <View key={item.id} role="status" aria-live="polite" className="flex-row items-center gap-3 rounded-lg border border-border bg-background p-4 shadow-raised">
          <Pressable className="flex-1 gap-0.5" onPress={() => dismiss(item.id)}>
            <Text className="font-control text-[0.8125rem] font-medium text-foreground">{item.message}</Text>
            {!!item.description && <Text className="font-control text-[0.8125rem] text-muted-foreground">{item.description}</Text>}
          </Pressable>
          {item.action && (
            <Pressable role="button" className="h-11 items-center justify-center rounded-full bg-primary px-4" onPress={() => { item.action!.onClick(); dismiss(item.id); }}>
              <Text className="font-control text-xs font-medium text-primary-foreground">{item.action.label}</Text>
            </Pressable>
          )}
        </View>
      ))}
    </View>
  );
}
