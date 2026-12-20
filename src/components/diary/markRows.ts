import type { SegmentMark } from "@/domain/entities/common";
import { emptyEntry } from "@/domain/logic/plan";

interface Option<T extends string | number> { value: T; label: string }

export interface MarkEditorProps {
  marks: SegmentMark[];
  onChange: (marks: SegmentMark[]) => void;
  /** Sections on offer; empty or missing means one whole-scope entry. */
  sections?: { id: number; label: string }[];
  /** Entry added when a section is switched to studied (plan targets, never ratings). */
  seed?: (segmentId: number) => SegmentMark;
  layerOptions: Option<string>[];
  techniqueOptions: Option<number>[];
  modifiers?: string[];
  isTheory: boolean;
  showTempo?: boolean;
  showErrors?: boolean;
}

export function markRows({ marks, onChange, sections, seed = emptyEntry }: MarkEditorProps) {
  const rows: { id?: number; label: string }[] = sections?.length ? sections : [{ label: "" }];
  const patch = (segmentId: number | undefined, p: Partial<SegmentMark>) => onChange(marks.map((m) => (m.segmentId === segmentId ? { ...m, ...p } : m)));
  const setStudied = (segmentId: number, on: boolean) => onChange(on ? [...marks, seed(segmentId)] : marks.filter((m) => m.segmentId !== segmentId));
  return { rows, patch, setStudied };
}
