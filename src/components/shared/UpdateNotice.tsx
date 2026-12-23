import { useEffect } from "react";
import { toast } from "sonner";
import { useI18n } from "@/lib/i18n";
import { isNative } from "@/lib/platform";
import { APK_URL, newerRelease } from "@/lib/updates";

const AUTO_UPDATE_CHECK = false;

/** Android app only: offers the latest GitHub release APK when it is newer than this build. */
export function UpdateNotice() {
  const { t } = useI18n();
  useEffect(() => {
    if (!AUTO_UPDATE_CHECK || !isNative()) return;
    void newerRelease().then((version) => {
      if (version) toast(t("update.available", { version }), { duration: Infinity, action: { label: t("update.download"), onClick: () => window.open(APK_URL, "_blank") } });
    });
    // check once per launch
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return null;
}
