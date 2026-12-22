import "fake-indexeddb/auto";
import Dexie, { type Table } from "dexie";
import { expect, it } from "vitest";
import { asyncInZone } from "./zone";

// What Babel emits for an `async` function, written by hand: the transaction must survive every step.
it("keeps the transaction across awaits and rolls back on a throw", async () => {
  const db = new Dexie("zone") as Dexie & { rows: Table<{ id?: number }, number> };
  db.version(1).stores({ rows: "++id" });
  const add = asyncInZone(function* (fail: boolean) {
    const trans = Dexie.currentTransaction;
    yield db.rows.add({});
    yield null;
    expect(Dexie.currentTransaction).toBe(trans);
    yield db.rows.add({});
    if (fail) throw new Error("no");
    return yield db.rows.count();
  });
  await expect(db.transaction("rw", db.rows, () => add(false))).resolves.toBe(2);
  await expect(db.transaction("rw", db.rows, () => add(true))).rejects.toThrow("no");
  await expect(db.rows.count()).resolves.toBe(2);
});
