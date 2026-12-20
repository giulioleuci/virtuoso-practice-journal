import { TempoProgressionUseCase } from "@/application/useCases/tempoProgression";
import { LogSessionUseCase } from "@/application/useCases/logSession";
import { backupFiles } from "./gateways/backupFiles";
import { sessionRepository } from "./repositories/dexie/sessionRepository";
import { tempoProgressionRepository } from "./repositories/dexie/tempoProgressionRepository";
import { practiceCsv } from "@/application/useCases/exportCsv";
import { ExportBackupUseCase } from "@/application/useCases/exportBackup";
import { ImportBackupUseCase } from "@/application/useCases/importBackup";
import { routineFiles } from "./gateways/routineFiles";
import { metronomePresetFiles } from "./gateways/metronomePresets";
import { browserAudio } from "./audio/browserAudio";
import { today } from "@/lib/date";
import { clearSessionDrafts } from "@/lib/sessionDrafts";
import { clearLiveLesson } from "@/lib/liveLesson";
import { backupRepository } from "./repositories/dexie/backupRepository";
import { taskRepository } from "./repositories/dexie/taskRepository";
import { recordingRepository } from "./repositories/dexie/recordingRepository";
import { studyRoutineRepository } from "./repositories/dexie/studyRoutineRepository";

// ponytail: two separate saves (two downloads / two share sheets on Android); zip them only if users ask.
async function exportCsv(from?: string, to?: string): Promise<void> {
  const csv = practiceCsv(await sessionRepository.list(), from, to);
  await backupFiles.save("sessioni.csv", csv.sessions);
  await backupFiles.save("risultati.csv", csv.results);
}

export const application = {
  tempoProgression: new TempoProgressionUseCase(tempoProgressionRepository),
  sessions: { log: new LogSessionUseCase(sessionRepository) },
  audio: browserAudio,
  recordings: recordingRepository,
  routines: { create: studyRoutineRepository.create, update: studyRoutineRepository.update, regenerate: studyRoutineRepository.regenerateFromDate },
  schedule: {
    extend: async () => { const day = today(); await taskRepository.extendSeries(day); await studyRoutineRepository.extend(day); },
  },
  presets: metronomePresetFiles,
  routineFiles,
  backups: {
    export: new ExportBackupUseCase(backupRepository, backupFiles),
    csv: exportCsv,
    import: new ImportBackupUseCase(backupRepository, backupFiles, browserAudio),
    wipe: async () => { await backupRepository.wipeAll(); await browserAudio.wipe(); clearSessionDrafts(); clearLiveLesson(); },
  },
};
