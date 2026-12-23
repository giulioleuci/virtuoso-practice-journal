import { useCallback, useEffect, useRef, useState } from "react";
import { AudioManager, AudioRecorder } from "react-native-audio-api";
import { onAppVisibility } from "@/ui/app";
import { PitchDetector } from "pitchy";
import { nearestNote, type TunerReading } from "@/domain/logic/tuner";

type TunerStatus = "idle" | "starting" | "listening" | "denied" | "failed";

const WINDOW = 8192;
const RATE = 44100;

export function useTuner() {
  const [status, setStatus] = useState<TunerStatus>("idle");
  const [reading, setReading] = useState<TunerReading | null>(null);
  const recorder = useRef<AudioRecorder | null>(null);
  const generation = useRef(0);
  const stop = useCallback(() => {
    generation.current += 1;
    recorder.current?.clearOnAudioReady();
    void recorder.current?.stop().catch(() => undefined);
    recorder.current = null;
    setReading(null);
    setStatus("idle");
  }, []);

  const start = useCallback(async () => {
    stop();
    const token = generation.current;
    setStatus("starting");
    try {
      const permission = await AudioManager.requestRecordingPermissions();
      if (token !== generation.current) return;
      if (permission !== "Granted") { setStatus("denied"); return; }
      const active = new AudioRecorder();
      recorder.current = active;
      const buffer = new Float32Array(WINDOW);
      const detector = PitchDetector.forFloat32Array(WINDOW);
      let lastPitch = 0;
      const ready = active.onAudioReady({ sampleRate: RATE, bufferLength: 4096, channelCount: 1 }, ({ buffer: chunk }) => {
        if (token !== generation.current) return;
        // Slide the newest samples into the analysis window.
        const samples = chunk.getChannelData(0).subarray(-WINDOW);
        buffer.copyWithin(0, samples.length);
        buffer.set(samples, WINDOW - samples.length);
        const time = Date.now();
        const rms = Math.sqrt(buffer.reduce((sum, value) => sum + value * value, 0) / buffer.length);
        const [frequency, clarity] = detector.findPitch(buffer, chunk.sampleRate);
        if (rms > 0.008 && clarity > 0.92 && frequency >= 20 && frequency <= 5000) {
          lastPitch = time;
          setReading(nearestNote(frequency));
        } else if (time - lastPitch > 450) setReading(null);
      });
      if (ready.status === "error") throw new Error(ready.message);
      active.onError(() => { if (token === generation.current) { stop(); setStatus("failed"); } });
      const started = await active.start();
      if (token !== generation.current) return;
      if (started.status === "error") throw new Error(started.message);
      setStatus("listening");
    } catch {
      if (token !== generation.current) return;
      stop();
      setStatus("failed");
    }
  }, [stop]);

  useEffect(() => {
    // Android's own microphone prompt counts as hidden: only a running recorder has something to stop.
    const unsubscribe = onAppVisibility((hidden) => { if (hidden && recorder.current) stop(); });
    return () => { unsubscribe(); stop(); };
  }, [stop]);
  return { status, reading, start, stop };
}
