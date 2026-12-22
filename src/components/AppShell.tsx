import { useEffect, useRef, useState, type ComponentRef } from "react";
import { Animated, ScrollView, useWindowDimensions, type NativeScrollEvent, type NativeSyntheticEvent } from "react-native";
import { PortalHost } from "@rn-primitives/portal";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { HostCtx, PageScrollCtx, useClasses } from "@/ui/context";
import { useReducedMotion } from "@/ui/overlay";
import { Link, Outlet, useLocation } from "@/ui/router";
import { BarChart3, BookMarked, CalendarDays, GraduationCap, ListChecks, MoreHorizontal, NotebookPen, Printer, Settings, Shapes } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { useKeyboardInset } from "@/hooks/useKeyboardInset";
import { useAndroidBackButton } from "@/hooks/useAndroidBackButton";
import { useAlertSchedule } from "@/hooks/useAlertSchedule";
import { useScheduleTopUp } from "@/hooks/useScheduleTopUp";
import { useReminderSchedule } from "@/hooks/useReminderSchedule";
import { useAssignedTasks, useAssignments } from "@/presentation/hooks/useEntities";
import { useLiveLesson } from "@/presentation/hooks/useLiveLesson";
import { assignmentsToPlan } from "@/presentation/utils/assignments";
import { cn } from "@/lib/utils";
import { ErrorBoundary } from "@/components/shared/ErrorBoundary";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import type { Profile } from "@/domain/entities/profile";
import { Div, Aside, Img, Nav, Span, Strong, Main, Button } from "@/ui/html";

const WIDE_PAGES = ["/", "/tasks", "/library", "/lessons", "/analytics", "/history", "/profile", "/log", "/sessions"];
const SIDEBAR_W = "min-[700px]:ml-[195px] min-[1151px]:ml-[208px] min-[1600px]:ml-[250px]";

export default function AppShell({ profile }: { profile: Profile }) {
  const { t, lang } = useI18n();
  const location = useLocation();
  const pageKey = "/" + (location.pathname.split("/")[1] ?? "");
  const pendingHomework = assignmentsToPlan(useAssignments(), useAssignedTasks()).length;
  const liveLesson = useLiveLesson();
  const backToLesson = location.pathname === "/lessons/live" ? undefined : liveLesson;
  const items = [
    { to: "/", label: t("nav.today"), icon: CalendarDays, also: ["/log"] },
    { to: "/tasks", label: t("nav.plan"), short: t("nav.planShort"), icon: ListChecks },
    { to: "/library", label: t("nav.library"), icon: BookMarked },
    { to: "/lessons", label: t("nav.lessons"), icon: GraduationCap, badge: pendingHomework },
    { to: "/analytics", label: t("nav.progress"), icon: BarChart3, also: ["/history", "/sessions"] },
  ];
  const secondary = [
    { to: "/study-setup", label: t("nav.studySetup"), icon: Shapes },
    { to: "/print/weekly", label: t("nav.weeklySummary"), icon: Printer },
    { to: "/profile", label: t("nav.settings"), icon: Settings },
  ];
  const [today, plan, library, lessons, progress] = items;
  const mobileItems = [plan, lessons, today, library];
  const moreItems: typeof items = [progress, ...secondary];
  const isActive = (to: string, also: string[] = []) =>
    [to, ...also].some((p) => (p === "/" ? location.pathname === "/" : location.pathname.startsWith(p)));
  const moreActive = moreItems.some((m) => isActive(m.to, m.also));

  const [hidden, setHidden] = useState(false);
  const [moreOpen, setMoreOpen] = useState(false);
  const lastY = useRef(0);
  const scroller = useRef<ComponentRef<typeof ScrollView>>(null);
  const [page] = useState(() => ({ scrollTo: (y: number) => scroller.current?.scrollTo({ y, animated: false }), offset: () => lastY.current }));
  const keyboardInset = useKeyboardInset();
  const insets = useSafeAreaInsets();
  const padding = useClasses(cn("px-3.5 min-[700px]:px-7 min-[1151px]:px-9 min-[700px]:pb-[calc(4rem+env(safe-area-inset-bottom))]", backToLesson ? "pb-[calc(9.75rem+env(safe-area-inset-bottom))]" : "pb-[calc(7rem+env(safe-area-inset-bottom))]", "pt-4 min-[700px]:pt-7"));
  const wide = useWindowDimensions().width >= 700;
  // Forms keep their save bar pinned low: no navigation beside Save while logging or planning.
  const onForm = ["/log", "/tasks/new", "/tasks/edit/", "/tasks/bulk", "/lessons/live"].some((p) => p.endsWith("/") ? location.pathname.startsWith(p) : location.pathname === p);
  const navHidden = hidden || keyboardInset > 0 || onForm;
  // Read by the floating bars: the height of the bottom navigation they sit on.
  const navHeight = wide || navHidden ? 0 : backToLesson ? 72 + 44 : 72;

  const reduced = useReducedMotion();
  const [slide] = useState(() => new Animated.Value(0));
  useEffect(() => {
    Animated.timing(slide, { toValue: navHidden ? 200 : 0, duration: reduced ? 0 : 300, useNativeDriver: true }).start();
  }, [navHidden, reduced, slide]);

  useEffect(() => { page.scrollTo(0); setHidden(false); }, [location.pathname, page]);

  useAndroidBackButton(t("toast.pressBackAgainToExit"));
  useScheduleTopUp();
  useReminderSchedule(profile, lang);
  useAlertSchedule(profile, lang);

  const onScroll = (event: NativeSyntheticEvent<NativeScrollEvent>) => {
    const y = event.nativeEvent.contentOffset.y;
    const delta = y - lastY.current;
    if (y < 80) setHidden(false);
    else if (delta > 6) setHidden(true);
    else if (delta < -6) setHidden(false);
    lastY.current = y;
  };

  const mobileLink = (active: boolean) =>
    cn(
      "relative flex min-w-0 flex-1 flex-col items-center justify-center gap-1 text-xs",
      active ? "text-primary font-semibold" : "text-muted-foreground"
    );
  /** The bar above the current tab. */
  const marker = <Div aria-hidden className="absolute top-0 self-center h-[3px] w-[34px] rounded-b-[3px] bg-primary" />;

  return (
    <HostCtx.Provider value="page">
    <PageScrollCtx.Provider value={page}>
    <Div className="app-shell flex-1 bg-background" style={{ paddingTop: insets.top }}>
      <Aside aria-label="Virtuoso" className="fixed inset-y-0 left-0 z-30 hidden w-[195px] flex-col border-r border-border bg-background px-3 pb-[calc(1.25rem+env(safe-area-inset-bottom))] pt-[calc(1.75rem+env(safe-area-inset-top))] min-[700px]:flex min-[1151px]:w-[208px] min-[1151px]:px-5 min-[1600px]:w-[250px]">
        <Link to="/" className="mb-9 ml-2.5 flex min-h-11 items-center gap-2.5 font-serif text-[1.75rem] font-semibold tracking-tight min-[1151px]:text-[2rem]">
          <Img src={require("../../assets/icon-192.png")} alt="" className="h-8 w-8 rounded-lg" />
          Virtuoso
        </Link>
        <Nav aria-label={t("nav.main")} className="grid gap-1.5">
          {items.map(({ to, label, icon: Icon, badge, also }) => {
            const active = isActive(to, also);
            return (
              <Link
                key={to}
                to={to}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "flex min-h-[46px] items-center gap-3 rounded-lg px-2.5 py-3 text-[0.8125rem] font-medium transition-colors min-[1151px]:px-3.5 min-[1151px]:text-sm",
                  active ? "bg-primary/10 text-primary" : "text-muted-foreground hover:bg-secondary/40"
                )}
              >
                <Icon className="h-5 w-5" strokeWidth={1.75} />
                {label}
                {!!badge && (
                  <>
                    <Span aria-hidden className="ml-auto min-w-5 rounded bg-primary px-1.5 py-px text-center font-numeric text-xs font-semibold text-primary-foreground">
                      {badge}
                    </Span>
                    <Span className="sr-only">{t("diary.homework", { count: badge })}</Span>
                  </>
                )}
              </Link>
            );
          })}
        </Nav>
        {backToLesson && (
          <Link to={backToLesson} className="mt-4 flex min-h-11 items-center gap-3 rounded-lg bg-primary/10 px-2.5 py-2 text-[0.8125rem] font-medium text-primary transition-colors hover:bg-primary/15 min-[1151px]:px-3.5 min-[1151px]:text-sm">
            <NotebookPen className="h-5 w-5 shrink-0" strokeWidth={1.75} />
            {t("lessonLive.backToLesson")}
          </Link>
        )}
        <Div className="mt-auto grid gap-1.5">
          {secondary.map(({ to, label, icon: Icon }) => (
            <Link
              key={to}
              to={to}
              aria-current={isActive(to) ? "page" : undefined}
              className={cn(
                "flex min-h-[46px] items-center gap-3 rounded-lg px-2.5 py-3 text-[0.8125rem] font-medium transition-colors min-[1151px]:px-3.5",
                isActive(to) ? "bg-primary/10 text-primary" : "text-muted-foreground hover:bg-secondary/40"
              )}
            >
              <Icon className="h-5 w-5" strokeWidth={1.75} />
              {label}
            </Link>
          ))}
          <Div className="mt-3 flex items-center gap-2.5 px-2.5 pt-4 text-xs text-muted-foreground">
            <Span aria-hidden className="grid h-[34px] w-[34px] shrink-0 place-items-center rounded-full bg-primary/10 font-semibold text-primary">
              {profile.name?.[0]?.toUpperCase()}
            </Span>
            <Strong className="truncate text-[0.8125rem] font-semibold text-foreground">{profile.name}</Strong>
          </Div>
        </Div>
      </Aside>

      <ScrollView ref={scroller} onScroll={onScroll} scrollEventThrottle={16} keyboardShouldPersistTaps="handled" className={SIDEBAR_W} contentContainerClassName={padding} contentContainerStyle={keyboardInset ? { paddingBottom: keyboardInset + 96 } : undefined}>
        <Main>
          {/* ponytail: pages not yet ported to the new design stay in a 3xl column */}
          <Div key={pageKey} className={cn("w-full self-center", WIDE_PAGES.includes(pageKey) ? "max-w-[1200px]" : "max-w-3xl")}>
            <ErrorBoundary inline resetKey={location.pathname}><Outlet context={{ profile, navHidden, navHeight }} /></ErrorBoundary>
          </Div>
        </Main>
      </ScrollView>

      <Animated.View pointerEvents={navHidden ? "none" : "auto"} style={{ position: "absolute", left: 0, right: 0, bottom: 0, transform: [{ translateY: slide }] }}>
      <Nav
        aria-label={t("nav.main")}
        aria-hidden={navHidden}
        className="border-t border-border bg-card px-2 min-[700px]:hidden"
        style={{ paddingBottom: insets.bottom }}
      >
        {backToLesson && (
          <Link to={backToLesson} className="flex min-h-11 items-center gap-2 px-3 pb-3 pt-1 text-sm font-medium text-primary">
            <NotebookPen className="h-4 w-4 shrink-0" />
            {t("lessonLive.backToLesson")}
          </Link>
        )}
        <Div className="flex h-[72px] items-stretch justify-around">
          {mobileItems.map(({ to, label, short, icon: Icon, also, badge }) => {
            const active = isActive(to, also);
            return (
              <Link key={to} to={to} aria-current={active ? "page" : undefined} className={cn(mobileLink(active), "group")}>
                {active && marker}
                <Span className="relative">
                  <Icon className="h-[21px] w-[21px]" strokeWidth={active ? 2.3 : 1.75} />
                  {!!badge && <Span aria-hidden className="absolute -right-1 -top-0.5 h-2 w-2 rounded-full bg-primary ring-2 ring-card" />}
                </Span>
                <Span>{short ?? label}</Span>
                {!!badge && <Span className="sr-only">{t("diary.homework", { count: badge })}</Span>}
              </Link>
            );
          })}
          <Popover open={moreOpen} onOpenChange={setMoreOpen}>
            <PopoverTrigger asChild>
              <Button type="button" className={mobileLink(moreActive)}>
                {moreActive && marker}
                <MoreHorizontal className="h-[21px] w-[21px]" strokeWidth={moreActive ? 2.3 : 1.75} />
                <Span>{t("nav.more")}</Span>
              </Button>
            </PopoverTrigger>
            <PopoverContent align="end" side="top" aria-label={t("nav.more")} className="w-52 p-1">
              {moreItems.map(({ to, label, icon: Icon, also }) => (
                <Link
                  key={to}
                  to={to}
                  onClick={() => setMoreOpen(false)}
                  aria-current={isActive(to, also) ? "page" : undefined}
                  className={
                    cn(
                      "flex min-h-11 items-center gap-2.5 rounded-md px-3 py-2.5 text-sm transition-colors",
                      isActive(to, also) ? "bg-primary/10 text-primary" : "text-foreground hover:bg-secondary/40"
                    )
                  }
                >
                  <Icon className="h-4 w-4" />
                  <Span>{label}</Span>
                </Link>
              ))}
            </PopoverContent>
          </Popover>
        </Div>
      </Nav>
      </Animated.View>
      <PortalHost name="page" />
    </Div>
    </PageScrollCtx.Provider>
    </HostCtx.Provider>
  );
}
