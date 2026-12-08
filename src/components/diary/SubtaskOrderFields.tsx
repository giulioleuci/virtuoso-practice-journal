import { ArrowDown, ArrowUp } from "lucide-react";
import { SUBTASK_ORDERS, type SubtaskOrder } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { nativeSelect } from "./WhenFields";

export const subtaskOrderLabel = {
  library: "tasks.subtaskOrderLibrary", furthest: "tasks.subtaskOrderFurthest", alphabetical: "tasks.subtaskOrderAlphabetical", custom: "tasks.subtaskOrderCustom",
} as const satisfies Record<SubtaskOrder, string>;

export function SubtaskOrderSelect({ value, onChange }: { value: SubtaskOrder; onChange: (order: SubtaskOrder) => void }) {
  const { t } = useI18n();
  return (
    <label className="grid gap-1.5 text-xs font-medium">
      {t("tasks.subtaskOrder")}
      <select className={nativeSelect} value={value} onChange={e => onChange(SUBTASK_ORDERS.find(order => order === e.target.value) ?? "library")}>
        {SUBTASK_ORDERS.map(order => <option key={order} value={order}>{t(subtaskOrderLabel[order])}</option>)}
      </select>
    </label>
  );
}

export function SubtaskMoveButtons({ label, index, count, onMove }: { label: string; index: number; count: number; onMove: (index: number) => void }) {
  const { t } = useI18n();
  return (
    <div className="flex shrink-0">
      <Button type="button" variant="ghost" size="icon" className="h-11 w-11 aria-disabled:opacity-50" aria-disabled={index === 0} aria-label={`${t("segments.moveUp")}: ${label}`} onClick={() => index > 0 && onMove(index - 1)}><ArrowUp /></Button>
      <Button type="button" variant="ghost" size="icon" className="h-11 w-11 aria-disabled:opacity-50" aria-disabled={index === count - 1} aria-label={`${t("segments.moveDown")}: ${label}`} onClick={() => index < count - 1 && onMove(index + 1)}><ArrowDown /></Button>
    </div>
  );
}
