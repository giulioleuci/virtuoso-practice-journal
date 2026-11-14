// Composition adapter: presentation receives named application commands without importing infrastructure.
export { application as applicationCommands } from "@/infrastructure/compositionRoot";
export { presentationReads } from "@/infrastructure/dexie/presentationReads";
