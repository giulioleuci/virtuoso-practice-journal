import { storageKeys } from "@/lib/storageKeys";
import { db } from "@/infrastructure/dexie/db";
import { pruneSchedule } from "@/infrastructure/dexie/schedulePrune";
import { today } from "@/lib/date";
import type { BackupData } from "@/domain/entities/backup";

/** Forgets the results `usePresentationRead` saved for the first paint after a restart: they show the data just replaced. */
function clearSavedReads() {
  for (const key of storageKeys()) if (key.startsWith("read:")) localStorage.removeItem(key);
}

export const backupRepository = {
  async exportAll() {
    const data: BackupData = {};
    for (const table of db.tables) data[table.name] = await table.toArray();
    return data;
  },
  async importAll(data: BackupData) {
    await db.transaction("rw", db.tables, async () => {
      for (const table of db.tables) {
        await table.clear();
        const rows = data[table.name];
        if (rows?.length) await table.bulkAdd(rows);
      }
      await pruneSchedule(db, today());
    });
    clearSavedReads();
  },
  async wipeAll() {
    await db.transaction("rw", db.tables, async () => { for (const table of db.tables) await table.clear(); });
    clearSavedReads();
  },
};
