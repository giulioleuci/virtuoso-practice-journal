import type { Recording } from "@/domain/entities/audio";
import { db } from "@/infrastructure/dexie/db";
import { deviceAudio } from "@/infrastructure/audio/deviceAudio";

export const recordingRepository = {
  add: (recording: Omit<Recording, "id">) => db.recordings.add(recording) as Promise<number>,
  rename: async (id: number, title: string | undefined) => { await db.recordings.update(id, { title }); },
  // Metadata first: a failed audio delete leaves preserved audio, never a row that promises missing audio.
  async remove(recording: Recording) {
    if (recording.id !== undefined) await db.recordings.delete(recording.id);
    await deviceAudio.discard([recording.uid]);
  },
};
