import { ArrowDown, ArrowUp } from "@/ui/icons";
import { SUBTASK_ORDERS, type SubtaskOrder } from "@/domain/entities/task";
import { subtaskOrderLabel } from "@/lib/constants";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { nativeSelect } from "./WhenFields";
import { Label, Div } from "@/ui/html";
import { NativeSelect, Option } from "@/components/ui/select";

export function SubtaskOrderSelect({ value, onChange }: { value: SubtaskOrder; onChange: (order: SubtaskOrder) => void }) {
  const { t } = useI18n();
  return (
    <Label className="grid gap-1.5 text-xs font-medium">
      {t("tasks.subtaskOrder")}
      <NativeSelect className={nativeSelect} value={value} onChange={e => onChange(SUBTASK_ORDERS.find(order => order === e.target.value) ?? "library")}>
        {SUBTASK_ORDERS.map(order => <Option key={order} value={order}>{t(subtaskOrderLabel[order])}</Option>)}
      </NativeSelect>
    </Label>
  );
}

export function SubtaskMoveButtons({ label, index, count, onMove }: { label: string; index: number; count: number; onMove: (index: number) => void }) {
  const { t } = useI18n();
  return (
    <Div className="flex shrink-0">
      <Button type="button" variant="ghost" size="icon" className="h-11 w-11 aria-disabled:opacity-50" aria-disabled={index === 0} aria-label={`${t("segments.moveUp")}: ${label}`} onClick={() => index > 0 && onMove(index - 1)}><ArrowUp /></Button>
      <Button type="button" variant="ghost" size="icon" className="h-11 w-11 aria-disabled:opacity-50" aria-disabled={index === count - 1} aria-label={`${t("segments.moveDown")}: ${label}`} onClick={() => index < count - 1 && onMove(index + 1)}><ArrowDown /></Button>
    </Div>
  );
}
