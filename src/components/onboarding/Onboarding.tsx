import { useEffect, useMemo, useRef, useState } from "react";
import { Piano, BookOpen, Check, X, Plus } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import type { Lang, SubjectType } from "@/domain/entities/common";
import { profileService } from "@/lib/services";
import { useAndroidBackButton } from "@/hooks/useAndroidBackButton";
import { SUPPORTED_LANGS, useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";

interface DraftSubject { name: string; type: SubjectType }

const INSTRUMENT_KEYS = ["piano", "guitar", "flute", "ensemble", "violin", "singing"] as const;
const THEORY_KEYS = ["harmony", "earTraining", "solfeggio", "history"] as const;
const LAST_STEP = 2;

export default function Onboarding({ onDone }: { onDone: () => void }) {
  const { t, setLang, lang } = useI18n();
  const [step, setStep] = useState(0);
  const [name, setName] = useState("");
  const [chosen, setChosen] = useState<DraftSubject[]>([]);
  const [customInstrument, setCustomInstrument] = useState("");
  const [customTheory, setCustomTheory] = useState("");
  useAndroidBackButton(t("toast.pressBackAgainToExit"), () => {
    if (step === 0) return false;
    setStep(step - 1);
    return true;
  });

  // Each new step announces itself: focus its question (the name step focuses its field instead).
  const heading = useRef<HTMLHeadingElement>(null);
  const firstRender = useRef(true);
  useEffect(() => {
    if (firstRender.current) { firstRender.current = false; return; }
    if (step !== 1) heading.current?.focus();
  }, [step]);

  const PRESET_INSTRUMENTS = useMemo(
    () => INSTRUMENT_KEYS.map((k) => ({ name: t(`preset.${k}`), type: "instrument" as SubjectType })),
    [t]
  );
  const PRESET_THEORY = useMemo(
    () => THEORY_KEYS.map((k) => ({ name: t(`preset.${k}`), type: "theory" as SubjectType })),
    [t]
  );
  const ALL_PRESETS = [...PRESET_INSTRUMENTS, ...PRESET_THEORY];

  const togglePreset = (p: DraftSubject) => {
    setChosen((prev) =>
      prev.find((s) => s.name === p.name) ? prev.filter((s) => s.name !== p.name) : [...prev, p]
    );
  };

  const addCustom = (rawName: string, type: SubjectType, reset: () => void) => {
    const trimmed = rawName.trim();
    if (!trimmed) return;
    if (chosen.find((s) => s.name.toLowerCase() === trimmed.toLowerCase())) return;
    setChosen([...chosen, { name: trimmed, type }]);
    reset();
  };

  // A double tap on Begin must not create the subjects twice.
  const saving = useRef(false);
  const finish = async () => {
    if (saving.current) return;
    saving.current = true;
    await profileService.initialize({
      subjects: chosen,
      name: name.trim() || "Musician",
      lang,
      reminderTime: "18:00",
      reminderFreq: "daily",
      reminderDays: [0,1,2,3,4,5,6],
      reminderEnabled: false,
      lateRecoveryDays: 3,
      graceDay: true,
      groupByPhase: false,
      onboarded: true,
    }).catch((error) => { saving.current = false; throw error; });
    onDone();
  };

  return (
    <div className="min-h-screen flex flex-col" style={{ paddingTop: "env(safe-area-inset-top)" }}>
      <header className="px-6 pt-10 pb-4 max-w-xl w-full mx-auto">
        <div className="flex items-center gap-2 mb-1">
          {Array.from({ length: LAST_STEP + 1 }, (_, i) => (
            <div key={i} className={cn("h-1 flex-1 rounded-full transition-colors", i <= step ? "bg-primary" : "bg-border")} />
          ))}
        </div>
      </header>

      <main className="flex-1 px-6 max-w-xl w-full mx-auto pb-32 animate-fade-in motion-reduce:animate-none">
        {step === 0 && (
          <section>
            <h2 ref={heading} tabIndex={-1} className="font-serif text-4xl mb-1 focus-visible:outline-none">{t("onb.welcome")}</h2>
            <p className="text-muted-foreground mb-8">{t("onb.welcome.sub")}</p>
            <p className="text-sm font-medium mb-3 uppercase tracking-wider text-muted-foreground">{t("onb.lang")}</p>
            <div className="grid grid-cols-2 gap-3">
              {SUPPORTED_LANGS.map((l) => (
                <button
                  key={l.code}
                  type="button"
                  aria-pressed={lang === l.code}
                  onClick={() => setLang(l.code as Lang)}
                  className={cn(
                    "paper-card px-4 py-4 text-left transition-colors",
                    lang === l.code ? "ring-2 ring-primary" : "hover:-translate-y-0.5"
                  )}
                >
                  <div className="font-serif text-2xl">{l.label}</div>
                  <div aria-hidden className="text-xs text-muted-foreground tracking-widest">{l.flag}</div>
                </button>
              ))}
            </div>
          </section>
        )}

        {step === 1 && (
          <section>
            <h2 id="onb-name" className="font-serif text-4xl mb-8">{t("onb.name")}</h2>
            <form onSubmit={(e) => { e.preventDefault(); setStep(2); }}>
            <Input
              aria-labelledby="onb-name"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder={t("onb.name.ph")}
              className="text-lg h-14 bg-card border-border"
              autoFocus
            />
            </form>
          </section>
        )}

        {step === 2 && (
          <section>
            <h2 ref={heading} tabIndex={-1} className="font-serif text-4xl mb-1 focus-visible:outline-none">{t("onb.subjects")}</h2>
            <p className="text-muted-foreground mb-6">{t("onb.subjects.sub")}</p>

            <SubjectGroup
              icon={<Piano className="h-5 w-5 text-primary" />}
              title={t("onb.subjects.instruments")}
              presets={PRESET_INSTRUMENTS}
              chosen={chosen}
              onToggle={togglePreset}
              customValue={customInstrument}
              setCustomValue={setCustomInstrument}
              customPlaceholder={t("onb.subjects.newInstrument")}
              addLabel={t("onb.subjects.addInstrument")}
              onAdd={() => addCustom(customInstrument, "instrument", () => setCustomInstrument(""))}
              extraChips={chosen.filter((s) => s.type === "instrument" && !ALL_PRESETS.find((p) => p.name === s.name))}
              onRemoveChip={(n) => setChosen(chosen.filter((x) => x.name !== n))}
            />

            <div className="h-6" />

            <SubjectGroup
              icon={<BookOpen className="h-5 w-5 text-primary" />}
              title={t("onb.subjects.theory")}
              presets={PRESET_THEORY}
              chosen={chosen}
              onToggle={togglePreset}
              customValue={customTheory}
              setCustomValue={setCustomTheory}
              customPlaceholder={t("onb.subjects.newTheory")}
              addLabel={t("onb.subjects.addTheory")}
              onAdd={() => addCustom(customTheory, "theory", () => setCustomTheory(""))}
              extraChips={chosen.filter((s) => s.type === "theory" && !ALL_PRESETS.find((p) => p.name === s.name))}
              onRemoveChip={(n) => setChosen(chosen.filter((x) => x.name !== n))}
            />
          </section>
        )}

      </main>

      <footer className="fixed bottom-0 inset-x-0 px-6 pt-4 bg-background/80 backdrop-blur border-t border-border" style={{ paddingBottom: "calc(1rem + env(safe-area-inset-bottom))" }}>
        <div className="max-w-xl mx-auto flex gap-3">
          {step > 0 && (
            <Button variant="ghost" onClick={() => setStep(step - 1)} className="flex-1">
              {t("common.back")}
            </Button>
          )}
          {step < LAST_STEP ? (
            <Button onClick={() => setStep(step + 1)} className="flex-1">
              {t(step === 1 && !name.trim() ? "onb.skipName" : "onb.continue")}
            </Button>
          ) : (
            <Button onClick={() => finish()} disabled={!chosen.length} className="flex-1">
              {t("onb.finish")}
            </Button>
          )}
        </div>
      </footer>
    </div>
  );
}

interface SubjectGroupProps {
  icon: React.ReactNode;
  title: string;
  presets: DraftSubject[];
  chosen: DraftSubject[];
  onToggle: (p: DraftSubject) => void;
  customValue: string;
  setCustomValue: (v: string) => void;
  customPlaceholder: string;
  addLabel: string;
  onAdd: () => void;
  extraChips: DraftSubject[];
  onRemoveChip: (name: string) => void;
}

function SubjectGroup({
  icon, title, presets, chosen, onToggle,
  customValue, setCustomValue, customPlaceholder, addLabel, onAdd,
  extraChips, onRemoveChip,
}: SubjectGroupProps) {
  const { t } = useI18n();
  return (
    <div>
      <div className="flex items-center gap-2 mb-3">
        {icon}
        <h3 className="font-serif text-xl">{title}</h3>
      </div>
      <div className="grid grid-cols-2 gap-2 mb-3">
        {presets.map((p) => {
          const active = !!chosen.find((s) => s.name === p.name);
          return (
            <button
              key={p.name}
              type="button"
              aria-pressed={active}
              onClick={() => onToggle(p)}
              className={cn(
                "paper-card px-3 py-2.5 flex items-center gap-2 text-left transition-colors min-w-0",
                active ? "ring-2 ring-primary" : "hover:-translate-y-0.5"
              )}
            >
              <span className="font-medium truncate">{p.name}</span>
              {active && <Check className="h-4 w-4 ml-auto shrink-0 text-primary" />}
            </button>
          );
        })}
      </div>

      {extraChips.length > 0 && (
        <div className="flex flex-wrap gap-2 mb-3">
          {extraChips.map((s) => (
            <Button key={s.name} type="button" variant="secondary" size="sm" onClick={() => onRemoveChip(s.name)} aria-label={t("common.removeItem", { label: s.name })} className="h-auto min-h-11 max-w-full whitespace-normal px-2 py-1.5 text-left">
              <span className="min-w-0 wrap-break-word">{s.name}</span><X aria-hidden="true" />
            </Button>
          ))}
        </div>
      )}

      <div className="paper-card p-2 flex flex-col sm:flex-row gap-2 sm:items-center focus-within:ring-2 focus-within:ring-ring">
        <Input
          value={customValue}
          onChange={(e) => setCustomValue(e.target.value)}
          onKeyDown={(e) => { if (e.key === "Enter" && !e.nativeEvent.isComposing) { e.preventDefault(); onAdd(); } }}
          placeholder={customPlaceholder}
          className="border-0 bg-transparent focus-visible:ring-0 min-w-0"
        />
        <Button
          variant="secondary"
          onClick={onAdd}
          disabled={!customValue.trim()}
          className="shrink-0 w-full sm:w-auto"
        >
          <Plus className="h-4 w-4 mr-1" />
          {addLabel}
        </Button>
      </div>
    </div>
  );
}
