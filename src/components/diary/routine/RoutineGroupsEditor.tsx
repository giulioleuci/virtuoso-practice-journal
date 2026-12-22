import { StyleSheet, View } from "react-native";
import { ArrowDown, ArrowUp, Plus, Trash2 } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { ImportanceSelect } from "../ImportanceSelect";
import type { RoutineDraft } from "./useRoutineDraft";
import { Rows, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** Sheet content: the groups, in the order "today" presents them. Every action is a visible button. */
export function RoutineGroupsEditor({ d }: { d: RoutineDraft }) {
  const { t, groups } = d;
  return (
    <>
      <Text style={styles.xsMuted}>{t("routine.orderHint")}</Text>
      {groups.length === 0 ? (<Text style={styles.xsMuted}>{t("routine.groupsHint")}</Text>) : (<Rows style={styles.ruled} role="list">
          {groups.map((g, i) => (
            <View key={g.id} style={styles.stack} role="listitem">
              <Input aria-label={t("routine.groupName", { n: i + 1 })} placeholder={t("routine.groupName", { n: i + 1 })} value={g.name} maxLength={80} onChangeText={(value) => d.patchGroup(g.id, { name: value })} />
              <Text style={styles.numericXsMuted}>{t("routine.groupCount", { count: g.pool.length })}</Text>
              <ImportanceSelect ariaLabel={`${t("importance.label")}: ${g.name}`} value={g.importance} onChange={(importance) => d.patchGroup(g.id, { importance })} />
              <View style={styles.rowBetween}>
                <LabelRow htmlFor={`combine-${g.id}`} style={styles.box} textStyle={styles.small}>{t("routine.combineGroup")}</LabelRow>
                <Switch id={`combine-${g.id}`} checked={!!g.combine} onCheckedChange={(combine) => d.patchGroup(g.id, { combine })} />
              </View>
              <View style={styles.rowWrap}>
                {/* aria-disabled, not disabled: the arrow that reaches the end keeps focus instead of dropping it to the page. */}
                <Button size="icon" variant="outline" aria-disabled={i === 0} aria-label={`${t("segments.moveUp")}: ${g.name}`} onPress={() => i > 0 && d.moveGroup(g.id, -1)}><ArrowUp /></Button>
                <Button size="icon" variant="outline" aria-disabled={i === groups.length - 1} aria-label={`${t("segments.moveDown")}: ${g.name}`} onPress={() => i < groups.length - 1 && d.moveGroup(g.id, 1)}><ArrowDown /></Button>
                <Button variant="ghost" disabled={!g.pool.length} onPress={() => d.patchGroup(g.id, { pool: [] })}>{t("routine.clearGroup")}</Button>
                <Button variant="ghost" onPress={() => d.removeGroup(g.id)} style={styles.spaced} textStyle={styles.destructive}><Trash2 />{t("studyRoutine.removeGroup")}</Button>
              </View>
            </View>
          ))}
        </Rows>)}
      <Button variant="outline" onPress={() => d.addGroup()}><Plus />{t("routine.addGroup")}</Button>
    </>
  );
}

const styles = StyleSheet.create({
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  ruled: { borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border },
  stack: { paddingVertical: 12, gap: 10 },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
  rowBetween: { minHeight: 44, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  box: { flexShrink: 1 },
  small: { ...sizes.sm },
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", gap: 4 },
  spaced: { marginLeft: "auto" },
  destructive: { color: colors.destructive },
});
