import { StyleSheet, View } from "react-native";
import { useProfile } from "@/presentation/hooks/useEntities";
import { I18nProvider } from "@/lib/I18nProvider";
import { browserLang, translate } from "@/lib/i18n";
import Onboarding from "@/components/onboarding/Onboarding";
import Analytics from "./Analytics";
import ItemPage from "./ItemPage";
import SegmentPage from "./SegmentPage";
import ReadinessPage from "./ReadinessPage";
import AppShell from "@/components/AppShell";
import { Navigate, Routes, Route, useParams } from "@/ui/router";
import NotFound from "./NotFound";
import { UpdateNotice } from "@/components/shared/UpdateNotice";

import Diary from "./Diary";
import Library from "./Library";
import Lessons from "./Lessons";
import Tasks from "./Tasks";
import Collections from "./Collections";
import Repertoire from "./Repertoire";
import Assignments from "./Assignments";
import History from "./History";
import PrintSummary from "./PrintSummary";
import Profile from "./Profile";
import StudySetup from "./StudySetup";
import NewTaskPage from "./NewTaskPage";
import BulkAddTasksPage from "./BulkAddTasksPage";
import EditTaskPage from "./EditTaskPage";
import RoutinePage from "./RoutinePage";
import CollectionPage from "./CollectionPage";
import EventPage from "./EventPage";
import SessionLogPage from "./SessionLogPage";
import SessionPage from "./SessionPage";
import LessonLive from "./LessonLive";
import Metronome from "./Metronome";
import Rhythms from "./Rhythms";
import { alpha, colors, radius } from "@/ui/theme";
import { useSafeAreaInsets } from "react-native-safe-area-context";
/** Old public address of the item analysis; now a tab of the item page. */
const LegacyItemAnalysis = () => <Navigate to={`/library/item/${useParams().id}?tab=analysis`} replace />;

const Index = () => {
  const profile = useProfile();
  const insets = useSafeAreaInsets();
  // undefined = loading; null = no profile yet
  if (profile === undefined) {
    return (
      <View role="status" aria-label={translate(browserLang(), "common.loading")} aria-busy style={[styles.stack, { paddingTop: insets.top + 40 }]}>
        <View style={styles.panel} />
        <View style={styles.panel2} />
        <View style={styles.panel3} />
        <View style={styles.panel4} />
      </View>
    );
  }

  if (!profile || !profile.onboarded) {
    return (
      <I18nProvider initial={browserLang()}>
        <Onboarding onDone={() => { /* live query refreshes automatically */ }} />
      </I18nProvider>
    );
  }

  return (
    <I18nProvider initial={profile.lang}>
      <UpdateNotice />
      <Routes>
        <Route element={<AppShell profile={profile} />}>
          <Route index element={<Diary />} />
          <Route path="library" element={<Library />} />
          <Route path="library/item/:id" element={<ItemPage />} />
          <Route path="library/item/:id/segment/:segmentId" element={<SegmentPage />} />
          <Route path="library/item/:id/analysis" element={<LegacyItemAnalysis />} />
          <Route path="library/collections/:id" element={<CollectionPage />} />
          <Route path="library/collections" element={<Collections />} />
          <Route path="library/events/:id" element={<EventPage />} />
          <Route path="library/events/:id/item/:itemId" element={<ReadinessPage />} />
          <Route path="library/repertoire" element={<Repertoire />} />

          <Route path="lessons/*" element={<Lessons />} />
          <Route path="lessons/live" element={<LessonLive />} />
          <Route path="lessons/assignments" element={<Assignments />} />
          <Route path="metronome" element={<Metronome />} />
          <Route path="rhythms" element={<Rhythms />} />
          <Route path="history" element={<History />} />
          <Route path="analytics" element={<Analytics />} />

          <Route path="log" element={<SessionLogPage />} />
          <Route path="sessions/:id" element={<SessionPage />} />
          <Route path="tasks" element={<Tasks />} />
          <Route path="tasks/new" element={<NewTaskPage />} />
          <Route path="tasks/bulk" element={<BulkAddTasksPage />} />
          <Route path="tasks/edit/:id" element={<EditTaskPage />} />
          <Route path="tasks/routines/new" element={<RoutinePage />} />
          <Route path="tasks/routines/edit/:id" element={<RoutinePage />} />
          <Route path="print/weekly" element={<PrintSummary />} />
          <Route path="*" element={<NotFound />} />
          <Route path="profile" element={<Profile />} />
          <Route path="study-setup/:id?" element={<StudySetup />} />
        </Route>
      </Routes>

    </I18nProvider>
  );
};

export default Index;

const styles = StyleSheet.create({
  stack: { flex: 1, paddingHorizontal: 24, maxWidth: 768, width: "100%", gap: 16, alignSelf: "center" },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 96, width: "100%" },
  panel2: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 128, width: "100%" },
  panel3: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 80, width: "100%" },
  panel4: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 80, width: "66.6667%" },
});
