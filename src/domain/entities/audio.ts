export type AudioErrorCode = "denied" | "unavailable" | "unsupported" | "interrupted" | "quota";

export class AudioError extends Error {
  constructor(readonly code: AudioErrorCode) { super(`audio:${code}`); }
}

/** Metadata of a device-local audio clip; the audio itself lives outside every backup and is found by `uid`. */
export interface Recording {
  id?: number;
  /** Random UUID: the only link between metadata and local audio, immune to numeric id collisions on import. */
  uid: string;
  sessionId: number;
  segmentId?: number;
  date: string;
  title?: string;
  mimeType: string;
  /** Clip length for the player; never study time. */
  durationMs: number;
  createdAt: number;
}

/** A clip whose audio is already stored on the device while its metadata waits for the session save. */
export type AudioDraft = Pick<Recording, "uid" | "mimeType" | "durationMs" | "segmentId" | "title">;
