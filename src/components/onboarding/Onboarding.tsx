import { useEffect, useMemo, useRef, useState, type ComponentRef } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { focusNode } from "@/ui/focus";
import { Piano, BookOpen, Check, X, Plus } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import type { Lang, SubjectType } from "@/domain/entities/common";
import { profileService } from "@/lib/services";
import { useAndroidBackButton } from "@/hooks/useAndroidBackButton";
import { SUPPORTED_LANGS, useI18n } from "@/lib/i18n";
import { Grid, Press, Slot, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes, useWide } from "@/ui/theme";
import { useKeyboardInset } from "@/hooks/useKeyboardInset";
import { useSafeAreaInsets } from "react-native-safe-area-context";

interface DraftSubject { name: string; type: SubjectType }

const INSTRUMENT_KEYS = ["piano", "guitar", "flute", "ensemble", "violin", "singing"] as const;
const THEORY_KEYS = ["harmony", "earTraining", "solfeggio", "history"] as const;
const LAST_STEP = 2;

export default function Onboarding({ onDone }: { onDone: () => void }) {
  const insets = useSafeAreaInsets();
  const keyboard = useKeyboardInset();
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
  const heading = useRef<ComponentRef<typeof View>>(null);
  const firstRender = useRef(true);
  useEffect(() => {
    if (firstRender.current) { firstRender.current = false; return; }
    if (step !== 1) focusNode(heading.current);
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
    <View style={[styles.grow, { paddingTop: insets.top }]}>
      <View style={styles.column}>
        <View style={styles.row}>
          {Array.from({ length: LAST_STEP + 1 }, (_, i) => (
            <View key={i} style={[styles.grow2, i <= step ? styles.panel : styles.panel2]} />
          ))}
        </View>
      </View>

      <ScrollView style={styles.grow} contentContainerStyle={styles.grow3} keyboardShouldPersistTaps="handled" role="main">
        {step === 0 && (<View>
            <Text ref={heading} style={styles.serifDisplay} role="heading" aria-level={2}>{t("onb.welcome")}</Text>
            <Text style={styles.muted}>{t("onb.welcome.sub")}</Text>
            <Text style={styles.smallMediumMutedCaps}>{t("onb.lang")}</Text>
            <Grid columns={2} gap={12}>
              {SUPPORTED_LANGS.map((l) => (
                <Press
                  key={l.code}
                  aria-pressed={lang === l.code}
                  onPress={() => setLang(l.code as Lang)}
                  style={[styles.card, lang === l.code && styles.box]} textStyle={styles.text}>
                  <Text style={styles.serifDisplay2}>{l.label}</Text>
                  <Text aria-hidden style={styles.xsMuted}>{l.flag}</Text>
                </Press>
              ))}
            </Grid>
          </View>)}

        {step === 1 && (<View>
            <Text id="onb-name" style={styles.serifDisplay3} role="heading" aria-level={2}>{t("onb.name")}</Text>
            <View>
            <Input
              aria-labelledby="onb-name"
              value={name}
              placeholder={t("onb.name.ph")}
              autoFocus onChangeText={setName} onSubmit={() => setStep(2)} style={styles.large} />
            </View>
          </View>)}

        {step === 2 && (<View>
            <Text ref={heading} style={styles.serifDisplay} role="heading" aria-level={2}>{t("onb.subjects")}</Text>
            <Text style={styles.muted2}>{t("onb.subjects.sub")}</Text>

            <SubjectGroup
              icon={<Piano size={20} color={colors.primary} />}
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
              onRemoveChip={(n) => setChosen(chosen.filter((x) => x.name !== n))} />

            <View style={styles.sized} />

            <SubjectGroup
              icon={<BookOpen size={20} color={colors.primary} />}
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
              onRemoveChip={(n) => setChosen(chosen.filter((x) => x.name !== n))} />
          </View>)}

      </ScrollView>

      <View style={[styles.panel3, { paddingBottom: (keyboard || insets.bottom) + 16 }]}>
        <View style={styles.row2}>
          {step > 0 && (<Button variant="ghost" onPress={() => setStep(step - 1)} style={styles.grow}>
              {t("common.back")}
            </Button>)}
          {step < LAST_STEP ? (<Button onPress={() => setStep(step + 1)} style={styles.grow}>
              {t(step === 1 && !name.trim() ? "onb.skipName" : "onb.continue")}
            </Button>) : (<Button onPress={() => finish()} disabled={!chosen.length} style={styles.grow}>
              {t("onb.finish")}
            </Button>)}
        </View>
      </View>
    </View>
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
  const wide = useWide();
  const { t } = useI18n();
  return (
    <View>
      <View style={styles.row3}>
        <Slot>{icon}</Slot>
        <Text style={styles.serifDisplay4} role="heading" aria-level={3}>{title}</Text>
      </View>
      <Grid style={styles.spaced} columns={2} gap={8}>
        {presets.map((p) => {
          const active = !!chosen.find((s) => s.name === p.name);
          return (
            <Press
              key={p.name}
              aria-pressed={active}
              onPress={() => onToggle(p)}
              style={[styles.cardRow, active && styles.box]} textStyle={styles.text}>
              <Text style={styles.medium} numberOfLines={1}>{p.name}</Text>
              {active && <Check style={styles.spaced2} color={colors.primary} />}
            </Press>
          );
        })}
      </Grid>

      {extraChips.length > 0 && (<View style={styles.rowWrap}>
          {extraChips.map((s) => (
            <Button key={s.name} variant="secondary" size="sm" onPress={() => onRemoveChip(s.name)} aria-label={t("common.removeItem", { label: s.name })} style={styles.padded} textStyle={styles.text}>
              <Text style={styles.box2}>{s.name}</Text><X />
            </Button>
          ))}
        </View>)}

      <View style={[styles.cardStack, wide && styles.rowWide]}>
        <Input
          value={customValue}
          placeholder={customPlaceholder} onChangeText={setCustomValue} onSubmit={onAdd} style={[styles.box3, wide && styles.grow]} />
        <Button
          variant="secondary"
          onPress={onAdd}
          disabled={!customValue.trim()} style={!wide && styles.sizedPhone}>
          <Plus />
          {addLabel}
        </Button>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  grow: { flex: 1 },
  column: { paddingHorizontal: 24, paddingTop: 40, paddingBottom: 16, maxWidth: 576, width: "100%", alignSelf: "center" },
  row: { alignItems: "center", marginBottom: 4, flexDirection: "row", gap: 8 },
  grow2: { height: 4, flex: 1, borderRadius: radius.full },
  panel: { backgroundColor: colors.primary },
  panel2: { backgroundColor: colors.border },
  grow3: { paddingHorizontal: 24, maxWidth: 576, width: "100%", alignSelf: "center", paddingBottom: 32 },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl4, marginBottom: 4 },
  muted: { color: colors.mutedForeground, marginBottom: 32 },
  smallMediumMutedCaps: { fontWeight: "500", textTransform: "uppercase", color: colors.mutedForeground, ...sizes.sm, letterSpacing: 0.7, marginBottom: 12 },
  card: { backgroundColor: colors.card, borderWidth: 1, borderColor: colors.border, borderRadius: radius.md, padding: 16 },
  box: { outlineWidth: 2, outlineColor: colors.primary },
  text: { textAlign: "left" },
  serifDisplay2: { fontFamily: fonts.serif, ...sizes.xl2 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, letterSpacing: 1.2 },
  serifDisplay3: { fontFamily: fonts.serif, ...sizes.xl4, marginBottom: 32 },
  large: { ...sizes.lg, height: 56, backgroundColor: colors.card, borderColor: colors.border },
  muted2: { color: colors.mutedForeground, marginBottom: 24 },
  sized: { height: 24 },
  panel3: { paddingHorizontal: 24, paddingTop: 16, backgroundColor: colors.background, borderTopWidth: 1, borderColor: colors.border },
  row2: { maxWidth: 576, flexDirection: "row", gap: 12, width: "100%", alignSelf: "center" },
  row3: { alignItems: "center", marginBottom: 12, flexDirection: "row", gap: 8 },
  serifDisplay4: { fontFamily: fonts.serif, ...sizes.xl, flexShrink: 1 },
  spaced: { marginBottom: 12 },
  cardRow: { backgroundColor: colors.card, borderWidth: 1, borderColor: colors.border, borderRadius: radius.md, paddingHorizontal: 12, paddingVertical: 10, alignItems: "center", flexDirection: "row", gap: 8 },
  medium: { fontWeight: "500", flexShrink: 1 },
  spaced2: { marginLeft: "auto" },
  rowWrap: { flexWrap: "wrap", marginBottom: 12, flexDirection: "row", gap: 8 },
  padded: { paddingHorizontal: 8, paddingVertical: 6 },
  box2: { flexShrink: 1 },
  cardStack: { backgroundColor: colors.card, borderWidth: 1, borderColor: colors.border, borderRadius: radius.md, padding: 8, gap: 8 },
  rowWide: { alignItems: "center", flexDirection: "row" },
  box3: { borderBottomWidth: 0, backgroundColor: colors.transparent },
  sizedPhone: { width: "100%" },
});
