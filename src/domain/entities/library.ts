import type { TechniqueSpec } from "../constants/keys";
import type { LibraryKind, NoteVal } from "./common";

export interface LibraryItem {
  id?: number;
  subjectId: number;
  kind: LibraryKind;
  title: string;
  composer?: string;
  catalog?: string;
  notes?: string;
  startBpm?: number;
  targetBpm?: number;
  noteVal?: NoteVal;
  techniqueIds?: number[];
  /** Structured scale, arpeggio or cadence (only with the profile setting on). */
  technique?: TechniqueSpec;
  tags?: string[];
  isFavorite?: boolean;
  /** Explicit "to keep" flag: the material is permanently part of the repertoire. */
  inRepertoire?: boolean;
  /** Epoch ms when the item entered the repertoire. */
  repertoireAddedAt?: number;
  /** The musician declined the "study the whole piece" suggestion; it is not offered again. */
  wholeHintDismissed?: boolean;
  /** Pairs of subtasks (`entryKey|entryKey`) the musician chose not to merge. */
  mergeHintsDismissed?: string[];
  createdAt: number;
  deletedAt?: number;
}


export interface Segment {
  id: number;
  itemId: number;
  label: string;
  position: number;
  barStart?: number;
  barEnd?: number;
  notes?: string;
  targetBpm?: number;
  noteVal?: NoteVal;
  layers: string[];
  techniqueIds?: number[];
  createdAt: number;
  deletedAt?: number;
}

export type SegmentInput = Omit<Segment, "id" | "itemId" | "createdAt" | "deletedAt"> & { id?: number };
