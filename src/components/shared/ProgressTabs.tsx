import { NavLink } from "@/ui/router";
import { useI18n } from "@/lib/i18n";
import { underlineTab, underlineTabList } from "@/components/ui/tabs";
import { Nav } from "@/ui/html";

/** Route-backed tabs for the subpages of one area. */
export function SectionTabs({ label, tabs }: { label: string; tabs: [to: string, label: string][] }) {
  return (
    <Nav aria-label={label} className={underlineTabList}>
      {tabs.map(([to, text]) => (
        <NavLink
          key={to}
          to={to}
          end
          className={underlineTab}
        >
          {text}
        </NavLink>
      ))}
    </Nav>
  );
}

/** Section tabs of the Progress area: analysis and the session log. */
export function ProgressTabs() {
  const { t } = useI18n();
  return <SectionTabs label={t("nav.progress")} tabs={[["/analytics", t("nav.analytics")], ["/history", t("nav.history")]]} />;
}
