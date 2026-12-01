import { useCallback, useState } from "react";

type Command<Input> = (input: Input) => Promise<void>;

function messageOf(error: unknown) {
  return error instanceof Error ? error.message : String(error);
}

/** Presentation-only async command state. Commands are injected by each feature. */
export function useSessionSubmission<Input>(command: Command<Input>) {
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = useCallback(async (input: Input) => {
    setSubmitting(true);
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
  }, [command]);

  return { submitting, error, submit };
}
