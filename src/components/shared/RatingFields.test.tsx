import { render as plainRender, screen } from "@testing-library/react";
import type { ReactElement } from "react";
import { describe, expect, it } from "vitest";
import type { SegmentMark } from "@/domain/entities/common";
import { I18nContext, translate } from "@/lib/i18n";
import { RatingFields } from "./RatingFields";

const render = (ui: ReactElement) => plainRender(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t: (key, vars) => translate("en", key, vars) }}>{ui}</I18nContext.Provider>);

const mark: SegmentMark = { segmentId: 1, layers: [], techniques: [] };
const noop = () => {};

describe("RatingFields compact parts", () => {
  it("confidence part is the two rating rows, confidence and relaxation, without the optional fold", () => {
    render(<RatingFields mark={mark} onChange={noop} compact part="confidence" />);
    expect(screen.getAllByRole("group")).toHaveLength(2);
    expect(screen.queryByText("Add mood, focus and a note (optional)")).toBeNull();
  });

  it("flags an unanswered required confidence after a failed save", () => {
    render(<RatingFields mark={mark} onChange={noop} compact part="confidence" showErrors />);
    expect(screen.getByRole("group", { name: "Confidence" })).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByRole("group", { name: "Relaxation" })).not.toHaveAttribute("aria-invalid");
    expect(screen.getAllByText("Not answered")).toHaveLength(1);
  });

  it("asks for relaxation only when the section's progression rule counts it", () => {
    render(<RatingFields mark={{ ...mark, confidence: 4, progression: { id: 1, cycle: 1, minConfidence: 4, minRelaxation: 3 } }} onChange={noop} compact part="confidence" showErrors />);
    expect(screen.getByRole("group", { name: "Confidence" })).not.toHaveAttribute("aria-invalid");
    expect(screen.getByRole("group", { name: "Relaxation" })).toHaveAttribute("aria-invalid", "true");
  });

  it("extras part holds mood, focus and the section note, with no fold", () => {
    render(<RatingFields mark={mark} onChange={noop} compact part="extras" />);
    expect(screen.getAllByRole("group")).toHaveLength(2);
    expect(screen.getByRole("textbox")).toBeInTheDocument();
    expect(document.querySelector("details")).toBeNull();
  });
});
