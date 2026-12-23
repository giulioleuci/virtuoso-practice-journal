import { useEffect, useLayoutEffect, useRef, useState, type ComponentRef } from "react";
import { type NativeScrollEvent, type NativeSyntheticEvent, Animated, Image, ScrollView, StyleSheet, View } from "react-native";
import { PortalHost } from "@rn-primitives/portal";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import logo from "../../assets/icon-192.png";
import { HostCtx } from "@/ui/context";
import { revealTyping, setPageScroller } from "@/ui/focus";
import { useReducedMotion } from "@/ui/overlay";
import { Link, Outlet, useLocation, useNavigationType } from "@/ui/router";
import { BarChart3, BookMarked, CalendarDays, GraduationCap, ListChecks, MoreHorizontal, NotebookPen, Printer, Settings, Shapes } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { useOnChange } from "@/hooks/useOnChange";
import { useKeyboardInset } from "@/hooks/useKeyboardInset";
import { useAndroidBackButton } from "@/hooks/useAndroidBackButton";
import { useAlertSchedule } from "@/hooks/useAlertSchedule";
import { useScheduleTopUp } from "@/hooks/useScheduleTopUp";
import { useReminderSchedule } from "@/hooks/useReminderSchedule";
import { useAssignedTasks, useAssignments } from "@/presentation/hooks/useEntities";
import { useLiveLesson } from "@/presentation/hooks/useLiveLesson";
import { assignmentsToPlan } from "@/presentation/utils/assignments";
import { ErrorBoundary } from "@/components/shared/ErrorBoundary";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import type { Profile } from "@/domain/entities/profile";
import { Press, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, shared, sizes, useWide, useSidebarWidth } from "@/ui/theme";

const WIDE_PAGES = ["/", "/tasks", "/library", "/lessons", "/analytics", "/history", "/profile", "/log", "/sessions"];

export default function AppShell({ profile }: { profile: Profile }) {
  const wide = useWide();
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
  const action = useNavigationType();
  /** Where each visited screen was left, and the place still to return to while its content loads. */
  const places = useRef(new Map<string, number>());
  const returning = useRef(0);
  const lastPath = useRef(location.pathname);
  const scrollTo = (y: number) => scroller.current?.scrollTo({ y, animated: false });
  useEffect(() => {
    setPageScroller({ scrollTo: (y) => scroller.current?.scrollTo({ y, animated: true }), offset: () => lastY.current });
    return () => setPageScroller(undefined);
  }, []);
  const keyboardInset = useKeyboardInset();
  useEffect(() => {
    if (!keyboardInset) return;
    const id = setTimeout(() => revealTyping(keyboardInset), 50); // once the room made below the page is laid out
    return () => clearTimeout(id);
  }, [keyboardInset]);
  const insets = useSafeAreaInsets();
  const sidebar = useSidebarWidth();
  const roomy = sidebar > 195;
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

  // As a browser does: a new screen opens at its top, going back returns to where it was left.
  useLayoutEffect(() => {
    const visited = places.current;
    if (action === "POP" || location.pathname !== lastPath.current) {
      lastPath.current = location.pathname;
      returning.current = action === "POP" ? visited.get(location.key) ?? 0 : 0;
      scroller.current?.scrollTo({ y: returning.current, animated: false });
    }
    return () => { visited.set(location.key, lastY.current); };
  }, [action, location.key, location.pathname]);
  useOnChange([location.pathname], () => setHidden(false));

  useAndroidBackButton(t("toast.pressBackAgainToExit"));
  useScheduleTopUp();
  useReminderSchedule(profile, lang);
  useAlertSchedule(profile, lang);

  const onScroll = (event: NativeSyntheticEvent<NativeScrollEvent>) => {
    const y = event.nativeEvent.contentOffset.y;
    if (returning.current) {
      lastY.current = y;
      if (y >= returning.current - 1) returning.current = 0;
      return;
    }
    const delta = y - lastY.current;
    if (y < 80) setHidden(false);
    else if (delta > 6) setHidden(true);
    else if (delta < -6) setHidden(false);
    lastY.current = y;
  };

  /** The bar above the current tab. */
  const marker = <View aria-hidden style={styles.floatingPanel} />;

  return (
    <HostCtx.Provider value="page">
    <View style={[styles.panel, { paddingTop: insets.top }]}>
      {wide && <View aria-label="Virtuoso" style={[styles.sidebar, { width: sidebar, paddingHorizontal: roomy ? 20 : 12, paddingTop: 28 + insets.top, paddingBottom: 20 + insets.bottom }]}>
        <Link to="/" style={styles.row} textStyle={[styles.serifDisplaySemibold, roomy && styles.brandWide]}>
          <Image source={logo} alt="" style={styles.box} />
          Virtuoso
        </Link>
        <View aria-label={t("nav.main")} style={styles.stack} role="navigation">
          {items.map(({ to, label, icon: Icon, badge, also }) => {
            const active = isActive(to, also);
            return (
              <Link
                key={to}
                to={to}
                aria-current={active ? "page" : undefined}
                style={[styles.row2, active && styles.panel2]} textStyle={[styles.smallMedium, roomy && styles.linkWide, active ? styles.primary : styles.muted]}>
                <Icon size={20} />
                {label}
                {!!badge && (
                  <>
                    <View aria-hidden style={styles.badge}><Text style={styles.badgeText}>{badge}</Text></View>
                    <Text style={shared.srOnly}>{t("diary.homework", { count: badge })}</Text>
                  </>
                )}
              </Link>
            );
          })}
        </View>
        {backToLesson && (<Link to={backToLesson} style={styles.panelRow} textStyle={styles.smallMediumPrimary}>
            <NotebookPen size={20} />
            {t("lessonLive.backToLesson")}
          </Link>)}
        <View style={styles.stack2}>
          {secondary.map(({ to, label, icon: Icon }) => (
            <Link
              key={to}
              to={to}
              aria-current={isActive(to) ? "page" : undefined}
              style={[styles.row2, isActive(to) && styles.panel2]} textStyle={[styles.smallMedium, roomy && styles.linkWide, isActive(to) ? styles.primary : styles.muted]}>
              <Icon size={20} />
              {label}
            </Link>
          ))}
          <View style={styles.row3}>
            <View aria-hidden style={styles.panel3}>
              <Text style={styles.xsSemiboldPrimary}>{profile.name?.[0]?.toUpperCase()}</Text>
            </View>
            <Text style={styles.smallSemiboldForeground} numberOfLines={1}>{profile.name}</Text>
          </View>
        </View>
      </View>}

      <ScrollView ref={scroller} onScroll={onScroll} onScrollBeginDrag={() => { returning.current = 0; }} onContentSizeChange={() => { if (returning.current) scrollTo(returning.current); }} scrollEventThrottle={16} keyboardShouldPersistTaps="handled" style={{ marginLeft: sidebar }}
        contentContainerStyle={{ paddingHorizontal: roomy ? 36 : wide ? 28 : 14, paddingTop: wide ? 28 : 16, paddingBottom: keyboardInset ? keyboardInset + 96 : insets.bottom + (wide ? 64 : backToLesson ? 156 : 112) }}>
        <View role="main">
          {/* ponytail: pages not yet ported to the new design stay in a 3xl column */}
          <View key={pageKey} style={[styles.box2, WIDE_PAGES.includes(pageKey) ? styles.column : styles.column2]}>
            <ErrorBoundary inline resetKey={location.pathname}><Outlet context={{ profile, navHidden, navHeight }} /></ErrorBoundary>
          </View>
        </View>
      </ScrollView>

      <Animated.View pointerEvents={navHidden ? "none" : "auto"} style={{ position: "absolute", left: 0, right: 0, bottom: 0, transform: [{ translateY: slide }] }}>
      {!wide && <View
        aria-label={t("nav.main")}
        aria-hidden={navHidden}
        style={[styles.card, { paddingBottom: insets.bottom }]} role="navigation">
        {backToLesson && (<Link to={backToLesson} style={styles.row4} textStyle={styles.smallMediumPrimary2}>
            <NotebookPen />
            {t("lessonLive.backToLesson")}
          </Link>)}
        <View style={styles.row5}>
          {mobileItems.map(({ to, label, short, icon: Icon, also, badge }) => {
            const active = isActive(to, also);
            return (
              <Link key={to} to={to} aria-current={active ? "page" : undefined} style={styles.stack3} textStyle={[styles.xs, active ? styles.semiboldPrimary : styles.muted]}>
                {active && marker}
                <View>
                  <Icon size={21} />
                  {!!badge && <View aria-hidden style={styles.floatingPanel3} />}
                </View>
                <Text numberOfLines={1} adjustsFontSizeToFit>{short ?? label}</Text>
                {!!badge && <Text style={shared.srOnly}>{t("diary.homework", { count: badge })}</Text>}
              </Link>
            );
          })}
          <Popover open={moreOpen} onOpenChange={setMoreOpen}>
            <PopoverTrigger style={styles.more}>
              <Press style={styles.stack3} textStyle={[styles.xs, moreActive ? styles.semiboldPrimary : styles.muted]}>
                {moreActive && marker}
                <MoreHorizontal size={21} />
                <Text numberOfLines={1} adjustsFontSizeToFit>{t("nav.more")}</Text>
              </Press>
            </PopoverTrigger>
            <PopoverContent align="end" side="top" aria-label={t("nav.more")} width={208} style={styles.moreMenu}>
              {moreItems.map(({ to, label, icon: Icon, also }) => (
                <Link
                  key={to}
                  to={to}
                  onPress={() => setMoreOpen(false)}
                  aria-current={isActive(to, also) ? "page" : undefined}
                  style={[styles.row6, isActive(to, also) && styles.panel2]} textStyle={[styles.small, isActive(to, also) ? styles.primary : styles.foreground]}>
                  <Icon />
                  <Text style={styles.box4}>{label}</Text>
                </Link>
              ))}
            </PopoverContent>
          </Popover>
        </View>
      </View>}
      </Animated.View>
      <PortalHost name="page" />
    </View>
    </HostCtx.Provider>
  );
}

const styles = StyleSheet.create({
  floatingPanel: { position: "absolute", zIndex: 1, top: 0, alignSelf: "center", height: 3, width: 34, borderBottomLeftRadius: 3, borderBottomRightRadius: 3, backgroundColor: colors.primary },
  panel: { flex: 1, backgroundColor: colors.background },
  sidebar: { position: "absolute", top: 0, bottom: 0, left: 0, zIndex: 30, borderRightWidth: 1, borderColor: colors.border, backgroundColor: colors.background },
  row: { marginBottom: 36, marginLeft: 10, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 10 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 28, lineHeight: 42, letterSpacing: -0.7 },
  box: { height: 32, width: 32, borderRadius: radius.lg },
  stack: { gap: 6 },
  row2: { minHeight: 46, alignItems: "center", borderRadius: radius.lg, paddingHorizontal: 10, paddingVertical: 12, flexDirection: "row", gap: 12 },
  panel2: { backgroundColor: alpha(colors.primary, 0.1) },
  smallMedium: { fontWeight: "500", fontSize: 13, lineHeight: 19.5 },
  primary: { color: colors.primary },
  muted: { color: colors.mutedForeground },
  badge: { marginLeft: "auto", minWidth: 20, borderRadius: 4, backgroundColor: colors.primary, paddingHorizontal: 6, paddingVertical: 1 },
  badgeText: { textAlign: "center", fontFamily: fonts.numeric, fontWeight: "600", color: colors.primaryForeground, ...sizes.xs },
  brandWide: { fontSize: 32, lineHeight: 48 },
  linkWide: { ...sizes.sm },
  panelRow: { marginTop: 16, minHeight: 44, alignItems: "center", borderRadius: radius.lg, backgroundColor: alpha(colors.primary, 0.1), paddingHorizontal: 10, paddingVertical: 8, flexDirection: "row", gap: 12 },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  stack2: { marginTop: "auto", gap: 6 },
  row3: { marginTop: 12, alignItems: "center", paddingHorizontal: 10, paddingTop: 16, flexDirection: "row", gap: 10 },
  panel3: { height: 34, width: 34, alignItems: "center", justifyContent: "center", borderRadius: radius.full, backgroundColor: alpha(colors.primary, 0.1) },
  xsSemiboldPrimary: { fontWeight: "600", color: colors.primary, ...sizes.xs },
  smallSemiboldForeground: { color: colors.foreground, fontSize: 13, lineHeight: 19.5, fontWeight: "600", flexShrink: 1 },
  box2: { width: "100%", alignSelf: "center" },
  column: { maxWidth: 1200 },
  column2: { maxWidth: 768 },
  card: { borderTopWidth: 1, borderColor: colors.border, backgroundColor: colors.card, paddingHorizontal: 8 },
  row4: { minHeight: 44, alignItems: "center", paddingHorizontal: 12, paddingBottom: 12, paddingTop: 4, flexDirection: "row", gap: 8 },
  smallMediumPrimary2: { fontWeight: "500", color: colors.primary, ...sizes.sm },
  row5: { height: 72, alignItems: "stretch", justifyContent: "space-around", flexDirection: "row" },
  stack3: { flex: 1, alignItems: "center", justifyContent: "center", gap: 4 },
  xs: { ...sizes.xs },
  semiboldPrimary: { color: colors.primary, fontWeight: "600" },
  floatingPanel3: { position: "absolute", zIndex: 1, right: -4, top: -2, height: 8, width: 8, borderRadius: radius.full, backgroundColor: colors.primary, outlineWidth: 2, outlineColor: colors.card },
  moreMenu: { padding: 4 },
  more: { flex: 1 },
  row6: { minHeight: 44, alignItems: "center", borderRadius: radius.md, paddingHorizontal: 12, paddingVertical: 10, flexDirection: "row", gap: 10 },
  small: { ...sizes.sm },
  foreground: { color: colors.foreground },
  box4: { flexShrink: 1 },
});
