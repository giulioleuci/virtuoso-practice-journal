import { useOutletContext } from "@/ui/router";
import { useKeyboardInset } from "@/hooks/useKeyboardInset";
import { cn } from "@/lib/utils";
import { Div, type HtmlProps } from "@/ui/html";
import { useSafeAreaInsets } from "react-native-safe-area-context";

/**
 * Save/cancel bar that stays on screen. It sits where the app's other floating bars do: above the bottom navigation
 * and the Android system bar, on the system bar alone once the navigation hides (scroll, keyboard), above the
 * keyboard when it overlays the page, and beside the sidebar on wide screens. Put it inside the form: its buttons still submit it.
 */
export function FloatingActions({ children, className, fullScreen, ...props }: HtmlProps & { /** Over a screen without the bottom navigation. */ fullScreen?: boolean }) {
  // Outside the app shell there is no outlet context: assume the navigation shows.
  const outlet = useOutletContext<{ navHeight?: number } | null>() ?? {};
  const navHeight = fullScreen ? 0 : outlet.navHeight ?? 72;
  const keyboard = useKeyboardInset();
  const insets = useSafeAreaInsets();
  const bottom = keyboard > 0 ? keyboard + 8 : 12 + navHeight + insets.bottom;
  return (
    <Div
      {...props}
      style={{ bottom }}
      className={cn(
        "fixed z-60 flex items-center justify-end gap-2 rounded-lg border border-muted-foreground/40 bg-card p-2 shadow-raised min-[700px]:p-3",
        "left-2 right-2",
        "min-[700px]:left-[calc(195px+2rem)] min-[700px]:right-8 min-[1151px]:left-[calc(208px+2rem)] min-[1600px]:left-[calc(250px+2rem)]",
        className,
      )}
    >
      {children}
    </Div>
  );
}
