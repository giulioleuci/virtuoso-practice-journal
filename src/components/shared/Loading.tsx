import { useI18n } from "@/lib/i18n";
import { Ul, Li, Div } from "@/ui/html";

/** Reusable skeleton loaders: the page structure stays put while data arrives. */
export function ListSkeleton() {
  const { t } = useI18n();
  return (
    <Ul className="space-y-2" aria-busy="true" aria-label={t("common.loading")}>
      {Array.from({ length: 4 }).map((_, i) => (
        <Li key={i} className="paper-skeleton h-20" />
      ))}
    </Ul>
  );
}

export function PageSkeleton() {
  const { t } = useI18n();
  return (
    <Div role="status" aria-label={t("common.loading")} aria-busy="true" className="space-y-4">
      <Div className="paper-skeleton h-24" />
      <ListSkeleton />
    </Div>
  );
}
