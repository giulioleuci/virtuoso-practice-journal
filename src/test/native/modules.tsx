/** The Expo and community native modules, inert: a test that cares about one mocks it with `vi.mock`. */
import { createElement, Fragment, type ReactNode } from "react";

const nothing = () => undefined;
const resolved = () => Promise.resolve(undefined as any);
const pass = ({ children }: { children?: ReactNode }) => createElement(Fragment, null, children);

// expo, expo-application, expo-clipboard, expo-crypto, expo-keep-awake, expo-status-bar
export const reloadAppAsync = resolved, setStringAsync = resolved;
export const nativeApplicationVersion = "0.0.0";
export const randomUUID = () => globalThis.crypto.randomUUID();
export const activateKeepAwakeAsync = resolved, deactivateKeepAwake = resolved;
export const StatusBar = () => null;
// expo-document-picker, expo-file-system, expo-print, expo-sharing, expo-sqlite
export const getDocumentAsync = () => Promise.resolve({ canceled: true, assets: null });
export const Paths = { document: "file:///document", cache: "file:///cache" };
export class Directory { exists = false; constructor(..._: unknown[]) {} create() {} delete() {} list() { return []; } }
export class File {
  uri: string; exists = false;
  constructor(...parts: any[]) { this.uri = parts.map((p) => p?.uri ?? p).join("/"); }
  create() {} write() {} delete() {} move() {} copy() {}
  text() { return Promise.resolve(""); }
}
export const printAsync = resolved;
export const printToFileAsync = () => Promise.resolve({ uri: "file:///cache/print.pdf" });
export const shareAsync = resolved, isAvailableAsync = () => Promise.resolve(true);
export const openDatabaseSync = () => ({ execSync: nothing, runSync: nothing, getAllSync: () => [], withTransactionSync: (f: () => void) => f() });
// expo-audio
export const RecordingPresets = { HIGH_QUALITY: {} };
export const AudioModule = {
  requestRecordingPermissionsAsync: () => Promise.resolve({ granted: false }),
  AudioRecorder: class { uri: string | null = null; prepareToRecordAsync = resolved; record() {} stop = resolved; addListener() { return { remove: nothing }; } },
};
export const setAudioModeAsync = resolved;
export const useAudioPlayer = () => ({ play: nothing, pause: nothing, seekTo: resolved });
export const useAudioPlayerStatus = () => ({ playing: false, currentTime: 0, duration: 0 });
// expo-notifications
export const setNotificationHandler = nothing, setNotificationChannelAsync = resolved;
export const getPermissionsAsync = () => Promise.resolve({ granted: false, canAskAgain: true });
export const requestPermissionsAsync = getPermissionsAsync;
export const scheduleNotificationAsync = resolved, cancelScheduledNotificationAsync = resolved, cancelAllScheduledNotificationsAsync = resolved;
export const getAllScheduledNotificationsAsync = () => Promise.resolve([] as any[]);
export const AndroidImportance = { HIGH: 4, DEFAULT: 3 };
export const SchedulableTriggerInputTypes = { WEEKLY: "weekly", DATE: "date", DAILY: "daily", TIME_INTERVAL: "timeInterval" };
// react-native-audio-api
export const AudioManager = { requestRecordingPermissions: () => Promise.resolve("Denied"), setAudioSessionOptions: nothing };
export class AudioContext { currentTime = 0; destination = {}; resume = resolved; suspend = resolved; close = resolved; createOscillator() { return { frequency: { value: 0 }, connect: nothing, start: nothing, stop: nothing }; } createGain() { return { gain: { value: 1, setValueAtTime: nothing, exponentialRampToValueAtTime: nothing, linearRampToValueAtTime: nothing }, connect: nothing }; } }
export class AudioRecorder { onAudioReady() {} clearOnAudioReady() {} start() {} stop() {} }
// @react-native-community, view-shot
export const DateTimePickerAndroid = { open: nothing };
export const captureRef = () => Promise.resolve("data:image/png;base64,");
export default function Slider({ value, minimumValue, maximumValue, step, disabled, onValueChange, accessibilityLabel, "aria-valuetext": text }: any) {
  return <input type="range" value={value} min={minimumValue} max={maximumValue} step={step} disabled={disabled} aria-label={accessibilityLabel} aria-valuetext={text} onChange={(e) => onValueChange?.(Number(e.target.value))} />;
}
// react-native-safe-area-context, @rn-primitives/portal, uniwind
export const useSafeAreaInsets = () => ({ top: 0, right: 0, bottom: 0, left: 0 });
export const SafeAreaProvider = pass, SafeAreaListener = pass, SafeAreaView = pass;
export const Portal = pass;
export const PortalHost = () => null;
export const Uniwind = { updateInsets: nothing, setTheme: nothing };
export const useResolveClassNames = (_: string) => ({} as Record<string, any>);
