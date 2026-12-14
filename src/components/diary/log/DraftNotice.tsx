import { useI18n } from "@/lib/i18n";

/** Where the unsaved draft lives, or that it could not be kept. A pristine form has nothing to say; a storage failure is always reported. */
export function DraftNotice({ storageFailed, hasContent }: { storageFailed: boolean; hasContent: boolean }) {
  const { t } = useI18n();
  if (!hasContent && !storageFailed) return null;
  return <p role={storageFailed ? "alert" : "status"} className={`mb-5 text-xs ${storageFailed ? "text-destructive" : "text-muted-foreground"}`}>{t(storageFailed ? "draft.storageFailed" : "draft.kept")}</p>;
}
