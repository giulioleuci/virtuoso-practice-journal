// Loads docs/readme-screenshots/fixture.json (a fictitious backup, English piano data) into the dev app with every date moved so the
// fixture's day lines up with the real today. Run in the dev app (npm run dev): `await (await import("/docs/readme-screenshots/load.mjs")).default()`, then reload.
// To change the fixture: load it, edit the app, then `copy(await (await import("/docs/readme-screenshots/load.mjs")).exportFixture())` and save it over fixture.json.
import { ImportBackupUseCase } from "@/application/useCases/importBackup";
import { ExportBackupUseCase } from "@/application/useCases/exportBackup";
import { addDays, dayKey, parseDayKey } from "@/lib/date";

const DAY = /^\d{4}-\d{2}-\d{2}$/;
const week = (n, delta) => ((n + delta) % 7 + 7) % 7;
const days = (from, to) => Math.round((parseDayKey(to) - parseDayKey(from)) / 86_400_000);

/** The backup with every `YYYY-MM-DD` moved by `delta` days and every weekday-keyed rule (lesson schedules, routine matrix, reminders) turned with them. */
export function shiftBackup(backup, delta) {
  const move = (v) => typeof v === "string" && DAY.test(v) ? dayKey(addDays(parseDayKey(v), delta)) : Array.isArray(v) ? v.map(move) : v && typeof v === "object" ? Object.fromEntries(Object.entries(v).map(([k, x]) => [k, move(x)])) : v;
  const data = move(backup.data);
  for (const r of data.recurrences ?? []) for (const s of r.schedules ?? []) s.dayOfWeek = week(s.dayOfWeek, delta);
  for (const r of data.studyRoutines ?? []) r.matrix = Object.fromEntries(Object.entries(r.matrix).map(([d, v]) => [String(week(Number(d), delta)), v]));
  for (const p of data.profile ?? []) if (p.reminderDays) p.reminderDays = p.reminderDays.map((d) => week(d, delta));
  return { ...backup, data };
}

/** The fixture's own day: the local day of its `exportedAt`. */
export const anchorOf = (backup) => dayKey(new Date(backup.exportedAt));

export default async function () {
  const backup = await (await fetch("/docs/readme-screenshots/fixture.json")).json();
  const shifted = shiftBackup(backup, days(anchorOf(backup), dayKey(new Date())));
  await new ImportBackupUseCase().importContent(JSON.stringify(shifted));
  // Drafts of an earlier run are keyed by task id, which the fixture reuses.
  localStorage.clear(); sessionStorage.clear();
  localStorage.setItem("lang", "en");
}

/** The app's current data as a fixture anchored on today (noon, local). */
export async function exportFixture() {
  const noon = new Date(); noon.setHours(12, 0, 0, 0);
  return new ExportBackupUseCase().createContent(noon.getTime());
}
