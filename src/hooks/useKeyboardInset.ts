import { useEffect, useState } from "react";
import { Keyboard } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

/** How much of the window the on-screen keyboard covers, 0 when hidden. Android measures it from above the system bar, the app is drawn below it. */
export function useKeyboardInset(): number {
  const [inset, setInset] = useState(0);
  useEffect(() => {
    const show = Keyboard.addListener("keyboardDidShow", (event) => setInset(event.endCoordinates.height));
    const hide = Keyboard.addListener("keyboardDidHide", () => setInset(0));
    return () => { show.remove(); hide.remove(); };
  }, []);
  const { bottom } = useSafeAreaInsets();
  return inset && inset + bottom;
}
