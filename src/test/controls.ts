/** What a finger does with the controls that open a list or a system dialog. */
import { act, fireEvent, screen, within } from "@testing-library/react";
import { picker } from "@/test/native/modules";

/** Opens a select and takes the choice holding `value`. */
export function pick(select: HTMLElement, value: string) {
  fireEvent.click(select);
  fireEvent.click(within(screen.getByRole("listbox")).getByTestId(value));
}

/** Opens a date (`YYYY-MM-DD`) or time (`HH:MM`) field and sets it; an empty value clears it. */
export function pickDate(field: HTMLElement, value: string) {
  fireEvent.click(field);
  act(() => picker.answer(value));
}
