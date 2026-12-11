import { useNavigate } from "react-router-dom";

/** Back to the previous screen, or to `fallback` when the app was opened on this one. */
export function useGoBack(fallback = "/") {
  const navigate = useNavigate();
  return () => (window.history.length > 1 ? navigate(-1) : navigate(fallback));
}
