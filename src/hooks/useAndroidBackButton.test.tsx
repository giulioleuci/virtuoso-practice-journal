import { act, cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, expect, it, vi } from "vitest";
import { Dialog, DialogContent, DialogTitle, DialogTrigger } from "@/components/ui/dialog";
import { I18nProvider } from "@/lib/I18nProvider";
import { useAndroidBackButton } from "./useAndroidBackButton";

const app = vi.hoisted(() => ({
  addListener: vi.fn(async (_name: string, _handler: (event: { canGoBack: boolean }) => void) => ({ remove: vi.fn() })),
}));
vi.mock("@capacitor/app", () => ({ App: app }));
vi.mock("@/lib/platform", () => ({ isNative: () => true, isAndroid: () => true }));
afterEach(() => { cleanup(); vi.restoreAllMocks(); });

it("dismisses a dialog, then backs up a local step before navigating history", async () => {
  const step = vi.fn().mockReturnValueOnce(true).mockReturnValue(false);
  const historyBack = vi.spyOn(window.history, "back").mockImplementation(() => {});
  function Screen() {
    useAndroidBackButton("Back again to exit", step);
    return <Dialog><DialogTrigger>Open</DialogTrigger><DialogContent aria-describedby={undefined}><DialogTitle>Practice</DialogTitle></DialogContent></Dialog>;
  }
  render(<I18nProvider><Screen /></I18nProvider>);
  await waitFor(() => expect(app.addListener).toHaveBeenCalledTimes(1));
  const back = () => act(() => app.addListener.mock.calls[0][1]({ canGoBack: true }));
  fireEvent.click(screen.getByText("Open"));
  back();
  expect(screen.queryByRole("dialog")).toBeNull();
  expect(step).not.toHaveBeenCalled();
  back();
  expect(historyBack).not.toHaveBeenCalled();
  back();
  expect(historyBack).toHaveBeenCalledOnce();
});
