function download(filename: string, content: string) {
  const blob = new Blob([content], { type: filename.endsWith(".csv") ? "text/csv;charset=utf-8" : "application/json" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 10_000); // revoking at once cancels the download in some browsers
}

/** Saves through Capacitor (Documents + share sheet) and falls back to a browser download. */
export const backupFiles = {
  async save(filename: string, content: string): Promise<void> {
    try {
      const { Filesystem, Directory, Encoding } = await import("@capacitor/filesystem");
      await Filesystem.writeFile({ path: filename, data: content, directory: Directory.Documents, encoding: Encoding.UTF8, recursive: true });
      try {
        const { Share } = await import("@capacitor/share");
        const uri = await Filesystem.getUri({ path: filename, directory: Directory.Documents });
        await Share.share({ title: filename, url: uri.uri, dialogTitle: "Save backup" });
      } catch { /* Backup remains saved even if sharing is unavailable. */ }
    } catch {
      download(filename, content);
    }
  },

  pick(): Promise<string | null> {
    return new Promise((resolve) => {
      const input = document.createElement("input");
      input.type = "file";
      input.accept = "application/json";
      let settled = false;
      const settle = (value: string | null) => {
        if (settled) return;
        settled = true;
        window.removeEventListener("focus", onFocus);
        resolve(value);
      };
      const onFocus = () => setTimeout(() => { if (!input.files?.length) settle(null); }, 300);
      input.onchange = () => {
        const file = input.files?.[0];
        if (!file) return settle(null);
        const reader = new FileReader();
        reader.onerror = () => settle(null);
        reader.onload = () => settle(typeof reader.result === "string" ? reader.result : null);
        reader.readAsText(file);
      };
      input.oncancel = () => settle(null);
      window.addEventListener("focus", onFocus, { once: true });
      input.click();
    });
  }
};
