import { planSegmentIds } from "@/domain/logic/plan";
import { sessionContext } from "@/domain/logic/sessionContext";
import type { Session, SessionLogInput, SessionSnapshot, SessionTarget } from "@/domain/entities/session";
import type { Recording } from "@/domain/entities/audio";
import type { HelpRequest } from "@/domain/entities/helpRequest";
import { newSessionInputSchema } from "@/lib/schemas";

interface SessionWriter {
  buildSnapshot(target: SessionTarget): Promise<SessionSnapshot>;
  transaction<T>(operation: (tx: {
    createSession(session: Omit<Session, "id">): Promise<number>;
    syncTaskDone(taskId: number): Promise<void>;
    createRecording(recording: Recording): Promise<void>;
    createHelpRequest(request: Omit<HelpRequest, "id" | "resolved"> & { sessionId: number }): Promise<void>;
  }) => Promise<T>): Promise<T>;
}

export class LogSessionUseCase {
  constructor(private readonly sessions: SessionWriter, private readonly clock: () => number = Date.now) {}

  /** Saves what was studied. A target with an `id` is the task the session was opened from; without one the session is free. */
  async execute(target: SessionTarget, input: SessionLogInput): Promise<number> {
    const checked = newSessionInputSchema.safeParse({ notes: input.notes, marks: input.marks, durationMs: input.durationMs, improved: input.improved, nextFocus: input.nextFocus });
    if (!checked.success) {
      const issue = checked.error.issues[0];
      throw new Error(`Invalid session: ${issue?.path.join(".")} ${issue?.message}`);
    }
    const createdAt = this.clock();
    const helpText = input.helpText?.trim() || undefined;
    const studied = new Set(input.marks.map((m) => m.segmentId));
    const notStudied = target.id === undefined ? [] : planSegmentIds(target.plan).filter((id) => !studied.has(id));
    // Labels of planned and studied sections alike, so history survives renames and deletions.
    const snapshot = await this.sessions.buildSnapshot({ ...target, plan: [...target.plan, ...input.marks] });
    return this.sessions.transaction(async (transaction) => {
      const sessionId = await transaction.createSession({
        taskId: target.id,
        ...sessionContext(target),
        date: input.date,
        notes: input.notes?.trim() || undefined,
        durationMs: input.durationMs,
        improved: input.improved?.trim() || undefined,
        nextFocus: input.nextFocus?.trim() || undefined,
        marks: input.marks,
        notStudied: notStudied.length ? notStudied : undefined,
        snapshot,
        createdAt,
      });
      if (target.id !== undefined) await transaction.syncTaskDone(target.id);
      // Audio is already on the device; its metadata commits or rolls back with the session.
      for (const clip of input.clips ?? []) await transaction.createRecording({ ...clip, sessionId, date: input.date, createdAt });
      if (helpText) await transaction.createHelpRequest({ sessionId, taskId: target.id, itemId: target.itemId, segmentId: target.itemId === undefined ? undefined : input.helpSegmentId, question: helpText, createdAt });
      return sessionId;
    });
  }
}
