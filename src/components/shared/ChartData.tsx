import { useState } from "react";
import { Link } from "@/ui/router";
import { useI18n } from "@/lib/i18n";
import { Details, Summary, Table, Thead, Tr, Th, Tbody, Td } from "@/ui/html";

/** A readable alternative to a chart, mounted only when requested. */
export function ChartData({ points, label, valueLabel = label }: { points: { label: string; y: number | null; href?: string }[]; label: string; valueLabel?: string }) {
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  return <Details onToggle={event => setOpen(event.currentTarget.open)}>
    <Summary className="min-h-11 cursor-pointer py-3 text-xs text-primary">{t("analysis.dataTable")}: {label}</Summary>
    {open && <Table aria-label={label} className="w-full table-fixed text-left text-xs tabular-nums">
      <Thead><Tr><Th className="py-2">{t("common.date")}</Th><Th className="py-2">{valueLabel}</Th></Tr></Thead>
      <Tbody>{points.map((point, index) => <Tr key={index} className="border-t border-border"><Td className="py-2 wrap-anywhere">{point.href ? <Link className="inline-flex min-h-11 items-center text-primary hover:underline" to={point.href}>{point.label}</Link> : point.label}</Td><Td className="py-2">{point.y ?? "—"}</Td></Tr>)}</Tbody>
    </Table>}
  </Details>;
}
