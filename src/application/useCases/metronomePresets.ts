import type { MetronomePreset } from "@/domain/entities/profile";
import { backupFiles } from "@/infrastructure/gateways/backupFiles";
import { presetFileSchema } from "@/lib/schemas";

export const metronomePresetFiles = {
  export: (presets: MetronomePreset[]) => backupFiles.save("metronome-presets.json", JSON.stringify({ kind: "virtuoso-metronome-presets", version: 1, presets })),
  /** Presets from a picked file, with fresh ids; null when the pick is cancelled; throws when the file is not a preset file. */
  async import(): Promise<MetronomePreset[] | null> {
    const text = await backupFiles.pick();
    return text === null ? null : presetFileSchema.parse(JSON.parse(text)).presets.map((p) => ({ ...p, id: crypto.randomUUID() }));
  },
};
