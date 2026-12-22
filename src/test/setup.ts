import "@testing-library/jest-dom/vitest";
import { configure } from "@testing-library/react";
import type { presentationCache } from "@/presentation/hooks/usePresentationQuery";
import { afterEach, vi } from "vitest";

configure({ asyncUtilTimeout: 3000 });

// The phone layout, unless a test widens it.
window.innerWidth = 390;

// Live-read results are cached per page visit, some across restarts; no test may see another test's data.
// Imported lazily so each test file still chooses its own IndexedDB before Dexie loads.
afterEach(async () => { (await vi.importActual<{ presentationCache: typeof presentationCache }>("@/presentation/hooks/usePresentationQuery")).presentationCache.clear(); globalThis.localStorage?.clear(); });

Object.defineProperty(window, "matchMedia", {
  writable: true,
  value: (query: string) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: () => {},
    removeListener: () => {},
    addEventListener: () => {},
    removeEventListener: () => {},
    dispatchEvent: () => {},
  }),
});
