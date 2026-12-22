import { useEffect, useState } from "react";
import { Keyboard } from "react-native";

/** Height of the on-screen keyboard, 0 when hidden. The app is edge to edge, so the keyboard covers it. */
export function useKeyboardInset(): number {
  const [inset, setInset] = useState(0);
  useEffect(() => {
    const show = Keyboard.addListener("keyboardDidShow", (event) => setInset(event.endCoordinates.height));
    const hide = Keyboard.addListener("keyboardDidHide", () => setInset(0));
    return () => { show.remove(); hide.remove(); };
  }, []);
  return inset;
}
