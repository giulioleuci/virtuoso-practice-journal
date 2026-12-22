import { getDocumentAsync } from "expo-document-picker";
import { Directory, File, Paths } from "expo-file-system";
import { shareAsync } from "expo-sharing";

/** Exports stay here only for the app they were shared with to read: emptied at launch and by a data wipe. */
const exportsFolder = () => new Directory(Paths.cache, "exports");

/** Hands the file to the share sheet (Files, Drive, mail). */
export const backupFiles = {
  async save(filename: string, content: string): Promise<void> {
    exportsFolder().create({ intermediates: true, idempotent: true });
    const file = new File(exportsFolder(), filename);
    file.create({ overwrite: true });
    file.write(content);
    await shareAsync(file.uri, { mimeType: filename.endsWith(".csv") ? "text/csv" : "application/json", dialogTitle: filename });
  },

  async pick(): Promise<string | null> {
    // Android file providers often report .json as a generic type; the content is validated by the caller.
    const result = await getDocumentAsync({ type: ["application/json", "text/*", "application/octet-stream"], copyToCacheDirectory: true });
    if (result.canceled) return null;
    const copy = new File(result.assets[0].uri);
    try { return await copy.text(); } finally { copy.delete(); }
  },

  wipe() { if (exportsFolder().exists) exportsFolder().delete(); },
};
