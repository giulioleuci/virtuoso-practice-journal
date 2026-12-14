import { useState } from "react";
import { Bookmark, MoreVertical, Trash2 } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";

/** The ways out that are not "save": keep the draft for later, or throw it away after a confirmation. */
export function LogMenu({ onLeave, onDiscard, canDiscard, disabled }: { onLeave: () => void; onDiscard: () => Promise<void>; canDiscard: boolean; disabled?: boolean }) {
  const { t } = useI18n();
  const [confirm, setConfirm] = useState(false);
  return (
    <>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <Button type="button" size="icon" variant="ghost" className="h-11 w-11" disabled={disabled} aria-label={t("common.more")}><MoreVertical /></Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end" className="w-[min(18rem,calc(100vw-2rem))]">
          <DropdownMenuItem onSelect={onLeave}><Bookmark className="mr-2 h-4 w-4" />{t("draft.leave")}</DropdownMenuItem>
          {canDiscard && <DropdownMenuItem onSelect={() => setConfirm(true)}><Trash2 className="mr-2 h-4 w-4" />{t("draft.discard")}</DropdownMenuItem>}
        </DropdownMenuContent>
      </DropdownMenu>
      <ConfirmDialog open={confirm} onOpenChange={setConfirm} title={t("draft.discard")} description={t("draft.discardDescription")} confirmLabel={t("draft.discard")} destructive={false} onConfirm={onDiscard} />
    </>
  );
}
