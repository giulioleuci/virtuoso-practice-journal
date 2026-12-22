import { AudioModule, RecordingPresets, requestRecordingPermissionsAsync, setAudioModeAsync } from "expo-audio";
import { Directory, File, Paths } from "expo-file-system";
import { AudioError, type AudioDraft } from "@/domain/entities/audio";

/** Clips are files of their own, so backup export, import and data wipes of the app tables never see them. */
const folder = () => new Directory(Paths.document, "clips");
const clip = (uid: string) => new File(folder(), `${uid}.m4a`);

let recorder: InstanceType<typeof AudioModule.AudioRecorder> | null = null;
let startedAt = 0;

export const deviceAudio = {
  async start(onInterrupt: () => void) {
    const permission = await requestRecordingPermissionsAsync();
    if (!permission.granted) throw new AudioError("denied");
    try {
      await setAudioModeAsync({ allowsRecording: true, playsInSilentMode: true });
      const active = new AudioModule.AudioRecorder({});
      await active.prepareToRecordAsync(RecordingPresets.HIGH_QUALITY);
      active.addListener("recordingStatusUpdate", (status) => { if (status.hasError) onInterrupt(); });
      active.record();
      recorder = active;
      startedAt = Date.now();
    } catch {
      throw new AudioError("unavailable");
    }
  },
  async stop(): Promise<AudioDraft> {
    const active = recorder;
    if (!active) throw new AudioError("unavailable");
    recorder = null;
    const durationMs = Date.now() - startedAt;
    try { await active.stop(); } catch { throw new AudioError("interrupted"); }
    finally { void setAudioModeAsync({ allowsRecording: false }).catch(() => undefined); }
    const take = active.uri ? new File(active.uri) : undefined;
    if (!take?.exists || !take.size) throw new AudioError("interrupted");
    const uid = crypto.randomUUID();
    try {
      folder().create({ intermediates: true, idempotent: true });
      await take.move(clip(uid));
    } catch { throw new AudioError("quota"); }
    return { uid, mimeType: "audio/mp4", durationMs };
  },
  async url(uid: string) { return clip(uid).exists ? clip(uid).uri : null; },
  async store(uid: string, bytes: Uint8Array) {
    folder().create({ intermediates: true, idempotent: true });
    clip(uid).create({ overwrite: true });
    clip(uid).write(bytes);
  },
  async available(uids: string[]) { return new Set(uids.filter((uid) => clip(uid).exists)); },
  async discard(uids: string[]) { for (const uid of uids) if (clip(uid).exists) clip(uid).delete(); },
  async wipe() { if (folder().exists) folder().delete(); },
};
