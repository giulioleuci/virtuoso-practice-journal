import { useWindowDimensions } from "react-native";

export function useIsMobile() {
  return useWindowDimensions().width < 768;
}
