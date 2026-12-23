import { act, renderHook } from "@testing-library/react";
import { afterEach, expect, it, vi } from "vitest";

const audio = vi.hoisted(() => ({ grant: (_: string) => {}, stop: vi.fn(async () => {}) }));
vi.mock("react-native-audio-api", () => ({
  AudioManager: { requestRecordingPermissions: () => new Promise((resolve) => { audio.grant = resolve; }) },
  AudioRecorder: class {
    onAudioReady() { return { status: "success" }; }
    onError() {}
    clearOnAudioReady() {}
    start = async () => ({ status: "success" });
    stop = audio.stop;
  },
}));
import { useTuner } from "./useTuner";

const hide = (hidden: boolean) => {
  Object.defineProperty(document, "hidden", { configurable: true, value: hidden });
  document.dispatchEvent(new Event("visibilitychange"));
};
afterEach(() => { Reflect.deleteProperty(document, "hidden"); });

it("keeps starting while the permission prompt covers the app, and stops when the app is left", async () => {
  const { result } = renderHook(() => useTuner());
  act(() => { void result.current.start(); });
  act(() => hide(true));
  await act(async () => { hide(false); audio.grant("Granted"); });
  expect(result.current.status).toBe("listening");
  act(() => hide(true));
  expect(result.current.status).toBe("idle");
  expect(audio.stop).toHaveBeenCalled();
});

it("says when the microphone was refused", async () => {
  const { result } = renderHook(() => useTuner());
  act(() => { void result.current.start(); });
  await act(async () => audio.grant("Denied"));
  expect(result.current.status).toBe("denied");
});
