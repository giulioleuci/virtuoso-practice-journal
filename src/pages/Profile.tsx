import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { confirm } from "@/ui/app";
import { reloadAppAsync } from "expo";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { Link } from "@/ui/router";
import { profileService } from "@/lib/services";
import { applicationCommands } from "@/lib/applicationCommands";
import { ensureNotificationPermission } from "@/lib/platform";
import { DEFAULT_ALERT_TIME, DEFAULT_MISSED_AFTER } from "@/lib/domain/taskAlerts";
import { getDefaultWeekStartsOn } from "@/lib/date";
import { useI18n, SUPPORTED_LANGS } from "@/lib/i18n";
import { useProfile } from "@/presentation/hooks/useEntities";
import { SkipLevelsFields } from "@/components/diary/SkipLevelsFields";
import { DEFAULT_SKIP_LEVELS, DEFAULT_SKIP_RUN_DAYS, DEFAULT_SKIP_WINDOW } from "@/domain/logic/skipAlert";
import { useSessionSubmission } from "@/presentation/hooks/usePresentationControllers";
import { REMINDER_PRESETS, getReminderBodies, type ReminderPreset } from "@/lib/reminderPresets";
import { Button } from "@/components/ui/button";
import { DateField, Input, TimeField } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { toast } from "@/ui/toast";
import { Download, Upload, Trash2, BookMarked, Info, FileSpreadsheet, ChevronRight } from "@/ui/icons";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter } from "@/components/ui/dialog";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { EditSection, RowBody, RowButton, RowTail, SettingRow } from "@/components/schedule/EditSection";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { AudioNotice } from "@/components/diary/Recorder";
import { Grid, Press, Slot, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes, useWide } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

const APP_VERSION = "0.3alpha";

export default function Profile() {
  const wide = useWide();
  const { t, lang, setLang } = useI18n();
  const profile = useProfile();
  const [csvFrom, setCsvFrom] = useState("");
  const [csvTo, setCsvTo] = useState("");
  const [confirmText, setConfirmText] = useState("");
  const [confirming, setConfirming] = useState(false);
  const [editingName, setEditingName] = useState(false);
  const [nameDraft, setNameDraft] = useState("");
  const [aboutOpen, setAboutOpen] = useState(false);
  const [sampleOpen, setSampleOpen] = useState(false);
  const [seeding, setSeeding] = useState(false);
  const [importOpen, setImportOpen] = useState(false);
  const [wiping, setWiping] = useState(false);
  const [backupBusy, setBackupBusy] = useState(false);
  const { submit: saveProfile, submitting: saving, error: saveError } = useSessionSubmission(profileService.update);

  const runSeed = async (set: "full" | "guitar") => {
    if (seeding || !(await confirm(t("profile.sampleDataWarning"), t("common.cancel")))) return;
    setSeeding(true);
    try {
      if (set === "full") {
        const { seedSampleData } = await import("@/lib/sampleData");
        await seedSampleData();
      } else {
        const { seedGuitarSampleData } = await import("@/lib/sampleDataGuitar");
        await seedGuitarSampleData();
      }
      setSampleOpen(false);
      toast.success(t("toast.sampleDataCreated"));
      setTimeout(() => void reloadAppAsync(), 400);
    } catch {
      setSeeding(false);
      toast.error(t("profile.sampleFailed"));
    }
  };
  if (!profile) return <View style={styles.panel} />;

  const update = async (patch: Partial<typeof profile>) => {
    const saved = await saveProfile(patch);
    if (saved === false) toast.error(t("errors.couldNotSave"));
    return saved;
  };

  const saveName = async () => {
    if (saving) return;
    if (await update({ name: nameDraft.trim() })) {
      setEditingName(false); toast.success(t("toast.nameSaved"));
    }
  };

  const onExport = async () => {
    setBackupBusy(true);
    try {
      await applicationCommands.backups.export.execute();
      toast.success(t("toast.exported"));
    } catch (error) {
      toast.error((error as Error).message || t("errors.couldNotSave"));
    } finally { setBackupBusy(false); }
  };

  const onExportCsv = async () => {
    try {
      await applicationCommands.backups.csv(csvFrom || undefined, csvTo || undefined);
      toast.success(t("toast.csvExported"));
    } catch (error) {
      toast.error((error as Error).message || t("errors.couldNotSave"));
    }
  };

  const onImport = async () => {
    if (backupBusy) return;
    setBackupBusy(true);
    try {
      const summary = await applicationCommands.backups.import.execute();
      setImportOpen(false);
      if (summary) toast.success(summary.recordings ? t("toast.importedClips", { available: summary.available, missing: summary.recordings - summary.available }) : t("toast.imported"));
    } catch {
      setImportOpen(false);
      toast.error(t("errors.invalidFile"));
    } finally { setBackupBusy(false); }
  };

  const remindersOn = profile.reminderEnabled !== false;
  const freq = profile.reminderFreq ?? "daily";
  const preset = (profile.reminderPreset ?? "gentle") as ReminderPreset;
  const alertDays = profile.recurringAlertDays?.length ? profile.recurringAlertDays : [0, 1, 2, 3, 4, 5, 6];
  const section = (id: string, title: string, children: React.ReactNode, destructive = false) => (
    <View id={`settings-${id}`} style={styles.spaced}>
      <SectionHeader title={title} color={destructive ? colors.destructive : undefined} />
      <View style={styles.bordered}><Slot>{children}</Slot></View>
    </View>
  );

  return (
    <View style={styles.column}>
      <PageHeader title={t("nav.settings")} />
      {saveError && !editingName && <Text role="alert" style={styles.smallDestructive}>{t("errors.couldNotSave")}</Text>}

      <Dialog open={editingName} onOpenChange={value => { if (!saving) setEditingName(value); }}>
        <DialogContent aria-describedby={undefined}>
          <DialogHeader>
            <DialogTitle>{t("profile.editName")}</DialogTitle>
          </DialogHeader>
          <Input
            autoFocus
            aria-label={t("common.name")}
            maxLength={100}
            disabled={saving}
            value={nameDraft}
            placeholder={t("onb.name.ph")} onChangeText={setNameDraft} onSubmit={() => void saveName()} />
          {saveError && <Text role="alert" style={styles.smallDestructive2}>{t("errors.couldNotSave")}</Text>}
          <DialogFooter>
            <Button disabled={saving} variant="ghost" onPress={() => setEditingName(false)}>{t("common.cancel")}</Button>
            <Button disabled={saving} onPress={() => void saveName()}>{t("common.save")}</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {section("preferences", t("settings.preferences"), <>
        <RowButton label={t("common.name")}
          summary={profile.name || <Text style={styles.muted}>{t("common.unnamed")}</Text>}
          onPress={() => { setNameDraft(profile.name ?? ""); setEditingName(true); }} />
        <SettingRow label={t("onb.lang")}>
          <Select value={lang} onValueChange={async (value) => {
            const v = value as typeof lang;
            if (await update({ lang: v })) setLang(v);
          }}><SelectTrigger aria-label={t("onb.lang")} style={styles.sized}><SelectValue /></SelectTrigger><SelectContent>
            {SUPPORTED_LANGS.map((l) => <SelectItem key={l.code} value={String(l.code)}>{l.label}</SelectItem>)}
          </SelectContent></Select>
        </SettingRow>
        <SettingRow label={t("profile.reminderEnabled")}>
          <Switch
            aria-label={t("profile.reminderEnabled")}
            checked={remindersOn}
            onCheckedChange={async (v) => {
              if (v && !(await ensureNotificationPermission())) {
                toast.error(t("profile.reminderPermissionDenied"));
                return;
              }
              await update({ reminderEnabled: v });
            }} />
        </SettingRow>
        {remindersOn && (<EditSection label={t("profile.reminder")} title={t("profile.reminderEnabled")} summary={<Text style={styles.numeric}>{profile.reminderTime} · {t(`onb.freq.${freq}`)}</Text>}>
            <LabelRow style={styles.rowBetween} textStyle={styles.smallMedium}>
              {t("profile.reminder")}
              <TimeField aria-label={t("profile.reminder")} value={profile.reminderTime} onChange={(value) => { if (value) void update({ reminderTime: value }); }} />
            </LabelRow>
            <Grid columns={wide ? 3 : 2} gap={6}>
              {(["daily", "weekdays", "custom"] as const).map((f) => (
                <Press key={f} aria-pressed={freq === f} style={[styles.choice, freq === f && styles.chosen]} textStyle={[styles.chip, freq === f && styles.chosenText]}
                  onPress={() => update({ reminderFreq: f, reminderDays: f === "custom" ? (profile.reminderDays?.length ? profile.reminderDays : [1, 2, 3, 4, 5]) : f === "weekdays" ? [1, 2, 3, 4, 5] : [0, 1, 2, 3, 4, 5, 6] })}>
                  {t(`onb.freq.${f}`)}
                </Press>
              ))}
            </Grid>
            {freq === "custom" && (
              <View style={styles.rowWrap}>
                {[0, 1, 2, 3, 4, 5, 6].map((i) => {
                  const sel = profile.reminderDays?.includes(i) ?? false;
                  return (
                    <Press key={i} style={[styles.day, sel && styles.chosen]} textStyle={[styles.chip, sel && styles.chosenText]} aria-label={t(`weekday.${i}`)} aria-pressed={sel}
                      onPress={() => { const cur = profile.reminderDays ?? []; update({ reminderDays: sel ? cur.filter((d) => d !== i) : [...cur, i].sort() }); }}>
                      {t(`weekday.${i}`).slice(0, 1)}
                    </Press>
                  );
                })}
              </View>
            )}
            <View style={styles.ruledStack}>
              <Text style={styles.smallMedium}>{t("profile.reminderMessages")}</Text>
              <Grid columns={wide ? 3 : 2} gap={6}>
                {([...REMINDER_PRESETS, "custom"] as ReminderPreset[]).map((p) => (
                  <Press key={p} aria-pressed={preset === p} style={[styles.choice, preset === p && styles.chosen]} textStyle={[styles.chip, preset === p && styles.chosenText]} onPress={() => update({ reminderPreset: p })}>
                    {t(`profile.reminderPresets.${p}.label`)}
                  </Press>
                ))}
              </Grid>
              {preset === "custom" ? (<View style={styles.stack}>
                  <Input aria-label={t("profile.reminderCustomTitle.ph")} value={profile.reminderCustomTitle ?? ""} placeholder={t("profile.reminderCustomTitle.ph")} onChangeText={(value) => update({ reminderCustomTitle: value })} />
                  <Input aria-label={t("profile.reminderCustomBody.ph")} value={profile.reminderCustomBody ?? ""} placeholder={t("profile.reminderCustomBody.ph")} onChangeText={(value) => update({ reminderCustomBody: value })} />
                </View>) : (<Text style={styles.xsMuted}>{getReminderBodies(lang, preset as Exclude<ReminderPreset, "custom">)[0] ?? ""}</Text>)}
              <LabelRow style={styles.rowBetween2} textStyle={styles.small}>
                {t("profile.reminderIncludeContext")}
                <Switch aria-label={t("profile.reminderIncludeContext")} checked={profile.reminderIncludeContext ?? false} onCheckedChange={(v) => update({ reminderIncludeContext: v })} />
              </LabelRow>
            </View>
          </EditSection>)}
        <EditSection label={t("alerts.title")}
          summary={[profile.recurringAlertEnabled && t("alerts.recurringEnabled"), profile.missedAlertEnabled && t("alerts.missedEnabled")].filter(Boolean).join(" · ") || "—"}>
          <LabelRow style={styles.rowBetween} textStyle={styles.small}>
            {t("alerts.recurringEnabled")}
            <Switch aria-label={t("alerts.recurringEnabled")} checked={profile.recurringAlertEnabled === true} onCheckedChange={(v) => update({ recurringAlertEnabled: v })} />
          </LabelRow>
          {profile.recurringAlertEnabled === true && (
            <View style={styles.rowWrap}>
              {[0, 1, 2, 3, 4, 5, 6].map((i) => {
                const sel = alertDays.includes(i);
                return (
                  <Press key={i} aria-label={t(`weekday.${i}`)} aria-pressed={sel} style={[styles.day, sel && styles.chosen]} textStyle={[styles.chip, sel && styles.chosenText]}
                    // The last selected day stays on: an empty list would mean every day.
                    onPress={() => { const next = sel ? alertDays.filter((d) => d !== i) : [...alertDays, i].sort(); if (next.length) void update({ recurringAlertDays: next }); }}>
                    {t(`weekday.${i}`).slice(0, 1)}
                  </Press>
                );
              })}
            </View>
          )}
          <LabelRow style={styles.rowBetween} textStyle={styles.small}>
            {t("alerts.missedEnabled")}
            <Switch aria-label={t("alerts.missedEnabled")} checked={profile.missedAlertEnabled === true} onCheckedChange={(v) => update({ missedAlertEnabled: v })} />
          </LabelRow>
          {profile.missedAlertEnabled === true && (
            <LabelRow style={styles.rowBetween} textStyle={styles.small}>
              {t("alerts.missedAfter")}
              <NumberField label={t("alerts.missedAfter")} min={1} max={30} value={profile.missedAlertAfter ?? DEFAULT_MISSED_AFTER} onCommit={(v) => update({ missedAlertAfter: v })} />
            </LabelRow>
          )}
          {(profile.recurringAlertEnabled === true || profile.missedAlertEnabled === true) && (
            <LabelRow style={styles.rowBetween} textStyle={styles.small}>
              {t("alerts.time")}
              <TimeField aria-label={t("alerts.time")} value={profile.alertTime ?? DEFAULT_ALERT_TIME} onChange={(value) => { if (value) void update({ alertTime: value }); }} />
            </LabelRow>
          )}
        </EditSection>
      </>)}

      {section("practice", t("profile.settings"), <>
        <Link to="/rhythms" style={styles.ruledRow} textStyle={styles.text}>
          <RowBody label={t("rhythms.open")} summary={t("rhythms.openHint")} />
          <RowTail icon={ChevronRight} />
        </Link>
        <SettingRow label={t("profile.lateRecovery")}>
          <NumberField label={t("profile.lateRecovery")} min={0} max={14} value={profile.lateRecoveryDays} onCommit={(v) => update({ lateRecoveryDays: v })} />
        </SettingRow>
        <SettingRow label={t("profile.carryover")}>
          <NumberField label={t("profile.carryover")} min={0} max={14} value={profile.carryoverDays ?? 2} onCommit={(v) => update({ carryoverDays: v })} />
        </SettingRow>
        <EditSection label={t("skip.title")} summary={<Text style={styles.numeric}>{(profile.skipLevels ?? DEFAULT_SKIP_LEVELS).join(" · ")}</Text>}>
          <SkipLevelsFields value={{ skipLevels: profile.skipLevels ?? DEFAULT_SKIP_LEVELS, skipWindow: profile.skipWindow ?? DEFAULT_SKIP_WINDOW, skipRunDays: profile.skipRunDays ?? DEFAULT_SKIP_RUN_DAYS }} onChange={(value) => void update(value)} fallback={{ skipLevels: DEFAULT_SKIP_LEVELS, skipWindow: DEFAULT_SKIP_WINDOW, skipRunDays: DEFAULT_SKIP_RUN_DAYS }} />
        </EditSection>
        <SettingRow label={t("profile.weekStartsOn")}>
          <Select value={String(profile.weekStartsOn ?? getDefaultWeekStartsOn(lang) ?? "")} onValueChange={(value) => update({ weekStartsOn: Number(value) })}><SelectTrigger aria-label={t("profile.weekStartsOn")} style={styles.sized}><SelectValue /></SelectTrigger><SelectContent>
            {[0, 1, 2, 3, 4, 5, 6].map((i) => <SelectItem key={i} value={String(i)}>{t(`weekday.${i}`)}</SelectItem>)}
          </SelectContent></Select>
        </SettingRow>
        <SettingRow label={t("profile.countIn")}>
          <Select value={String(profile.metronomeCountIn ?? 1)} onValueChange={(value) => update({ metronomeCountIn: Number(value) })}><SelectTrigger aria-label={t("profile.countIn")} style={styles.sized}><SelectValue /></SelectTrigger><SelectContent>
            {[0, 1, 2].map((n) => <SelectItem key={n} value={String(n)}>{n ? t("profile.countInBars", { count: n }) : t("profile.countInOff")}</SelectItem>)}
          </SelectContent></Select>
        </SettingRow>
        {([
          ["profile.graceDay", profile.graceDay, (v: boolean) => ({ graceDay: v })],
          ["profile.groupByPhase", profile.groupByPhase, (v: boolean) => ({ groupByPhase: v })],
          ["profile.hideHeroQuote", profile.hideHeroQuote === true, (v: boolean) => ({ hideHeroQuote: v })],
          ["practice.subdivisionPulse", profile.metronomeSubdivisionPulse === true, (v: boolean) => ({ metronomeSubdivisionPulse: v })],
          ["practice.subdivisionClicks", profile.metronomeSubdivisionClicks === true, (v: boolean) => ({ metronomeSubdivisionClicks: v })],
          ["profile.showSummary", profile.hideSessionSummary !== true, (v: boolean) => ({ hideSessionSummary: !v })],
          ["profile.structuredTechnique", profile.structuredTechnique === true, (v: boolean) => ({ structuredTechnique: v })],
        ] as const).map(([key, on, patch]) => (
          <SettingRow key={key} label={t(key)}><Switch aria-label={t(key)} checked={on} onCheckedChange={(v) => update(patch(v))} /></SettingRow>
        ))}
      </>)}

      {section("data", t("profile.data"), <>
        <RowButton label={t("profile.exportData")} icon={Download} disabled={backupBusy} onPress={onExport} />
        <RowButton label={t("profile.import")} icon={Upload} disabled={backupBusy} onPress={() => setImportOpen(true)} />
        <EditSection label={t("profile.exportCsv")} summary={<Text style={styles.numeric}>{csvFrom || "…"} – {csvTo || "…"}</Text>}>
          <Grid columns={2} gap={8}>
            <LabelRow style={styles.stack2} textStyle={styles.xsMedium}>{t("profile.csvFrom")}<DateField value={csvFrom} max={csvTo || undefined} onChange={setCsvFrom} /></LabelRow>
            <LabelRow style={styles.stack2} textStyle={styles.xsMedium}>{t("profile.csvTo")}<DateField value={csvTo} min={csvFrom || undefined} onChange={setCsvTo} /></LabelRow>
          </Grid>
          <Text style={styles.xsMuted2}>{t("profile.csvHint")}</Text>
          <Button variant="outline" onPress={() => void onExportCsv()} style={styles.sized3}><FileSpreadsheet />{t("profile.exportCsv")}</Button>
        </EditSection>
        <View style={styles.ruled}><AudioNotice /></View>
      </>)}

      {section("advanced", t("profile.dev"), (
        <RowButton label={t("profile.createSampleData")} hint={undefined} summary={t("profile.devDesc")} icon={BookMarked} onPress={() => setSampleOpen(true)} />
      ))}

      {section("danger", t("profile.wipe"), (
        <RowButton label={t("profile.wipe")} icon={Trash2} destructive onPress={() => setConfirming(true)} />
      ), true)}

      <Press onPress={() => setAboutOpen(true)} style={styles.row} textStyle={styles.xsMuted2}>
        <Info size={14} />{t("profile.about")}
      </Press>

      <ResponsiveSheet open={confirming} onOpenChange={(open) => { if (!wiping) { setConfirming(open); if (!open) setConfirmText(""); } }}
        title={t("profile.wipe")} description={t("profile.wipeAudio")}
        footer={<View style={styles.row2}>
          <Button variant="ghost" disabled={wiping} onPress={() => { setConfirming(false); setConfirmText(""); }} style={styles.grow}>{t("common.cancel")}</Button>
          <Button variant="destructive" disabled={confirmText !== "DELETE" || wiping}
            onPress={async () => {
              if (wiping) return;
              setWiping(true);
              try { await applicationCommands.backups.wipe(); void reloadAppAsync(); }
              catch { toast.error(t("errors.couldNotSave")); }
              finally { setWiping(false); }
            }} style={styles.grow}>
            {t("common.confirm")}
          </Button>
        </View>}>
        <View>
          {(() => {
            const [pre, post] = t("profile.typeDelete").split("DELETE");
            return <><Text style={styles.smallMuted}>{pre}</Text><Text style={styles.numericSmallMuted}>DELETE</Text><Text style={styles.smallMuted}>{post}</Text></>;
          })()}
        </View>
        <Input aria-label={t("profile.typeDelete")} value={confirmText} onChangeText={setConfirmText} />
      </ResponsiveSheet>

      <Dialog open={sampleOpen} onOpenChange={value => { if (!seeding) setSampleOpen(value); }}>
        <DialogContent style={wide && styles.columnWide}>
          <DialogHeader>
            <DialogTitle style={styles.serifDisplay}>{t("profile.sampleDataChoose")}</DialogTitle>
          </DialogHeader>
          <View style={styles.stack3}>
            {([
              { key: "full" as const, label: t("profile.sampleDataSetFull"), desc: t("profile.sampleDataSetFullDesc") },
              { key: "guitar" as const, label: t("profile.sampleDataSetGuitar"), desc: t("profile.sampleDataSetGuitarDesc") },
            ]).map((o) => (
              <Press
                key={o.key}
                disabled={seeding}
                onPress={() => runSeed(o.key)}
                style={styles.panel2} textStyle={styles.text}>
                <Text style={styles.smallMedium}>{o.label}</Text>
                <Text style={styles.xsMuted3}>{o.desc}</Text>
              </Press>
            ))}
          </View>
          <DialogFooter>
            <Button variant="ghost" disabled={seeding} onPress={() => setSampleOpen(false)} style={styles.sized3}>
              {t("common.cancel")}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <ConfirmDialog open={importOpen} onOpenChange={setImportOpen} title={t("profile.import")} description={t("profile.importWarning")} confirmLabel={t("profile.import")} destructive={false} onConfirm={onImport} />

      <Dialog open={aboutOpen} onOpenChange={setAboutOpen}>
        <DialogContent style={wide && styles.columnWide}>
          <DialogHeader>
            <DialogTitle style={styles.serifDisplay}>{t("app.name")}</DialogTitle>
          </DialogHeader>
          <View style={styles.stack4}>
            <Text style={styles.smallMuted2}>{t("app.tagline")}</Text>
            <Text style={styles.small2}>{t("profile.aboutDescription")}</Text>
            <Text style={styles.xsMuted4}>
              {t("profile.version")} {APP_VERSION}
            </Text>
          </View>
          <DialogFooter>
            <Button variant="ghost" onPress={() => setAboutOpen(false)} style={styles.sized3}>
              {t("common.close")}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </View>
  );
}

/** Number setting that can be emptied while typing: the draft commits once valid and snaps back to the saved value on blur. */
function NumberField({ label, value, min, max, onCommit }: { label: string; value: number; min: number; max: number; onCommit: (value: number) => unknown }) {
  const [draft, setDraft] = useState<string | null>(null);
  return (
    <Input aria-label={label}
      value={draft ?? value}
      onBlur={() => setDraft(null)} number onChangeText={(value) => { setDraft(value); const n = Number(value); if (value && Number.isInteger(n) && n >= min && n <= max) void onCommit(n); }} style={[styles.sized2, styles.numeric]} />
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160 },
  spaced: { marginBottom: 32 },
  bordered: { borderBottomWidth: 1, borderColor: colors.border },
  column: { maxWidth: 720, paddingBottom: 32 },
  smallDestructive: { color: colors.destructive, ...sizes.sm, marginBottom: 16 },
  smallDestructive2: { color: colors.destructive, ...sizes.sm },
  muted: { fontStyle: "italic", color: colors.mutedForeground },
  sized: { width: 144 },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  choice: { minHeight: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.background, padding: 8 },
  day: { height: 44, width: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.full, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.background },
  chosen: { borderColor: colors.primary, backgroundColor: colors.primary },
  chip: { ...sizes.xs, fontWeight: "500", textAlign: "center", color: colors.mutedForeground },
  chosenText: { color: colors.primaryForeground },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 4 },
  centered2: { alignItems: "center", justifyContent: "center", flexShrink: 1 },
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 16, gap: 8 },
  stack: { paddingTop: 4, gap: 8 },
  xsMuted: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.xs, paddingTop: 4 },
  rowBetween2: { alignItems: "center", justifyContent: "space-between", paddingTop: 4, flexDirection: "row", gap: 12 },
  small: { ...sizes.sm },
  sized2: { width: 80, fontSize: 13 },
  ruledRow: { minHeight: 56, width: "100%", alignItems: "center", borderTopWidth: 1, borderColor: colors.border, paddingVertical: 12, flexDirection: "row", gap: 12 },
  text: { textAlign: "left" },
  stack2: { gap: 4 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs },
  sized3: { width: "100%" },
  ruled: { borderTopWidth: 1, borderColor: colors.border, paddingVertical: 12 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 6, alignSelf: "flex-start" },
  row2: { flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  numericSmallMuted: { color: colors.mutedForeground, ...sizes.sm, fontFamily: fonts.numeric, borderRadius: 4, backgroundColor: colors.muted, paddingHorizontal: 4 },
  columnWide: { maxWidth: 384 },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl },
  stack3: { gap: 8 },
  panel2: { width: "100%", borderRadius: radius.lg, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.background, padding: 12 },
  xsMuted3: { color: colors.mutedForeground, ...sizes.xs, marginTop: 2 },
  stack4: { gap: 12 },
  smallMuted2: { textAlign: "center", color: colors.mutedForeground, fontStyle: "italic", ...sizes.sm },
  small2: { textAlign: "center", ...sizes.sm },
  xsMuted4: { textAlign: "center", color: colors.mutedForeground, ...sizes.xs },
});
