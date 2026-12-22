/** App foreground/background and a tiny in-app event bus: what `document.visibilitychange` and `window` events did. */
import { Alert, AppState } from "react-native";

export const appHidden = () => AppState.currentState === "background";

export function onAppVisibility(listener: (hidden: boolean) => void): () => void {
  const subscription = AppState.addEventListener("change", (state) => listener(state === "background"));
  return () => subscription.remove();
}

const listeners = new Map<string, Set<(detail?: string) => void>>();

export function onEvent(name: string, listener: (detail?: string) => void): () => void {
  const set = listeners.get(name) ?? new Set();
  listeners.set(name, set.add(listener));
  return () => { set.delete(listener); };
}

export const emit = (name: string, detail?: string) => listeners.get(name)?.forEach((listener) => listener(detail));

/** `window.confirm`: resolves true when the user accepts. */
export const confirm = (message: string, cancel: string) => new Promise<boolean>((resolve) => {
  Alert.alert("Virtuoso", message, [{ text: cancel, style: "cancel", onPress: () => resolve(false) }, { text: "OK", onPress: () => resolve(true) }], { cancelable: true, onDismiss: () => resolve(false) });
});
