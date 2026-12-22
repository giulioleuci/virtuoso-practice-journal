import { StyleSheet, View } from "react-native";
import { Compass } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";

/** Unknown address: shown inside the shell so navigation stays available. */
const NotFound = () => {
  const { t } = useI18n();
  return (
    <View style={styles.padded}>
      <PageHeader title={t("notFound.heading")} />
      <EmptyState icon={Compass} title={t("notFound.body")} />
      <View style={styles.row}>
        <Button to="/">{t("notFound.returnHome")}</Button>
      </View>
    </View>
  );
};

export default NotFound;

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  row: { marginTop: 16, justifyContent: "center", flexDirection: "row" },
});
