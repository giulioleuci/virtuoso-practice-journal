// fixture.json is a fictitious backup (English piano data). This moves every date in it so the fixture's day becomes today:
// `node docs/readme-screenshots/load.mjs /tmp/journal.json`, then import that file in the app (Settings, Data).
import { readFileSync, writeFileSync } from "node:fs";

const DAY = /^\d{4}-\d{2}-\d{2}$/;
const noon = (day) => new Date(`${day}T12:00`);
const dayKey = (date) => date.toLocaleDateString("sv");
const shift = (day, delta) => { const date = noon(day); date.setDate(date.getDate() + delta); return dayKey(date); };
const week = (n, delta) => ((n + delta) % 7 + 7) % 7;

/** The backup with every `YYYY-MM-DD` moved by `delta` days and every weekday-keyed rule (lesson schedules, routine matrix, reminders) turned with them. */
export function shiftBackup(backup, delta) {
  const move = (v) => typeof v === "string" && DAY.test(v) ? shift(v, delta) : Array.isArray(v) ? v.map(move) : v && typeof v === "object" ? Object.fromEntries(Object.entries(v).map(([k, x]) => [k, move(x)])) : v;
  const data = move(backup.data);
  for (const r of data.recurrences ?? []) for (const s of r.schedules ?? []) s.dayOfWeek = week(s.dayOfWeek, delta);
  for (const r of data.studyRoutines ?? []) r.matrix = Object.fromEntries(Object.entries(r.matrix).map(([d, v]) => [String(week(Number(d), delta)), v]));
  for (const p of data.profile ?? []) if (p.reminderDays) p.reminderDays = p.reminderDays.map((d) => week(d, delta));
  return { ...backup, data };
}

/** The fixture's own day: the local day of its `exportedAt`. */
export const anchorOf = (backup) => dayKey(new Date(backup.exportedAt));

/** The backup moved to today. */
export const today = (backup) => shiftBackup(backup, Math.round((noon(dayKey(new Date())) - noon(anchorOf(backup))) / 86_400_000));

const [, script, out] = process.argv;
if (out && script?.endsWith("load.mjs")) writeFileSync(out, JSON.stringify(today(JSON.parse(readFileSync(new URL("./fixture.json", import.meta.url), "utf8")))));
