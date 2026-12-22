import { type StyleProp, type ViewStyle } from "react-native";
import { Button } from "@/components/ui/button";
import { useI18n } from "@/lib/i18n";
import { SessionIcon } from "@/lib/icons";

/** Labeled shortcut to log a free session without covering the task list. */
export function SessionFAB({ style }: { style?: StyleProp<ViewStyle> }) {
  const { t } = useI18n();
  return (
    <Button to="/log" style={style}><SessionIcon />{t("diary.logSession")}</Button>
  );
}
