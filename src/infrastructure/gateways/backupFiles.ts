import { getDocumentAsync } from "expo-document-picker";
import { File, Paths } from "expo-file-system";
import { shareAsync } from "expo-sharing";

/** Saves into app storage and hands the file to the share sheet (Files, Drive, mail). */
export const backupFiles = {
  async save(filename: string, content: string): Promise<void> {
    const file = new File(Paths.document, filename);
    file.create({ overwrite: true, intermediates: true });
    file.write(content);
    // The file stays saved even if sharing is unavailable.
    await shareAsync(file.uri, { mimeType: filename.endsWith(".csv") ? "text/csv" : "application/json", dialogTitle: filename }).catch(() => undefined);
  },

  async pick(): Promise<string | null> {
    // Android file providers often report .json as a generic type; the content is validated by the caller.
    const result = await getDocumentAsync({ type: ["application/json", "text/*", "application/octet-stream"], copyToCacheDirectory: true });
    if (result.canceled) return null;
    return new File(result.assets[0].uri).text().catch(() => null);
  },
};
