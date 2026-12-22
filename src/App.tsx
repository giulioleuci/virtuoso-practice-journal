import "./global.css";
import { useEffect, useState } from "react";
import { openDatabaseSync } from "expo-sqlite";
import { StatusBar } from "expo-status-bar";
import { PortalHost } from "@rn-primitives/portal";
import { SafeAreaListener, SafeAreaProvider } from "react-native-safe-area-context";
import { Uniwind } from "uniwind";
import { ErrorBoundary } from "@/components/shared/ErrorBoundary";
import { db } from "@/infrastructure/dexie/db";
import { backupFiles } from "@/infrastructure/gateways/backupFiles";
import { persist } from "@/infrastructure/dexie/persist";
import { browserLang, translate } from "@/lib/i18n";
import { HistoryTracker, MemoryRouter } from "@/ui/router";
import { toast, Toaster } from "@/ui/toast";
import { Div } from "@/ui/html";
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
  if (state === "loading") return <Div className="flex-1 bg-background" />;
  return (
    <MemoryRouter>
      <HistoryTracker />
      <Index />
    </MemoryRouter>
  );
}

const App = () => (
  <SafeAreaProvider>
    <SafeAreaListener style={{ flex: 1 }} onChange={({ insets }) => Uniwind.updateInsets(insets)}>
      <StatusBar style="dark" />
      <ErrorBoundary>
        <Loaded />
      </ErrorBoundary>
      <PortalHost name="root" />
      <Toaster />
    </SafeAreaListener>
  </SafeAreaProvider>
);

export default App;
