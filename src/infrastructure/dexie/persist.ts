/**
 * Keeps the Dexie database on the device. The app reads and writes an in-memory IndexedDB; every committed
 * transaction is copied into SQLite, and the memory database is rebuilt from it at launch.
 */
import Dexie, { type DBCore, type DBCoreMutateRequest, type Middleware } from "dexie";

/* eslint-disable @typescript-eslint/no-explicit-any */
// The IndexedDB globals come from `fake-indexeddb`; the DOM lib is deliberately off.
declare const indexedDB: any;
type IDBValidKey = string | number | unknown[];
type IDBDatabase = any;
type IDBRequest = any;
type IDBTransaction = any;

export interface Sql {
  execSync(source: string): void;
  runSync(source: string, ...params: (string | number)[]): unknown;
  getAllSync<T>(source: string): T[];
  withTransactionSync(task: () => void): void;
}

interface Schema {
  version: number;
  stores: { name: string; keyPath: string | string[]; autoIncrement: boolean; indexes: { name: string; keyPath: string | string[]; unique: boolean; multiEntry: boolean }[] }[];
}
/** One row to write (`value`) or remove (no `value`). */
interface Op { store: string; key: IDBValidKey; value?: unknown }

const done = <T>(request: IDBRequest) => new Promise<T>((resolve, reject) => { request.onsuccess = () => resolve(request.result); request.onerror = () => reject(request.error); });

function schemaOf(raw: IDBDatabase): Schema {
  const names: string[] = Array.from(raw.objectStoreNames);
  const transaction = raw.transaction(names, "readonly");
  return {
    version: raw.version,
    stores: names.map((name: string) => {
      const store = transaction.objectStore(name);
      return {
        name,
        keyPath: store.keyPath!,
        autoIncrement: store.autoIncrement,
        indexes: Array.from(store.indexNames as ArrayLike<string>).map((index) => { const i = store.index(index); return { name: index, keyPath: i.keyPath, unique: i.unique, multiEntry: i.multiEntry }; }),
      };
    }),
  };
}

/** Recreates the raw database as it was saved, so Dexie upgrades it from that version like any other. */
async function restore(name: string, schema: Schema, sql: Sql) {
  const request = indexedDB.open(name, schema.version);
  request.onupgradeneeded = () => {
    for (const s of schema.stores) {
      const store = request.result.createObjectStore(s.name, { keyPath: s.keyPath, autoIncrement: s.autoIncrement });
      for (const i of s.indexes) store.createIndex(i.name, i.keyPath, { unique: i.unique, multiEntry: i.multiEntry });
    }
  };
  const raw: any = await done<any>(request);
  const transaction = raw.transaction(schema.stores.map((s) => s.name), "readwrite");
  for (const row of sql.getAllSync<{ store: string; value: string }>("SELECT store, value FROM rows")) transaction.objectStore(row.store).put(JSON.parse(row.value));
  // Ids of deleted rows are never handed out again: move each key generator back up.
  for (const { name: meta, value } of sql.getAllSync<{ name: string; value: string }>("SELECT name, value FROM meta WHERE name LIKE 'next:%'")) {
    const config = schema.stores.find((s) => s.name === meta.slice(5));
    if (!config || typeof config.keyPath !== "string") continue;
    const store = transaction.objectStore(config.name);
    const key = Number(value);
    const existing = store.count(key);
    existing.onsuccess = () => { if (!existing.result) { store.put({ [config.keyPath as string]: key }); store.delete(key); } };
  }
  await new Promise<void>((resolve, reject) => { transaction.oncomplete = () => resolve(); transaction.onerror = transaction.onabort = () => reject(transaction.error); });
  raw.close();
}

function write(sql: Sql, ops: Op[]) {
  const next = new Map<string, number>();
  for (const { store, key, value } of ops) {
    if (value === undefined) sql.runSync("DELETE FROM rows WHERE store = ? AND key = ?", store, JSON.stringify(key));
    else {
      sql.runSync("INSERT OR REPLACE INTO rows VALUES (?, ?, ?)", store, JSON.stringify(key), JSON.stringify(value));
      if (typeof key === "number") next.set(store, Math.max(key, next.get(store) ?? 0));
    }
  }
  for (const [store, key] of next) sql.runSync("INSERT INTO meta VALUES (?, ?) ON CONFLICT(name) DO UPDATE SET value = MAX(CAST(value AS INTEGER), CAST(excluded.value AS INTEGER))", `next:${store}`, key);
}

/** Records what each mutation changed and hands it over when its transaction commits. */
function mirror(flush: (ops: Op[]) => void, active: () => boolean): Middleware<DBCore> {
  const pending = new WeakMap<object, Op[]>();
  const record = (trans: IDBTransaction, ops: Op[]) => {
    let list = pending.get(trans);
    if (!list) {
      pending.set(trans, (list = []));
      const committed = list;
      trans.addEventListener("complete", () => flush(committed));
    }
    for (const op of ops) list.push(op);
  };
  return {
    stack: "dbcore",
    name: "persist",
    create: (core) => ({
      ...core,
      table(store) {
        const table = core.table(store);
        const pk = table.schema.primaryKey;
        return {
          ...table,
          async mutate(request: DBCoreMutateRequest) {
            if (!active()) return table.mutate(request);
            const trans = request.trans as unknown as IDBTransaction;
            if (request.type === "add" || request.type === "put") {
              const result = await table.mutate({ ...request, wantResults: true });
              record(trans, request.values.flatMap((value, index) => {
                if (result.failures[index]) return [];
                const key = result.results![index];
                return [{ store, key, value: typeof pk.keyPath === "string" ? { ...value, [pk.keyPath]: key } : value }];
              }));
              return result;
            }
            const keys = request.type === "delete"
              ? request.keys
              : (await table.query({ trans: request.trans, values: false, query: { index: pk, range: request.range } })).result;
            const result = await table.mutate(request);
            record(trans, keys.map((key) => ({ store, key })));
            return result;
          },
        };
      },
    }),
  };
}

/** Loads `db` from `sql` and from then on copies every committed change back. Call once, before the first query. */
export async function persist(db: Dexie, sql: Sql, onFailure: (error: unknown) => void) {
  sql.execSync("CREATE TABLE IF NOT EXISTS rows (store TEXT, key TEXT, value TEXT NOT NULL, PRIMARY KEY (store, key)); CREATE TABLE IF NOT EXISTS meta (name TEXT PRIMARY KEY, value TEXT)");
  const [saved] = sql.getAllSync<{ value: string }>("SELECT value FROM meta WHERE name = 'schema'");
  const schema = saved && (JSON.parse(saved.value) as Schema);
  if (schema) await restore(db.name, schema, sql);

  let active = false;
  let stale = false;
  const snapshot = async () => {
    const dump = await db.transaction("r", db.tables, () => Promise.all(db.tables.map(async (table) => ({ table, rows: await table.toArray(), keys: await table.toCollection().primaryKeys() }))));
    const current = schemaOf(db.backendDB());
    sql.withTransactionSync(() => {
      sql.execSync("DELETE FROM rows");
      write(sql, dump.flatMap(({ table, rows, keys }) => rows.map((value, i) => ({ store: table.name, key: keys[i] as IDBValidKey, value }))));
      sql.runSync("INSERT OR REPLACE INTO meta VALUES ('schema', ?)", JSON.stringify(current));
    });
    stale = false;
  };
  db.use(mirror((ops) => {
    try {
      sql.withTransactionSync(() => write(sql, ops));
      // A failed write left SQLite behind: once one succeeds again, copy everything.
      if (stale) void snapshot().catch(onFailure);
    } catch (error) {
      stale = true;
      onFailure(error);
    }
  }, () => active));
  await db.open();
  // First launch, or an upgrade rewrote rows before mirroring started.
  if (schema?.version !== db.backendDB().version) await snapshot();
  active = true;
}
