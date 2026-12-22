import "fake-indexeddb/auto";
import Dexie from "dexie";
import { afterEach, describe, expect, it, vi } from "vitest";
import { persist, type Sql } from "./persist";

// Vite cannot resolve this one by import.
const { DatabaseSync } = process.getBuiltinModule("node:sqlite");

/** The part of expo-sqlite that `persist` uses, over Node's own SQLite. */
function disk(): Sql & { broken: boolean } {
  const file = new DatabaseSync(":memory:");
  return {
    broken: false,
    execSync: (source) => file.exec(source),
    runSync(source, ...params) { if (this.broken) throw new Error("disk full"); return file.prepare(source).run(...params); },
    getAllSync: <T>(source: string) => file.prepare(source).all() as T[],
    withTransactionSync(task) {
      file.exec("BEGIN");
      try { task(); file.exec("COMMIT"); } catch (error) { file.exec("ROLLBACK"); throw error; }
    },
  };
}

type Note = { id?: number; text: string; tags?: string[] };
let current: Dexie | undefined;
/** Starts the app: the memory database of the last run is gone, only `sql` remains. */
async function launch(sql: Sql, version = 1, failed: (error: unknown) => void = (error) => { throw error; }) {
  await current?.delete();
  const db = new Dexie("app");
  db.version(1).stores({ notes: "++id, *tags", links: "[a+b]" });
  if (version === 2) db.version(2).stores({ notes: "++id, *tags, text" }).upgrade((tx) => tx.table("notes").toCollection().modify((note: Note) => { note.text = note.text.toUpperCase(); }));
  await persist(db, sql, failed);
  current = db;
  return { db, notes: db.table<Note, number>("notes") };
}
afterEach(async () => { await current?.delete(); current = undefined; });

describe("the device's copy of the database", () => {
  it("brings back added, changed, deleted and compound-key rows after a restart", async () => {
    const sql = disk();
    const first = await launch(sql);
    const [a, b] = await first.notes.bulkAdd([{ text: "a", tags: ["x"] }, { text: "b" }], { allKeys: true });
    await first.notes.update(a, { text: "changed" });
    await first.notes.delete(b);
    await first.db.table("links").put({ a: 1, b: "k", value: 3 });

    const second = await launch(sql);
    expect(await second.notes.toArray()).toEqual([{ id: a, text: "changed", tags: ["x"] }]);
    expect(await second.notes.where("tags").equals("x").count()).toBe(1);
    expect(await second.db.table("links").get([1, "k"])).toEqual({ a: 1, b: "k", value: 3 });
  });

  it("clears what a range delete removed", async () => {
    const sql = disk();
    const first = await launch(sql);
    await first.notes.bulkAdd([{ text: "a" }, { text: "b" }]);
    await first.notes.clear();
    expect(await (await launch(sql)).notes.count()).toBe(0);
  });

  it("never hands out the id of a deleted row again", async () => {
    const sql = disk();
    const first = await launch(sql);
    await first.notes.add({ text: "a" });
    const last = await first.notes.add({ text: "b" });
    await first.notes.delete(last);
    expect(await (await launch(sql)).notes.add({ text: "c" })).toBe(last + 1);
  });

  it("keeps nothing of a transaction that was rolled back", async () => {
    const sql = disk();
    const { db, notes } = await launch(sql);
    await expect(db.transaction("rw", notes, async () => { await notes.add({ text: "half" }); throw new Error("stop"); })).rejects.toThrow("stop");
    expect(await (await launch(sql)).notes.count()).toBe(0);
  });

  it("runs an upgrade once and saves its result", async () => {
    const sql = disk();
    await (await launch(sql)).notes.add({ text: "a" });
    expect((await (await launch(sql, 2)).notes.toArray())[0].text).toBe("A");
    const third = await launch(sql, 2);
    expect(await third.notes.where("text").equals("A").count()).toBe(1);
  });

  it("reports a failed write and copies everything once the disk works again", async () => {
    const sql = disk();
    const failed = vi.fn();
    const { notes } = await launch(sql, 1, failed);
    sql.broken = true;
    await notes.add({ text: "missed" });
    await vi.waitFor(() => expect(failed).toHaveBeenCalledOnce());
    sql.broken = false;
    await notes.add({ text: "saved" });
    await vi.waitFor(() => expect(sql.getAllSync("SELECT * FROM rows")).toHaveLength(2));
    expect((await (await launch(sql)).notes.toArray()).map((note) => note.text)).toEqual(["missed", "saved"]);
  });
});
