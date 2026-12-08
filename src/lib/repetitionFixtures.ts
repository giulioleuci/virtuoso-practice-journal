import type { PracticeRepetition } from "@/domain/entities/common";

export const practiceModifiers = [
  "Ritmo puntato · croma puntata e semicroma",
  "Terzine · croma e tre semicrome in terzina",
  "Rallentato",
];

export const firstThemeRepetitions: PracticeRepetition[] = [
  { id: "theme-dotted", fragment: "Battute 9–12", count: 6, bpm: 54, noteVal: "quarter", modifiers: [practiceModifiers[0], practiceModifiers[2]] },
  { id: "theme-triplets", fragment: "Battute 13–16", count: 4, bpm: 50, noteVal: "quarter", modifiers: [practiceModifiers[1]] },
];
