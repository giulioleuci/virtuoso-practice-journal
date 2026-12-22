import { ArrowDown, ArrowUp, Plus, Trash2 } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { ImportanceSelect } from "../ImportanceSelect";
import type { RoutineDraft } from "./useRoutineDraft";
import { P, Ul, Li, Span, Div, Label } from "@/ui/html";

/** Sheet content: the groups, in the order "today" presents them. Every action is a visible button. */
export function RoutineGroupsEditor({ d }: { d: RoutineDraft }) {
  const { t, groups } = d;
  return (
    <>
      <P className="text-xs text-muted-foreground">{t("routine.orderHint")}</P>
      {groups.length === 0 ? (
        <P className="text-xs text-muted-foreground">{t("routine.groupsHint")}</P>
      ) : (
        <Ul className="divide-y divide-border border-y border-border">
          {groups.map((g, i) => (
            <Li key={g.id} className="grid gap-2.5 py-3">
              <Input aria-label={t("routine.groupName", { n: i + 1 })} placeholder={t("routine.groupName", { n: i + 1 })} value={g.name} required maxLength={80} onChange={(e) => d.patchGroup(g.id, { name: e.target.value })} />
              <Span className="text-xs tabular-nums text-muted-foreground">{t("routine.groupCount", { count: g.pool.length })}</Span>
              <ImportanceSelect ariaLabel={`${t("importance.label")}: ${g.name}`} value={g.importance} onChange={(importance) => d.patchGroup(g.id, { importance })} />
              <Div className="flex min-h-11 items-center justify-between gap-3">
                <Label htmlFor={`combine-${g.id}`} className="min-w-0 text-sm">{t("routine.combineGroup")}</Label>
                <Switch id={`combine-${g.id}`} checked={!!g.combine} onCheckedChange={(combine) => d.patchGroup(g.id, { combine })} />
              </Div>
              <Div className="flex flex-wrap items-center gap-1">
                {/* aria-disabled, not disabled: the arrow that reaches the end keeps focus instead of dropping it to the page. */}
                <Button type="button" size="icon" variant="outline" className="h-11 w-11 aria-disabled:opacity-50" aria-disabled={i === 0} aria-label={`${t("segments.moveUp")}: ${g.name}`} onClick={() => i > 0 && d.moveGroup(g.id, -1)}><ArrowUp /></Button>
                <Button type="button" size="icon" variant="outline" className="h-11 w-11 aria-disabled:opacity-50" aria-disabled={i === groups.length - 1} aria-label={`${t("segments.moveDown")}: ${g.name}`} onClick={() => i < groups.length - 1 && d.moveGroup(g.id, 1)}><ArrowDown /></Button>
                <Button type="button" variant="ghost" className="min-h-11" disabled={!g.pool.length} onClick={() => d.patchGroup(g.id, { pool: [] })}>{t("routine.clearGroup")}</Button>
                <Button type="button" variant="ghost" className="ml-auto min-h-11 text-destructive hover:text-destructive" onClick={() => d.removeGroup(g.id)}><Trash2 />{t("studyRoutine.removeGroup")}</Button>
              </Div>
            </Li>
          ))}
        </Ul>
      )}
      <Button type="button" variant="outline" className="min-h-11" onClick={() => d.addGroup()}><Plus />{t("routine.addGroup")}</Button>
    </>
  );
}
