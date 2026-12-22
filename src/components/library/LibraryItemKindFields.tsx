import { StyleSheet, View } from "react-native";
/** Kind-specific form fields for library items, extracted from NewLibraryItemSheet
 *  to keep the parent sheet focused on layout & save orchestration. */
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { BpmCoupler } from "./BpmCoupler";
import { SegmentsEditor } from "./SegmentsEditor";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import type { SegmentInput } from "@/domain/entities/library";
import type { LibraryKind, NoteVal } from "@/domain/entities/common";
import { useI18n } from "@/lib/i18n";
import { Press, Text } from "@/ui/elements";
import { colors, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

interface Props {
  kind: LibraryKind;
  targetBpm?: number; setTargetBpm: (v?: number) => void;
  startBpm?: number; setStartBpm: (v?: number) => void;
  noteVal?: NoteVal; setNoteVal: (v?: NoteVal) => void;
  techniqueIds: number[]; setTechniqueIds: (v: number[]) => void;
  segments: SegmentInput[]; setSegments: (v: SegmentInput[]) => void;
  techniqueOptions: { value: number; label: string }[];
  layerOptions: { value: string; label: string }[];
  collectionIds?: number[]; setCollectionIds?: (v: number[]) => void;
  collectionOptions?: { value: number; label: string }[];
  onCreateCollection?: () => void;
}

export function LibraryItemKindFields(p: Props) {
  const { t } = useI18n();

  const collectionsBlock = p.setCollectionIds && (
    <View style={styles.stack}>
      <MultiChipPicker selectionSummary
        label={t("library.collections")}
        options={p.collectionOptions ?? []}
        value={p.collectionIds ?? []}
        onChange={p.setCollectionIds}
        emptyHint={t("collections.empty")}
        placeholder={t("link.assignToCollections")} />
      {p.onCreateCollection && (<Press
          onPress={p.onCreateCollection}
          style={styles.row} textStyle={styles.xsPrimary}>{t("library.newCollectionBtn")}</Press>)}
    </View>
  );

  return (
    <>
      {p.kind !== "theory" && (<><Text>      </Text>{p.kind === "technique" ? (<>
          <LabelRow style={styles.stack2} textStyle={styles.xsMedium}>{t("library.startingTempo")}<Input value={p.startBpm ?? ""} number onChangeText={(value) => p.setStartBpm(value === "" ? undefined : Number(value))} /></LabelRow>
          <BpmCoupler bpm={p.targetBpm} noteVal={p.noteVal} onChange={(n) => { p.setTargetBpm(n.bpm); p.setNoteVal(n.noteVal); }} label={t("library.targetTempo")} />
        </>) : (<BpmCoupler bpm={p.targetBpm} noteVal={p.noteVal} onChange={(n) => { p.setTargetBpm(n.bpm); p.setNoteVal(n.noteVal); }} />)}

      <Button variant="ghost" size="sm" disabled={p.targetBpm === undefined && p.noteVal === undefined} onPress={() => { p.setTargetBpm(undefined); p.setNoteVal(undefined); }}>{t("library.clearTempo")}</Button>
      </>)}

      <MultiChipPicker selectionSummary
        label={t("library.techniquesCovered")}
        options={p.techniqueOptions}
        value={p.techniqueIds}
        onChange={p.setTechniqueIds}
        emptyHint={t("library.addTechniquesHint2")} />

      {collectionsBlock}

      <SegmentsEditor
        itemTempo={{ targetBpm: p.targetBpm, noteVal: p.noteVal }}
        segments={p.segments}
        onChange={p.setSegments}
        layerOptions={p.layerOptions}
        techniqueOptions={p.techniqueOptions} />
    </>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 8 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", alignSelf: "flex-start" },
  xsPrimary: { color: colors.primary, ...sizes.xs },
  stack2: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
});
