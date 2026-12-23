import { useState } from "react";
import { afterEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { View } from "react-native";
import { DateField, Input, TimeField } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { NativeSelect, Option } from "@/components/ui/select";
import { Slider } from "@/components/ui/slider";
import { I18nProvider } from "@/lib/I18nProvider";
import { pick, pickDate } from "@/test/controls";
import { Details, Grid, OpenChevron, Press, Rows, Slot, Summary, Text } from "@/ui/elements";
import { focusById, revealTyping, setPageScroller, setTyping } from "@/ui/focus";
import { colors } from "@/ui/theme";

afterEach(() => { cleanup(); setPageScroller(undefined); });

it("wraps loose words in a text that takes the control's style, and leaves elements alone", () => {
  render(<Press textStyle={{ color: colors.primary }} onPress={() => {}}>Save {3}<View testID="icon" /></Press>);
  const words = screen.getByText("Save 3");
  expect(words).toHaveStyle({ color: colors.primary });
  expect(screen.getByTestId("icon").parentElement).toBe(screen.getByRole("button"));
  cleanup();
  // Inside a text the words already have their style.
  render(<Text>a<Slot>b</Slot></Text>);
  expect(screen.getByText("ab").children).toHaveLength(0);
});

it("lays children out in rows of a grid, padding the last one, and rules the lines between rows", () => {
  render(<><Grid testID="grid" columns={2}><Text>1</Text><><Text>2</Text><Text>3</Text></></Grid><Rows testID="rows"><Text>1</Text>{null}<Text>2</Text></Rows></>);
  expect([...screen.getByTestId("grid").children].map((row) => row.children.length)).toEqual([2, 2]);
  expect(screen.getByTestId("rows").children).toHaveLength(2);
});

it("folds details without losing what was typed inside", () => {
  render(<Details><Summary>More<OpenChevron /></Summary><Input aria-label="Note" defaultValue="" /></Details>);
  const summary = screen.getByRole("button", { name: /More/ });
  expect(summary).toHaveAttribute("aria-expanded", "false");
  expect(screen.queryByRole("textbox")).toBeNull();
  fireEvent.click(summary);
  fireEvent.change(screen.getByRole("textbox"), { target: { value: "legato" } });
  fireEvent.click(summary);
  fireEvent.click(summary);
  expect(screen.getByRole("textbox")).toHaveValue("legato");
});

it("steps a slider with the screen reader's gestures and stops at its ends", () => {
  const change = vi.fn();
  render(<Slider aria-label="Volume" value={[95]} max={100} step={10} onValueChange={change} />);
  const slider = screen.getByRole("slider", { name: "Volume" });
  fireEvent.keyDown(slider, { key: "ArrowRight" });
  expect(change).toHaveBeenLastCalledWith([100]);
  fireEvent.keyDown(slider, { key: "ArrowLeft" });
  expect(change).toHaveBeenLastCalledWith([90]);
});

it("picks, names and clears a date and a time", () => {
  function Fields() {
    const [date, setDate] = useState("2026-10-18");
    const [time, setTime] = useState("");
    return <I18nProvider><Label htmlFor="day">Day</Label><DateField id="day" value={date} onChange={setDate} /><TimeField aria-label="Start" value={time} onChange={setTime} /><Text testID="state">{`${date}|${time}`}</Text></I18nProvider>;
  }
  render(<Fields />);
  const day = screen.getByRole("button", { name: "Day" });
  pickDate(day, "2026-12-01");
  pickDate(screen.getByRole("button", { name: "Start" }), "17:05");
  expect(screen.getByTestId("state")).toHaveTextContent("2026-12-01|17:05");
  pickDate(day, "");
  expect(screen.getByTestId("state")).toHaveTextContent("|17:05");
});

it("chooses from a list that covers the page and shows the choice", () => {
  function Field() {
    const [value, setValue] = useState("a");
    return <I18nProvider><NativeSelect aria-label="Order" value={value} onValueChange={setValue}><Option value="a">First</Option><Option value="b">Second</Option></NativeSelect></I18nProvider>;
  }
  render(<Field />);
  const select = screen.getByRole("combobox", { name: "Order" });
  expect(select).toHaveTextContent("First");
  pick(select, "b");
  expect(screen.queryByRole("listbox")).toBeNull();
  expect(select).toHaveTextContent("Second");
});

it("focuses the first of several nodes with an id and scrolls the page to it", () => {
  const scrollTo = vi.fn();
  setPageScroller({ scrollTo, offset: () => 500 });
  render(<><Press id="missing">one</Press><Press id="missing">two</Press></>);
  focusById("missing");
  expect(screen.getByText("one").closest("button")).toHaveFocus();
  expect(scrollTo).toHaveBeenCalledWith(380);
});

it("gives grid children from `wholeFrom` on a row of their own", () => {
  render(<Grid testID="grid" columns={2} wholeFrom={2}><Text>1</Text><Text>2</Text><Text>3</Text><Text>4</Text></Grid>);
  expect([...screen.getByTestId("grid").children].map((row) => row.textContent)).toEqual(["12", "3", "4"]);
});

it("scrolls the page until the field being typed in clears the keyboard", () => {
  const scrollTo = vi.fn();
  setPageScroller({ scrollTo, offset: () => 100 });
  const at = (y: number) => setTyping({ measureInWindow: (done: (x: number, y: number, width: number, height: number) => void) => done(0, y, 200, 44) });
  at(50);
  revealTyping(300);
  expect(scrollTo).not.toHaveBeenCalled();
  at(window.innerHeight - 200);
  revealTyping(300);
  expect(scrollTo).toHaveBeenCalledWith(100 + 300 + 96 + 44 - 200);
  setTyping(undefined);
});
