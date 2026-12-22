import { StyleSheet } from "react-native";
import { useI18n } from "@/lib/i18n";
import { Text } from "@/ui/elements";
import { colors, sizes } from "@/ui/theme";

/** Where the unsaved draft lives, or that it could not be kept. A pristine form has nothing to say; a storage failure is always reported. */
export function DraftNotice({ storageFailed, hasContent }: { storageFailed: boolean; hasContent: boolean }) {
  const { t } = useI18n();
  if (!hasContent && !storageFailed) return null;
  return <Text role={storageFailed ? "alert" : "status"} style={[styles.xs, storageFailed ? styles.destructive : styles.muted]}>{t(storageFailed ? "draft.storageFailed" : "draft.kept")}</Text>;
}

const styles = StyleSheet.create({
  xs: { ...sizes.xs, marginBottom: 20 },
  destructive: { color: colors.destructive },
  muted: { color: colors.mutedForeground },
});
