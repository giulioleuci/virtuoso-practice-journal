import { useState, type ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { Pencil, type IconType } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { useI18n } from "@/lib/i18n";
import { Press, Slot, Text, type PressProps } from "@/ui/elements";
import { alpha, colors, radius, shared, sizes } from "@/ui/theme";

/** Row text: a small label over what is set now; without a summary the label is the main line (an action row). */
export function RowBody({ label, summary, hint }: { label: ReactNode; summary?: ReactNode; hint?: ReactNode }) {
  return (
    <View style={styles.grow}>
      <View><Slot style={summary === undefined ? styles.smallMedium : styles.xsMediumMuted}>{label}</Slot></View>
      {summary !== undefined && <View style={styles.spaced}><Slot style={styles.smallMedium}>{summary}</Slot></View>}
      {hint && <View style={styles.spaced2}><Slot style={styles.xsWarning}>{hint}</Slot></View>}
    </View>
  );
}

/** The 44px square at the end of a row; the pencil says "edit", any other icon says what the row does. */
export function RowTail({ icon: Icon = Pencil, destructive }: { icon?: IconType; destructive?: boolean }) {
  return <View aria-hidden style={[styles.panel, destructive ? styles.box : styles.box2]}><Icon size={16} color={destructive ? colors.destructive : colors.foreground} /></View>;
}

/** A tappable row: label, optional summary, and a tail icon. */
export function RowButton({ label, summary, hint, icon, destructive, style, ...props }: {
  label: ReactNode; summary?: ReactNode; hint?: ReactNode; icon?: IconType; destructive?: boolean;
} & Omit<PressProps, "children">) {
  const { t } = useI18n();
  return (
    <Press {...props} style={[styles.ruledRow, style]} textStyle={[styles.text, destructive && styles.destructive]}>
      <RowBody label={label} summary={summary} hint={hint} />
      <RowTail icon={icon} destructive={destructive} />
      {!icon && !props["aria-label"] && <Text style={shared.srOnly}>{t("common.edit")}</Text>}
    </Press>
  );
}

/** A row that holds its own control (switch, select, number) on the right instead of opening anything. */
export function SettingRow({ label, children }: { label: ReactNode; children: ReactNode }) {
  return (
    <View style={styles.ruledRowBetween}>
      <View style={styles.grow}><Slot style={styles.smallMedium}>{label}</Slot></View>
      <View><Slot>{children}</Slot></View>
    </View>
  );
}

/**
 * One row of a schedule editor and the sheet it opens. The row shows what is set now and a pencil; the sheet holds
 * the controls for that one job and edits the page's draft live, so "done" only closes it.
 */
export function EditSection({ id, label, summary, hint, title = label, description, children }: {
  id?: string;
  label: string;
  summary: ReactNode;
  /** What is still missing, shown under the summary. */
  hint?: ReactNode;
  title?: string;
  description?: ReactNode;
  children: ReactNode;
}) {
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  return (
    <>
      <RowButton id={id} label={label} summary={summary} hint={hint} onPress={() => setOpen(true)} />
      <ResponsiveSheet open={open} onOpenChange={setOpen} title={title} description={description}
        footer={<Button onPress={() => setOpen(false)} style={styles.sized}>{t("schedule.done")}</Button>}>
        {children}
      </ResponsiveSheet>
    </>
  );
}

const styles = StyleSheet.create({
  grow: { flex: 1 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs },
  spaced: { marginTop: 2 },
  spaced2: { marginTop: 4 },
  xsWarning: { color: colors.warning, ...sizes.xs },
  panel: { height: 44, width: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.md, borderWidth: 1, backgroundColor: colors.background, borderColor: colors.border },
  box: { borderColor: alpha(colors.destructive, 0.4) },
  box2: { borderColor: colors.input },
  ruledRow: { minHeight: 56, width: "100%", alignItems: "center", borderTopWidth: 1, borderColor: colors.border, paddingVertical: 12, flexDirection: "row", gap: 12 },
  text: { textAlign: "left" },
  destructive: { color: colors.destructive },
  ruledRowBetween: { minHeight: 56, width: "100%", alignItems: "center", justifyContent: "space-between", borderTopWidth: 1, borderColor: colors.border, paddingVertical: 8, flexDirection: "row", gap: 12 },
  sized: { width: "100%" },
});
