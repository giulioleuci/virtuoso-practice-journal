import { TempoProgressionUseCase } from "@/application/useCases/tempoProgression";
import { LogSessionUseCase } from "@/application/useCases/logSession";
import { ExportCsvUseCase } from "@/application/useCases/exportCsv";
import { ExportBackupUseCase } from "@/application/useCases/exportBackup";
import { ImportBackupUseCase } from "@/application/useCases/importBackup";
import { browserAudio } from "./audio/browserAudio";
import { today } from "@/lib/date";
import { clearSessionDrafts } from "@/lib/sessionDrafts";
import { clearLiveLesson } from "@/lib/liveLesson";
import { backupRepository } from "./repositories/dexie/backupRepository";
import { taskRepository } from "./repositories/dexie/taskRepository";
import { recordingRepository } from "./repositories/dexie/recordingRepository";
import { studyRoutineRepository } from "./repositories/dexie/studyRoutineRepository";

export const application = {
  tempoProgression: new TempoProgressionUseCase(),
  sessions: { log: new LogSessionUseCase() },
  audio: browserAudio,
  recordings: recordingRepository,
  routines: {
    create: (...args: Parameters<typeof studyRoutineRepository.create>) => studyRoutineRepository.create(...args),
    update: (...args: Parameters<typeof studyRoutineRepository.update>) => studyRoutineRepository.update(...args),
    regenerate: (...args: Parameters<typeof studyRoutineRepository.regenerateFromDate>) => studyRoutineRepository.regenerateFromDate(...args),
  },
  schedule: {
    extend: async () => { const day = today(); await taskRepository.extendSeries(day); await studyRoutineRepository.extend(day); },
  },
  backups: {
    export: new ExportBackupUseCase(),
    csv: new ExportCsvUseCase(),
    import: new ImportBackupUseCase(),
    wipe: async () => { await backupRepository.wipeAll(); await browserAudio.wipe(); clearSessionDrafts(); clearLiveLesson(); },
  },
};
