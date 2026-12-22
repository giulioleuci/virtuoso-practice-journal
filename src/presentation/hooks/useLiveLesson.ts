import { useEffect, useSyncExternalStore } from "react";
import { onEvent } from "@/ui/app";
import { LIVE_LESSON_EVENT, clearLiveLesson, readLiveLesson } from "@/lib/liveLesson";
import { useLesson, useRecurrences } from "@/presentation/hooks/useEntities";

const subscribe = (cb: () => void) => onEvent(LIVE_LESSON_EVENT, cb);

/** The path of the lesson in progress, kept in sync across screens. A lesson or teacher deleted since is dropped, never linked to. */
export function useLiveLesson() {
  const path = useSyncExternalStore(subscribe, readLiveLesson);
  const recurrences = useRecurrences();
  const params = new URLSearchParams(path?.split("?")[1]);
  const lessonId = Number(params.get("lesson")), recurrenceId = Number(params.get("recurrence"));
  const lesson = useLesson(lessonId || undefined);
  // undefined = still loading: keep the pointer until the data says otherwise.
  const stale = (!!lessonId && lesson === null)
    || (!!recurrenceId && !!recurrences && !recurrences.some((r) => r.id === recurrenceId));
  useEffect(() => { if (stale) clearLiveLesson(); }, [stale]);
  return stale ? undefined : path;
}
