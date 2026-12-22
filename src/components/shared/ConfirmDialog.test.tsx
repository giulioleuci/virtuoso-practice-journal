import { useState } from "react";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { toast } from "@/ui/toast";
import { I18nProvider } from "@/lib/I18nProvider";
import { ConfirmDialog } from "./ConfirmDialog";

vi.mock("@/ui/toast", () => ({ Toaster: () => null, toast: { success: vi.fn(), error: vi.fn() } }));

function Harness({ onConfirm }: { onConfirm: () => Promise<void> }) {
  const [open, setOpen] = useState(true);
  return <I18nProvider><ConfirmDialog open={open} onOpenChange={setOpen} title="Delete it?" description="Gone for good." onConfirm={onConfirm} /></I18nProvider>;
}

describe("ConfirmDialog", () => {
  it("locks while the action runs and closes once it succeeds", async () => {
    let finish!: () => void;
    render(<Harness onConfirm={() => new Promise<void>((resolve) => { finish = resolve; })} />);
    fireEvent.click(screen.getByRole("button", { name: "Delete" }));
    expect(screen.getByRole("button", { name: "Cancel" })).toBeDisabled();
    finish();
    await waitFor(() => expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument());
  });

  it("stays open to retry and reports a failure", async () => {
    render(<Harness onConfirm={() => Promise.reject(new Error("disk full"))} />);
    fireEvent.click(screen.getByRole("button", { name: "Delete" }));
    await waitFor(() => expect(toast.error).toHaveBeenCalledWith("Could not save"));
    expect(screen.getByRole("alertdialog")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Delete" })).toBeEnabled();
  });
});
