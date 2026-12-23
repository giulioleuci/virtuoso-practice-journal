import { useEffect, useState } from "react";
import { View } from "react-native";
import { openDatabaseSync } from "expo-sqlite";
import { StatusBar } from "expo-status-bar";
import { PortalHost } from "@rn-primitives/portal";
import { SafeAreaProvider } from "react-native-safe-area-context";
import { ErrorBoundary } from "@/components/shared/ErrorBoundary";
import { db } from "@/infrastructure/dexie/db";
import { backupFiles } from "@/infrastructure/gateways/backupFiles";
import { persist } from "@/infrastructure/dexie/persist";
import { browserLang, translate } from "@/lib/i18n";
import { HistoryTracker, MemoryRouter } from "@/ui/router";
import { toast, Toaster } from "@/ui/toast";
import { colors } from "@/ui/theme";
import Index from "./pages/Index";

const load = async () => {
  backupFiles.wipe();
  await persist(db, openDatabaseSync("virtuoso.db"), () => toast.error(translate(browserLang(), "errors.couldNotSave")));
};
let loading: Promise<void> | undefined;

/** Screens mount only once the saved data is back in memory. */
function Loaded() {
  const [state, setState] = useState<"loading" | "ready" | { error: unknown }>("loading");
  useEffect(() => {
    (loading ??= load()).then(() => setState("ready"), (error) => setState({ error }));
  }, []);
  if (typeof state === "object") throw state.error;
  if (state === "loading") return <View style={{ flex: 1, backgroundColor: colors.background }} />;
  // Not as a transition: the form just saved would stay tappable, and save twice, while the next screen draws.
  return (
    <MemoryRouter useTransitions={false}>
      <HistoryTracker />
      <Index />
    </MemoryRouter>
  );
}

const App = () => (
  <SafeAreaProvider>
    <StatusBar style="dark" />
    <ErrorBoundary>
      <Loaded />
    </ErrorBoundary>
    <PortalHost name="root" />
    <Toaster />
  </SafeAreaProvider>
);

export default App;
