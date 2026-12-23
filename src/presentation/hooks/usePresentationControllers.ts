import { useLock } from "@/hooks/useLock";
import { useCallback, useState } from "react";

type Command<Input> = (input: Input) => Promise<void>;

function messageOf(error: unknown) {
  return error instanceof Error ? error.message : String(error);
}

/** Presentation-only async command state. Commands are injected by each feature. `submit` answers undefined while another is running. */
export function useSessionSubmission<Input>(command: Command<Input>) {
  const [submitting, setSubmitting] = useLock();
  const [error, setError] = useState<string | null>(null);

  const submit = useCallback(async (input: Input) => {
    if (!setSubmitting(true)) return undefined;
    setError(null);
    try {
      await command(input);
      return true;
    } catch (error) {
      setError(messageOf(error));
      return false;
    } finally {
      setSubmitting(false);
    }
  }, [command, setSubmitting]);

  return { submitting, error, submit };
}
