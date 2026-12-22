import { canGoBack, useNavigate } from "@/ui/router";

/** Back to the previous screen, or to `fallback` when the app was opened on this one. */
export function useGoBack(fallback = "/") {
  const navigate = useNavigate();
  return () => (canGoBack() ? navigate(-1) : navigate(fallback));
}
