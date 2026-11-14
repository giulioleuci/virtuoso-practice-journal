import { backupFiles } from "@/infrastructure/gateways/backupFiles";
import { backupRepository } from "@/infrastructure/repositories/dexie/backupRepository";

export class ExportBackupUseCase {
  constructor(private readonly clock: () => number = Date.now) {}

  async createContent(exportedAt = this.clock()): Promise<string> {
    return JSON.stringify({ version: 6, exportedAt, data: await backupRepository.exportAll() });
  }

  async execute(): Promise<void> {
    const exportedAt = this.clock();
    const content = await this.createContent(exportedAt);
    const filename = `virtuoso-backup-${new Date(exportedAt).toISOString().slice(0, 10)}.json`;
    await backupFiles.save(filename, content);
  }
}
