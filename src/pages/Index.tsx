import { lazy, Suspense, type ComponentType } from "react";
import { useProfile } from "@/presentation/hooks/useEntities";
import { I18nProvider } from "@/lib/I18nProvider";
import { browserLang, translate } from "@/lib/i18n";
const Onboarding = lazy(() => import("@/components/onboarding/Onboarding"));
import AppShell from "@/components/AppShell";
import { Navigate, Routes, Route, useParams } from "react-router-dom";
import NotFound from "./NotFound";
import { PageSkeleton } from "@/components/shared/Loading";
import { UpdateNotice } from "@/components/shared/UpdateNotice";

// Imported directly: React keeps a lazy page's skeleton on screen for 300ms even when its code is already loaded.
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
// The pages with charts weigh as much as the rest of the app: their code loads while the app is idle and then renders at once,
// because a thenable that answers synchronously never suspends.
function preloaded(load: () => Promise<{ default: ComponentType }>) {
  let page: { default: ComponentType } | undefined;
  const ready = () => load().then((module) => (page = module));
  setTimeout(() => void ready().catch(() => undefined), 1500);
  return lazy(() => page ? { then: (done: (module: typeof page) => void) => done(page) } as unknown as Promise<typeof page> : ready());
}
const Analytics = preloaded(() => import("./Analytics"));
const ItemPage = preloaded(() => import("./ItemPage"));
const SegmentPage = preloaded(() => import("./SegmentPage"));
const ReadinessPage = preloaded(() => import("./ReadinessPage"));

/** Old public address of the item analysis; now a tab of the item page. */
const LegacyItemAnalysis = () => <Navigate to={`/library/item/${useParams().id}?tab=analysis`} replace />;

const Fallback = () => (
  <div className="pt-2"><PageSkeleton /></div>
);

const Index = () => {
  const profile = useProfile();
  // undefined = loading; null = no profile yet
  if (profile === undefined) {
    return (
      <div role="status" aria-label={translate(browserLang(), "common.loading")} aria-busy="true" className="min-h-screen px-6 pt-10 max-w-3xl w-full mx-auto space-y-4" style={{ paddingTop: "calc(2.5rem + env(safe-area-inset-top))" }}>
        <div className="paper-skeleton h-24 w-full" />
        <div className="paper-skeleton h-32 w-full" />
        <div className="paper-skeleton h-20 w-full" />
        <div className="paper-skeleton h-20 w-2/3" />
      </div>
    );
  }

  if (!profile || !profile.onboarded) {
    return (
      <I18nProvider initial={browserLang()}>
        <Suspense fallback={<PageSkeleton />}><Onboarding onDone={() => { /* live query refreshes automatically */ }} /></Suspense>
      </I18nProvider>
    );
  }

  return (
    <I18nProvider initial={profile.lang}>
      <UpdateNotice />
      <Routes>
        <Route element={<AppShell profile={profile} />}>
          <Route index element={<Suspense fallback={<Fallback />}><Diary /></Suspense>} />
          <Route path="library" element={<Suspense fallback={<Fallback />}><Library /></Suspense>} />
          <Route path="library/item/:id" element={<Suspense fallback={<Fallback />}><ItemPage /></Suspense>} />
          <Route path="library/item/:id/segment/:segmentId" element={<Suspense fallback={<Fallback />}><SegmentPage /></Suspense>} />
          <Route path="library/item/:id/analysis" element={<LegacyItemAnalysis />} />
          <Route path="library/collections/:id" element={<Suspense fallback={<Fallback />}><CollectionPage /></Suspense>} />
          <Route path="library/collections" element={<Suspense fallback={<Fallback />}><Collections /></Suspense>} />
          <Route path="library/events/:id" element={<Suspense fallback={<Fallback />}><EventPage /></Suspense>} />
          <Route path="library/events/:id/item/:itemId" element={<Suspense fallback={<Fallback />}><ReadinessPage /></Suspense>} />
          <Route path="library/repertoire" element={<Suspense fallback={<Fallback />}><Repertoire /></Suspense>} />

          <Route path="lessons/*" element={<Suspense fallback={<Fallback />}><Lessons /></Suspense>} />
          <Route path="lessons/live" element={<Suspense fallback={<Fallback />}><LessonLive /></Suspense>} />
          <Route path="lessons/assignments" element={<Suspense fallback={<Fallback />}><Assignments /></Suspense>} />
          <Route path="metronome" element={<Suspense fallback={<Fallback />}><Metronome /></Suspense>} />
          <Route path="rhythms" element={<Suspense fallback={<Fallback />}><Rhythms /></Suspense>} />
          <Route path="history" element={<Suspense fallback={<Fallback />}><History /></Suspense>} />
          <Route path="analytics" element={<Suspense fallback={<Fallback />}><Analytics /></Suspense>} />

          <Route path="log" element={<Suspense fallback={<Fallback />}><SessionLogPage /></Suspense>} />
          <Route path="sessions/:id" element={<Suspense fallback={<Fallback />}><SessionPage /></Suspense>} />
          <Route path="tasks" element={<Suspense fallback={<Fallback />}><Tasks /></Suspense>} />
          <Route path="tasks/new" element={<Suspense fallback={<Fallback />}><NewTaskPage /></Suspense>} />
          <Route path="tasks/bulk" element={<Suspense fallback={<Fallback />}><BulkAddTasksPage /></Suspense>} />
          <Route path="tasks/edit/:id" element={<Suspense fallback={<Fallback />}><EditTaskPage /></Suspense>} />
          <Route path="tasks/routines/new" element={<Suspense fallback={<Fallback />}><RoutinePage /></Suspense>} />
          <Route path="tasks/routines/edit/:id" element={<Suspense fallback={<Fallback />}><RoutinePage /></Suspense>} />
          <Route path="print/weekly" element={<Suspense fallback={<Fallback />}><PrintSummary /></Suspense>} />
          <Route path="*" element={<NotFound />} />
          <Route path="profile" element={<Suspense fallback={<Fallback />}><Profile /></Suspense>} />
          <Route path="study-setup/:id?" element={<Suspense fallback={<Fallback />}><StudySetup /></Suspense>} />
        </Route>
      </Routes>

    </I18nProvider>
  );
};

export default Index;
