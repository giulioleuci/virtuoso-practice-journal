import { Component, type ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { reloadAppAsync } from "expo";
import { I18nContext, browserLang, translate, type I18nContextValue } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Details, Summary, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";

interface Props { children: ReactNode; /** Render inside the page instead of full screen. */ inline?: boolean; /** Clears the error when it changes (e.g. the route). */ resetKey?: string }
interface State { error: Error | null }

/** Catches render and read errors and offers a recovery action. Stored data is untouched. */
export class ErrorBoundary extends Component<Props, State> {
  static contextType = I18nContext;
  state: State = { error: null };

  static getDerivedStateFromError(error: Error): State {
    return { error };
  }

  componentDidUpdate(prev: Props) {
    if (this.state.error && prev.resetKey !== this.props.resetKey) this.setState({ error: null });
  }

  reset = () => this.setState({ error: null });

  render() {
    const { error } = this.state;
    if (!error) return this.props.children;
    // The root boundary sits outside the i18n provider, so it falls back to the browser language.
    const context = this.context as I18nContextValue | null;
    const t = context?.t ?? ((key: string) => translate(browserLang(), key));
    return (
      <View role="alert" style={this.props.inline ? styles.padded : styles.row}>
        <View style={styles.stack}>
          <Text style={styles.serifDisplaySemibold} role="heading" aria-level={2}>{t("states.errorTitle")}</Text>
          <Text style={styles.smallMuted}>{t("states.errorBody")}</Text>
          <Details>
            <Summary style={styles.box} textStyle={[styles.centered, styles.xsMuted2]}>{t("states.details")}</Summary>
            <Text style={styles.xsMuted}>{error.message || String(error)}</Text>
          </Details>
          <View style={styles.rowWrap}>
            <Button variant="outline" onPress={this.reset}>{t("states.retry")}</Button>
            <Button onPress={() => void reloadAppAsync()}>{t("states.reload")}</Button>
          </View>
        </View>
      </View>
    );
  }
}

const styles = StyleSheet.create({
  padded: { paddingVertical: 64 },
  row: { flex: 1, alignItems: "center", justifyContent: "center", paddingHorizontal: 24, flexDirection: "row" },
  stack: { width: "100%", maxWidth: 448, gap: 12, alignSelf: "center" },
  serifDisplaySemibold: { textAlign: "center", fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl3 },
  smallMuted: { textAlign: "center", color: colors.mutedForeground, ...sizes.sm },
  box: { minHeight: 44, paddingVertical: 12 },
  centered: { textAlign: "center" },
  xsMuted: { textAlign: "left", color: colors.mutedForeground, ...sizes.xs, fontFamily: "monospace", marginTop: 8 },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs },
  rowWrap: { flexWrap: "wrap", justifyContent: "center", paddingTop: 8, flexDirection: "row", gap: 8 },
});
