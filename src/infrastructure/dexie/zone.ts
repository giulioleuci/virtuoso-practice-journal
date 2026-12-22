/**
 * `async`/`await` for Hermes. Its native `await` does not go through the global `Promise`, so Dexie loses the
 * transaction and the live-query it was in at the first one. Babel compiles the `.ts` files into generators
 * run here (`babel.config.cjs`), where every step is resumed by `Dexie.Promise`, which carries them along.
 */
import Dexie from "dexie";

export function asyncInZone(body: (...args: any[]) => Generator<unknown, unknown, unknown>) {
  return function (this: unknown, ...args: unknown[]) {
    const steps = body.apply(this, args);
    return new Dexie.Promise((resolve, reject) => {
      const step = (move: "next" | "throw", input?: unknown) => {
        let result: IteratorResult<unknown, unknown>;
        try { result = steps[move](input); } catch (error) { return reject(error); }
        if (result.done) resolve(result.value);
        else Dexie.Promise.resolve(result.value).then((value) => step("next", value), (error) => step("throw", error));
      };
      step("next");
    });
  };
}
