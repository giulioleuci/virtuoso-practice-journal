import type { Recording } from "./session";

export type AudioErrorCode = "denied" | "unavailable" | "unsupported" | "interrupted" | "quota";

export class AudioError extends Error {
  constructor(readonly code: AudioErrorCode) { super(`audio:${code}`); }
}

/** A clip whose audio is already stored on the device while its metadata waits for the session save. */
export type AudioDraft = Pick<Recording, "uid" | "mimeType" | "durationMs" | "segmentId" | "title">;
