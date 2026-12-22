import { useRef, useState, type ComponentRef } from "react";
import { StyleSheet, View, type TextInput } from "react-native";
import { setStringAsync } from "expo-clipboard";
import { toast } from "@/ui/toast";
import { Copy, Delete, Trash2 } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { RHYTHM_GLYPHS } from "@/domain/constants/rhythmGlyphs";
import { PageHeader } from "@/components/shared/PageHeader";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Press, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

/** Rhythm editor: build a string with Musical Rhythms glyphs (private-use characters) and copy it into any text field. */
export default function Rhythms() {
  const { t } = useI18n();
  const [text, setText] = useState("");
  const [q, setQ] = useState("");
  const area = useRef<ComponentRef<typeof TextInput>>(null);
  const caret = useRef<[number, number]>(undefined);
  const insert = (g: string) => {
    const [a, b] = caret.current ?? [text.length, text.length];
    setText(text.slice(0, a) + g + text.slice(b));
    caret.current = [a + g.length, a + g.length];
    requestAnimationFrame(() => { area.current?.focus(); area.current?.setSelection(a + g.length, a + g.length); });
  };
  const copy = async () => {
    try { await setStringAsync(text); toast.success(t("rhythms.copied")); }
    catch { toast.error(t("rhythms.copyFailed")); }
  };
  const needle = q.trim().toLowerCase();
  return (
    <View>
      <PageHeader title={t("rhythms.title")} />
      <View style={styles.stack}>
        <Textarea ref={area} value={text} onSelectionChange={(e) => { caret.current = [e.nativeEvent.selection.start, e.nativeEvent.selection.end]; }} aria-label={t("rhythms.text")} placeholder={t("rhythms.placeholder")} onChangeText={setText} style={[styles.display, styles.tall]} />
        <View style={styles.rowWrap}>
          <Button onPress={copy} disabled={!text}><Copy />{t("rhythms.copy")}</Button>
          <Button variant="outline" onPress={() => setText([...text].slice(0, -1).join(""))} disabled={!text}><Delete />{t("rhythms.backspace")}</Button>
          <Button variant="outline" onPress={() => setText("")} disabled={!text}><Trash2 />{t("rhythms.clear")}</Button>
        </View>
        <Input value={q} aria-label={t("rhythms.search")} placeholder={t("rhythms.search")} search onChangeText={setQ} />
        {RHYTHM_GLYPHS.map((c) => {
          const hits = c.glyphs.filter(([, name, key]) => !needle || name.toLowerCase().includes(needle) || key.toLowerCase() === needle);
          return hits.length > 0 && (
            <View key={c.name} style={styles.stack2}>
              <Text style={styles.serifDisplaySemibold} role="heading" aria-level={2}>{c.name}</Text>
              <View style={styles.rowWrap}>
                {hits.map(([g, name]) => (
                  <Press key={g} aria-label={name} onPress={() => insert(g)} style={styles.cardRow} textStyle={styles.display2}>{g}</Press>
                ))}
              </View>
            </View>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  tall: { minHeight: 162 },
  stack: { maxWidth: 640, gap: 12, width: "100%", alignSelf: "center" },
  display: { fontSize: 30, lineHeight: 48 },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  stack2: { gap: 8 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl },
  cardRow: { height: 80, width: 72, flexGrow: 1, alignItems: "center", justifyContent: "center", borderRadius: radius.md, borderWidth: 1, backgroundColor: colors.card, flexDirection: "row", borderColor: colors.border },
  display2: { ...sizes.xl5 },
});
