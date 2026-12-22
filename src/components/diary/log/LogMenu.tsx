import { useState } from "react";
import { Bookmark, MoreVertical, Trash2 } from "@/ui/icons";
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
        <DropdownMenuTrigger>
          <Button size="icon" variant="ghost" disabled={disabled} aria-label={t("common.more")}><MoreVertical /></Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end" width={288}>
          <DropdownMenuItem onPress={onLeave}><Bookmark />{t("draft.leave")}</DropdownMenuItem>
          {canDiscard && <DropdownMenuItem onPress={() => setConfirm(true)}><Trash2 />{t("draft.discard")}</DropdownMenuItem>}
        </DropdownMenuContent>
      </DropdownMenu>
      <ConfirmDialog open={confirm} onOpenChange={setConfirm} title={t("draft.discard")} description={t("draft.discardDescription")} confirmLabel={t("draft.discard")} destructive={false} onConfirm={onDiscard} />
    </>
  );
}
