import { dayKey } from "@/lib/date";
import type { BackupData } from "@/domain/entities/backup";

export class ExportBackupUseCase {
  constructor(
    private readonly repository: { exportAll(): Promise<BackupData> },
    private readonly files: { save(filename: string, content: string): Promise<void> },
    private readonly clock: () => number = Date.now,
  ) {}

  async createContent(exportedAt = this.clock()): Promise<string> {
    return JSON.stringify({ version: 6, exportedAt, data: await this.repository.exportAll() });
  }

  async execute(): Promise<void> {
    const exportedAt = this.clock();
    const content = await this.createContent(exportedAt);
    const filename = `virtuoso-backup-${dayKey(new Date(exportedAt))}.json`;
    await this.files.save(filename, content);
  }
}
