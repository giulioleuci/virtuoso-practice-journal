import { LinkTab, TabsList } from "@/components/ui/tabs";
import { useLocation } from "@/ui/router";
import { useI18n } from "@/lib/i18n";

/** Route-backed tabs for the subpages of one area. */
export function SectionTabs({ label, tabs }: { label: string; tabs: [to: string, label: string][] }) {
  const { pathname } = useLocation();
  return (
    <TabsList aria-label={label} role="navigation">
      {tabs.map(([to, text]) => <LinkTab key={to} to={to} on={pathname === to}>{text}</LinkTab>)}
    </TabsList>
  );
}

/** Section tabs of the Progress area: analysis and the session log. */
export function ProgressTabs() {
  const { t } = useI18n();
  return <SectionTabs label={t("nav.progress")} tabs={[["/analytics", t("nav.analytics")], ["/history", t("nav.history")]]} />;
}
