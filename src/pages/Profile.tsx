import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useState } from "react";
import { Link } from "react-router-dom";
import { profileService } from "@/lib/services";
import { applicationCommands } from "@/lib/applicationCommands";
import { ensureNotificationPermission, isNative } from "@/lib/platform";
import { DEFAULT_ALERT_TIME, DEFAULT_MISSED_AFTER } from "@/lib/domain/taskAlerts";
import { getDefaultWeekStartsOn } from "@/lib/date";
import { useI18n, SUPPORTED_LANGS } from "@/lib/i18n";
import { useProfile } from "@/presentation/hooks/useEntities";
import { SkipLevelsFields } from "@/components/diary/SkipLevelsFields";
import { DEFAULT_SKIP_LEVELS, DEFAULT_SKIP_RUN_DAYS, DEFAULT_SKIP_WINDOW } from "@/domain/logic/skipAlert";
import { useSessionSubmission } from "@/presentation/hooks/usePresentationControllers";
import { REMINDER_PRESETS, getReminderBodies, type ReminderPreset } from "@/lib/reminderPresets";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { toast } from "sonner";
import { Download, Upload, Trash2, BookMarked, Info, FileSpreadsheet, ChevronRight } from "lucide-react";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter } from "@/components/ui/dialog";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { EditSection, RowBody, RowButton, RowTail, SettingRow, rowClass } from "@/components/schedule/EditSection";
import { nativeSelect } from "@/components/diary/WhenFields";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { AudioNotice } from "@/components/diary/Recorder";

const APP_VERSION = "0.3alpha";

export default function Profile() {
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
    if (seeding || !confirm(t("profile.sampleDataWarning"))) return;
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
      setTimeout(() => location.reload(), 400);
    } catch {
      setSeeding(false);
      toast.error(t("profile.sampleFailed"));
    }
  };
  if (!profile) return <div className="paper-skeleton h-40" />;

  const update = async (patch: Partial<typeof profile>) => {
    const saved = await saveProfile(patch);
    if (!saved) toast.error(t("errors.couldNotSave"));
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
  const dayChip = (sel: boolean) => "h-11 w-11 rounded-full text-xs font-medium transition-colors " + (sel ? "bg-primary text-primary-foreground" : "bg-background border border-border text-muted-foreground");
  const choiceChip = (on: boolean) => "min-h-11 rounded-md border px-2 py-2 text-xs font-medium transition-colors wrap-break-word " + (on ? "bg-primary text-primary-foreground border-primary" : "bg-background text-muted-foreground border-border hover:bg-accent");
  const numberInput = `${nativeSelect} w-20 tabular-nums`;
  const section = (id: string, title: string, children: React.ReactNode, destructive = false) => (
    <section id={`settings-${id}`} className="mb-8 min-w-0">
      <SectionHeader title={title} className={destructive ? "[&_h2]:text-destructive" : undefined} />
      <div className="border-b border-border">{children}</div>
    </section>
  );

  return (
    <div className="min-w-0 max-w-[720px] pb-8">
      <PageHeader title={t("nav.settings")} />
      {saveError && !editingName && <p role="alert" className="mb-4 text-sm text-destructive">{t("errors.couldNotSave")}</p>}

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
            placeholder={t("onb.name.ph")}
            onChange={(e) => setNameDraft(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter" && !e.nativeEvent.isComposing) {
                e.preventDefault();
                void saveName();
              }
            }}
          />
          {saveError && <p role="alert" className="text-sm text-destructive">{t("errors.couldNotSave")}</p>}
          <DialogFooter>
            <Button disabled={saving} variant="ghost" onClick={() => setEditingName(false)}>{t("common.cancel")}</Button>
            <Button disabled={saving} onClick={() => void saveName()}>{t("common.save")}</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {section("preferences", t("settings.preferences"), <>
        <RowButton label={t("common.name")} aria-label={t("profile.editName")}
          summary={profile.name || <span className="italic text-muted-foreground">{t("common.unnamed")}</span>}
          onClick={() => { setNameDraft(profile.name ?? ""); setEditingName(true); }} />
        <SettingRow label={t("onb.lang")}>
          <Select value={lang} onValueChange={async (value) => {
            const v = value as typeof lang;
            if (await update({ lang: v })) setLang(v);
          }}><SelectTrigger aria-label={t("onb.lang")} className={`${nativeSelect} w-36`}><SelectValue /></SelectTrigger><SelectContent>
            {SUPPORTED_LANGS.map((l) => <SelectItem key={l.code} value={String(l.code)}>{l.label}</SelectItem>)}
          </SelectContent></Select>
        </SettingRow>
        <SettingRow label={t("profile.reminderEnabled")}>
          <Switch
            aria-label={t("profile.reminderEnabled")}
            checked={remindersOn}
            onCheckedChange={async (v) => {
              if (v && isNative() && !(await ensureNotificationPermission())) {
                toast.error(t("profile.reminderPermissionDenied"));
                return;
              }
              await update({ reminderEnabled: v });
            }}
          />
        </SettingRow>
        {remindersOn && (
          <EditSection label={t("profile.reminder")} title={t("profile.reminderEnabled")} summary={<span className="tabular-nums">{profile.reminderTime} · {t(`onb.freq.${freq}`)}</span>}>
            <label className="flex items-center justify-between gap-3 text-sm font-medium">
              {t("profile.reminder")}
              <input aria-label={t("profile.reminder")} type="time" value={profile.reminderTime}
                onChange={(e) => { if (e.target.value) void update({ reminderTime: e.target.value }); }} className={nativeSelect} />
            </label>
            <div className="grid grid-cols-2 gap-1.5 min-[440px]:grid-cols-3">
              {(["daily", "weekdays", "custom"] as const).map((f) => (
                <button key={f} type="button" aria-pressed={freq === f} title={t(`onb.freq.${f}`)} className={choiceChip(freq === f)}
                  onClick={() => update({ reminderFreq: f, reminderDays: f === "custom" ? (profile.reminderDays?.length ? profile.reminderDays : [1, 2, 3, 4, 5]) : f === "weekdays" ? [1, 2, 3, 4, 5] : [0, 1, 2, 3, 4, 5, 6] })}>
                  {t(`onb.freq.${f}`)}
                </button>
              ))}
            </div>
            {freq === "custom" && (
              <div className="flex flex-wrap gap-1">
                {[0, 1, 2, 3, 4, 5, 6].map((i) => {
                  const sel = profile.reminderDays?.includes(i) ?? false;
                  return (
                    <button key={i} type="button" className={dayChip(sel)} aria-label={t(`weekday.${i}`)} aria-pressed={sel}
                      onClick={() => { const cur = profile.reminderDays ?? []; update({ reminderDays: sel ? cur.filter((d) => d !== i) : [...cur, i].sort() }); }}>
                      {t(`weekday.${i}`).slice(0, 1)}
                    </button>
                  );
                })}
              </div>
            )}
            <div className="space-y-2 border-t border-border pt-4">
              <span className="text-sm font-medium">{t("profile.reminderMessages")}</span>
              <div className="grid grid-cols-2 gap-1.5 min-[440px]:grid-cols-3">
                {([...REMINDER_PRESETS, "custom"] as ReminderPreset[]).map((p) => (
                  <button key={p} type="button" aria-pressed={preset === p} className={choiceChip(preset === p)} onClick={() => update({ reminderPreset: p })}>
                    {t(`profile.reminderPresets.${p}.label`)}
                  </button>
                ))}
              </div>
              {preset === "custom" ? (
                <div className="space-y-2 pt-1">
                  <Input aria-label={t("profile.reminderCustomTitle.ph")} value={profile.reminderCustomTitle ?? ""} placeholder={t("profile.reminderCustomTitle.ph")} onChange={(e) => update({ reminderCustomTitle: e.target.value })} />
                  <Input aria-label={t("profile.reminderCustomBody.ph")} value={profile.reminderCustomBody ?? ""} placeholder={t("profile.reminderCustomBody.ph")} onChange={(e) => update({ reminderCustomBody: e.target.value })} />
                </div>
              ) : (
                <p className="pt-1 text-xs italic text-muted-foreground">{getReminderBodies(lang, preset as Exclude<ReminderPreset, "custom">)[0] ?? ""}</p>
              )}
              <label className="flex items-center justify-between gap-3 pt-1 text-sm">
                {t("profile.reminderIncludeContext")}
                <Switch aria-label={t("profile.reminderIncludeContext")} checked={profile.reminderIncludeContext ?? false} onCheckedChange={(v) => update({ reminderIncludeContext: v })} />
              </label>
            </div>
          </EditSection>
        )}
        <EditSection label={t("alerts.title")}
          summary={[profile.recurringAlertEnabled && t("alerts.recurringEnabled"), profile.missedAlertEnabled && t("alerts.missedEnabled")].filter(Boolean).join(" · ") || "—"}>
          {!isNative() && <p className="text-xs text-muted-foreground">{t("alerts.nativeOnly")}</p>}
          <label className="flex items-center justify-between gap-3 text-sm">
            {t("alerts.recurringEnabled")}
            <Switch aria-label={t("alerts.recurringEnabled")} checked={profile.recurringAlertEnabled === true} onCheckedChange={(v) => update({ recurringAlertEnabled: v })} />
          </label>
          {profile.recurringAlertEnabled === true && (
            <div className="flex flex-wrap gap-1">
              {[0, 1, 2, 3, 4, 5, 6].map((i) => {
                const sel = alertDays.includes(i);
                return (
                  <button key={i} type="button" aria-label={t(`weekday.${i}`)} aria-pressed={sel} className={dayChip(sel)}
                    // The last selected day stays on: an empty list would mean every day.
                    onClick={() => { const next = sel ? alertDays.filter((d) => d !== i) : [...alertDays, i].sort(); if (next.length) void update({ recurringAlertDays: next }); }}>
                    {t(`weekday.${i}`).slice(0, 1)}
                  </button>
                );
              })}
            </div>
          )}
          <label className="flex items-center justify-between gap-3 text-sm">
            {t("alerts.missedEnabled")}
            <Switch aria-label={t("alerts.missedEnabled")} checked={profile.missedAlertEnabled === true} onCheckedChange={(v) => update({ missedAlertEnabled: v })} />
          </label>
          {profile.missedAlertEnabled === true && (
            <label className="flex items-center justify-between gap-3 text-sm">
              {t("alerts.missedAfter")}
              <NumberField label={t("alerts.missedAfter")} min={1} max={30} value={profile.missedAlertAfter ?? DEFAULT_MISSED_AFTER} onCommit={(v) => update({ missedAlertAfter: v })} className={numberInput} />
            </label>
          )}
          {(profile.recurringAlertEnabled === true || profile.missedAlertEnabled === true) && (
            <label className="flex items-center justify-between gap-3 text-sm">
              {t("alerts.time")}
              <input aria-label={t("alerts.time")} type="time" value={profile.alertTime ?? DEFAULT_ALERT_TIME}
                onChange={(e) => { if (e.target.value) void update({ alertTime: e.target.value }); }} className={nativeSelect} />
            </label>
          )}
        </EditSection>
      </>)}

      {section("practice", t("profile.settings"), <>
        <Link to="/rhythms" className={rowClass}>
          <RowBody label={t("rhythms.open")} summary={t("rhythms.openHint")} />
          <RowTail icon={ChevronRight} />
        </Link>
        <SettingRow label={t("profile.lateRecovery")}>
          <NumberField label={t("profile.lateRecovery")} min={0} max={14} value={profile.lateRecoveryDays} onCommit={(v) => update({ lateRecoveryDays: v })} className={numberInput} />
        </SettingRow>
        <SettingRow label={t("profile.carryover")}>
          <NumberField label={t("profile.carryover")} min={0} max={14} value={profile.carryoverDays ?? 2} onCommit={(v) => update({ carryoverDays: v })} className={numberInput} />
        </SettingRow>
        <EditSection label={t("skip.title")} summary={<span className="tabular-nums">{(profile.skipLevels ?? DEFAULT_SKIP_LEVELS).join(" · ")}</span>}>
          <SkipLevelsFields value={{ skipLevels: profile.skipLevels ?? DEFAULT_SKIP_LEVELS, skipWindow: profile.skipWindow ?? DEFAULT_SKIP_WINDOW, skipRunDays: profile.skipRunDays ?? DEFAULT_SKIP_RUN_DAYS }} onChange={(value) => void update(value)} fallback={{ skipLevels: DEFAULT_SKIP_LEVELS, skipWindow: DEFAULT_SKIP_WINDOW, skipRunDays: DEFAULT_SKIP_RUN_DAYS }} />
        </EditSection>
        <SettingRow label={t("profile.weekStartsOn")}>
          <Select value={String(profile.weekStartsOn ?? getDefaultWeekStartsOn(lang) ?? "")} onValueChange={(value) => update({ weekStartsOn: Number(value) })}><SelectTrigger aria-label={t("profile.weekStartsOn")} className={`${nativeSelect} w-36`}><SelectValue /></SelectTrigger><SelectContent>
            {[0, 1, 2, 3, 4, 5, 6].map((i) => <SelectItem key={i} value={String(i)}>{t(`weekday.${i}`)}</SelectItem>)}
          </SelectContent></Select>
        </SettingRow>
        <SettingRow label={t("profile.countIn")}>
          <Select value={String(profile.metronomeCountIn ?? 1)} onValueChange={(value) => update({ metronomeCountIn: Number(value) })}><SelectTrigger aria-label={t("profile.countIn")} className={`${nativeSelect} w-36`}><SelectValue /></SelectTrigger><SelectContent>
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
        <RowButton label={t("profile.exportData")} icon={Download} disabled={backupBusy} onClick={onExport} />
        <RowButton label={t("profile.import")} icon={Upload} disabled={backupBusy} onClick={() => setImportOpen(true)} />
        <EditSection label={t("profile.exportCsv")} summary={<span className="tabular-nums">{csvFrom || "…"} – {csvTo || "…"}</span>}>
          <div className="grid grid-cols-1 gap-2 min-[400px]:grid-cols-2">
            <label className="grid gap-1 text-xs font-medium">{t("profile.csvFrom")}<Input className="min-w-0" type="date" value={csvFrom} max={csvTo || undefined} onChange={(e) => setCsvFrom(e.target.value)} /></label>
            <label className="grid gap-1 text-xs font-medium">{t("profile.csvTo")}<Input className="min-w-0" type="date" value={csvTo} min={csvFrom || undefined} onChange={(e) => setCsvTo(e.target.value)} /></label>
          </div>
          <p className="text-xs text-muted-foreground">{t("profile.csvHint")}</p>
          <Button variant="outline" onClick={() => void onExportCsv()} className="w-full"><FileSpreadsheet />{t("profile.exportCsv")}</Button>
        </EditSection>
        <div className="border-t border-border py-3"><AudioNotice /></div>
      </>)}

      {section("advanced", t("profile.dev"), (
        <RowButton label={t("profile.createSampleData")} hint={undefined} summary={t("profile.devDesc")} icon={BookMarked} onClick={() => setSampleOpen(true)} />
      ))}

      {section("danger", t("profile.wipe"), (
        <RowButton label={t("profile.wipe")} icon={Trash2} destructive onClick={() => setConfirming(true)} />
      ), true)}

      <button type="button" onClick={() => setAboutOpen(true)} className="inline-flex min-h-11 items-center gap-1.5 text-xs text-muted-foreground transition-colors hover:text-foreground">
        <Info className="h-3.5 w-3.5" />{t("profile.about")}
      </button>

      <ResponsiveSheet open={confirming} onOpenChange={(open) => { if (!wiping) { setConfirming(open); if (!open) setConfirmText(""); } }}
        title={t("profile.wipe")} description={t("profile.wipeAudio")}
        footer={<div className="flex gap-2">
          <Button variant="ghost" className="min-h-11 flex-1" disabled={wiping} onClick={() => { setConfirming(false); setConfirmText(""); }}>{t("common.cancel")}</Button>
          <Button variant="destructive" className="min-h-11 flex-1" disabled={confirmText !== "DELETE" || wiping}
            onClick={async () => {
              if (wiping) return;
              setWiping(true);
              try { await applicationCommands.backups.wipe(); location.reload(); }
              catch { toast.error(t("errors.couldNotSave")); }
              finally { setWiping(false); }
            }}>
            {t("common.confirm")}
          </Button>
        </div>}>
        <p className="text-sm text-muted-foreground">
          {(() => {
            const [pre, post] = t("profile.typeDelete").split("DELETE");
            return <>{pre}<code className="rounded bg-muted px-1">DELETE</code>{post}</>;
          })()}
        </p>
        <Input aria-label={t("profile.typeDelete")} value={confirmText} onChange={(e) => setConfirmText(e.target.value)} />
      </ResponsiveSheet>

      <Dialog open={sampleOpen} onOpenChange={value => { if (!seeding) setSampleOpen(value); }}>
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle className="font-serif text-xl">{t("profile.sampleDataChoose")}</DialogTitle>
          </DialogHeader>
          <div className="space-y-2">
            {([
              { key: "full" as const, label: t("profile.sampleDataSetFull"), desc: t("profile.sampleDataSetFullDesc") },
              { key: "guitar" as const, label: t("profile.sampleDataSetGuitar"), desc: t("profile.sampleDataSetGuitarDesc") },
            ]).map((o) => (
              <button
                key={o.key}
                type="button"
                disabled={seeding}
                onClick={() => runSeed(o.key)}
                className="w-full text-left rounded-lg border border-border bg-background px-3 py-3 transition-colors hover:bg-accent disabled:opacity-60"
              >
                <span className="block text-sm font-medium">{o.label}</span>
                <span className="block text-xs text-muted-foreground mt-0.5">{o.desc}</span>
              </button>
            ))}
          </div>
          <DialogFooter>
            <Button variant="ghost" className="w-full" disabled={seeding} onClick={() => setSampleOpen(false)}>
              {t("common.cancel")}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <ConfirmDialog open={importOpen} onOpenChange={setImportOpen} title={t("profile.import")} description={t("profile.importWarning")} confirmLabel={t("profile.import")} destructive={false} onConfirm={onImport} />

      <Dialog open={aboutOpen} onOpenChange={setAboutOpen}>
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle className="font-serif text-xl">{t("app.name")}</DialogTitle>
          </DialogHeader>
          <div className="space-y-3 text-center">
            <p className="text-sm text-muted-foreground italic">{t("app.tagline")}</p>
            <p className="text-sm">{t("profile.aboutDescription")}</p>
            <p className="text-xs text-muted-foreground">
              {t("profile.version")} {APP_VERSION}
            </p>
          </div>
          <DialogFooter>
            <Button variant="ghost" className="w-full" onClick={() => setAboutOpen(false)}>
              {t("common.close")}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}

/** Number setting that can be emptied while typing: the draft commits once valid and snaps back to the saved value on blur. */
function NumberField({ label, value, min, max, onCommit, className }: { label: string; value: number; min: number; max: number; onCommit: (value: number) => unknown; className?: string }) {
  const [draft, setDraft] = useState<string | null>(null);
  return (
    <input aria-label={label} type="number" inputMode="numeric" min={min} max={max} className={className}
      value={draft ?? value}
      onChange={(e) => { setDraft(e.target.value); if (e.target.value && e.target.validity.valid) void onCommit(Number(e.target.value)); }}
      onBlur={() => setDraft(null)} />
  );
}
