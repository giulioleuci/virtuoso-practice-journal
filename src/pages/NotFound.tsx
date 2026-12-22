import { Link } from "@/ui/router";
import { Compass } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { Div } from "@/ui/html";

/** Unknown address: shown inside the shell so navigation stays available. */
const NotFound = () => {
  const { t } = useI18n();
  return (
    <Div className="pb-24">
      <PageHeader title={t("notFound.heading")}  />
      <EmptyState icon={Compass} title={t("notFound.body")} />
      <Div className="mt-4 flex justify-center">
        <Button asChild><Link to="/">{t("notFound.returnHome")}</Link></Button>
      </Div>
    </Div>
  );
};

export default NotFound;
