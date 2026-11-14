import { backupRepository } from "@/infrastructure/repositories/dexie/backupRepository";
import { ExportBackupUseCase } from "@/application/useCases/exportBackup";
import { ImportBackupUseCase } from "@/application/useCases/importBackup";

export const backupService = {
  exportAll: () => new ExportBackupUseCase().createContent(),
  importAll: (content: string) => new ImportBackupUseCase().importContent(content),
  wipeAll: () => backupRepository.wipeAll(),
};
