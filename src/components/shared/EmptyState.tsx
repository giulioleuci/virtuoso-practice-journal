import { StyleSheet, View } from "react-native";
import { Plus, type IconType } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Text } from "@/ui/elements";
import { alpha, colors, fonts, sizes } from "@/ui/theme";

interface Props {
  title?: string;
  hint?: string;
  icon?: IconType;
  cta?: { label: string; onPress: () => void; icon?: IconType };
  secondary?: { label: string; onPress: () => void };
  quote?: { text: string; author: string };
}

/** Friendly empty state with optional onboarding CTA. */
export function EmptyState({ title, hint, icon: Icon, cta, secondary, quote }: Props) {
  return (
    <View style={styles.ruled}>
      {quote && (<View style={styles.spaced}>
          <Text style={styles.serifDisplayFaint}>"{quote.text}"</Text>
          <Text style={styles.xsMuted}>{quote.author}</Text>
        </View>)}
      {Icon && <Icon style={styles.box} size={28} color={alpha(colors.mutedForeground, 0.6)} />}
      {title && <Text style={styles.serifDisplaySemibold}>{title}</Text>}
      {hint && <Text style={styles.smallMuted}>{hint}</Text>}
      {(cta || secondary) && (<View style={styles.rowWrap}>
          {cta && (<Button onPress={cta.onPress}>
              {cta.icon ? <cta.icon /> : <Plus />}{cta.label}
            </Button>)}
          {secondary && <Button variant="ghost" onPress={secondary.onPress}>{secondary.label}</Button>}
        </View>)}
    </View>
  );
}

const styles = StyleSheet.create({
  ruled: { width: "100%", borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border, paddingHorizontal: 16, paddingVertical: 40 },
  spaced: { marginBottom: 16 },
  serifDisplayFaint: { textAlign: "center", fontFamily: fonts.serif, fontStyle: "italic", color: alpha(colors.foreground, 0.85), fontSize: 20, lineHeight: 27.5 },
  xsMuted: { textAlign: "center", color: colors.mutedForeground, ...sizes.xs, marginTop: 8 },
  box: { marginBottom: 12, alignSelf: "center" },
  serifDisplaySemibold: { textAlign: "center", fontFamily: fonts.serif, fontWeight: "600", fontSize: 20, lineHeight: 27.5 },
  smallMuted: { textAlign: "center", color: colors.mutedForeground, ...sizes.sm, marginTop: 8, maxWidth: 480, width: "100%", alignSelf: "center" },
  rowWrap: { marginTop: 20, flexWrap: "wrap", alignItems: "center", justifyContent: "center", flexDirection: "row", gap: 8 },
});
