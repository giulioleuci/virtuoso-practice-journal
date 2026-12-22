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
/** The files of the test device, by address. */
export const disk = new Map<string, unknown>();
const address = (parts: any[]) => parts.map((p) => p?.uri ?? p).join("/");
export class Directory {
  uri: string;
  constructor(...parts: unknown[]) { this.uri = address(parts); }
  get exists() { return [...disk.keys()].some((uri) => uri.startsWith(this.uri)); }
  create() { disk.set(this.uri, null); }
  delete() { for (const uri of [...disk.keys()]) if (uri.startsWith(this.uri)) disk.delete(uri); }
}
export class File {
  uri: string;
  constructor(...parts: unknown[]) { this.uri = address(parts); }
  get exists() { return disk.has(this.uri); }
  get size() { return (disk.get(this.uri) as { length: number } | undefined)?.length ?? 0; }
  create() { disk.set(this.uri, ""); }
  write(content: unknown) { disk.set(this.uri, content); }
  delete() { disk.delete(this.uri); }
  move(to: File) { disk.set(to.uri, disk.get(this.uri)); disk.delete(this.uri); this.uri = to.uri; }
  text() { return Promise.resolve(String(disk.get(this.uri))); }
}
export const printAsync = resolved;
export const printToFileAsync = () => Promise.resolve({ uri: "file:///cache/print.pdf" });
export const shareAsync = resolved, isAvailableAsync = () => Promise.resolve(true);
export const openDatabaseSync = () => ({ execSync: nothing, runSync: nothing, getAllSync: () => [], withTransactionSync: (f: () => void) => f() });
// expo-audio
export const requestRecordingPermissionsAsync = () => Promise.resolve({ granted: false });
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
/** A test that listens to the sound stubs the global `AudioContext`. */
export class AudioContext { constructor() { const Stub = (globalThis as any).AudioContext; if (Stub) return new Stub(); } currentTime = 0; destination = {}; resume = resolved; suspend = resolved; close = resolved; createOscillator() { return { frequency: { value: 0 }, connect: nothing, start: nothing, stop: nothing }; } createGain() { return { gain: { value: 1, setValueAtTime: nothing, exponentialRampToValueAtTime: nothing, linearRampToValueAtTime: nothing }, connect: nothing }; } }
export class AudioRecorder { onAudioReady() {} clearOnAudioReady() {} start() {} stop() {} }
// @react-native-community, view-shot
/** The system's date and time dialogs: `pickDate` in `controls.ts` answers the open one. */
export const picker = { answer: (_value: string) => {} };
export const DateTimePickerAndroid = { open: ({ mode, onChange }: any) => { picker.answer = (value) => value ? onChange({ type: "set" }, new Date(mode === "time" ? `2000-01-01T${value}` : `${value}T12:00`)) : onChange({ type: "neutralButtonPressed" }); } };
export const captureRef = () => Promise.resolve("data:image/png;base64,");
// react-native-safe-area-context, @rn-primitives/portal
export const useSafeAreaInsets = () => ({ top: 0, right: 0, bottom: 0, left: 0 });
export const SafeAreaProvider = pass, SafeAreaListener = pass, SafeAreaView = pass;
export const Portal = pass;
export const PortalHost = () => null;
