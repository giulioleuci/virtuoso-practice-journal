/** What Hermes on Android lacks and the app uses. `Intl` covers only what is asked of it: the four app languages, days. */
type Lang = "en" | "it" | "es" | "de";
const lang = (locale: string) => locale.slice(0, 2) as Lang;

const AND: Record<Lang, string> = { en: "and", it: "e", es: "y", de: "und" };

export class ListFormat {
  private readonly lang: Lang;
  constructor(locale: string) { this.lang = lang(locale); }
  format(items: string[]): string {
    if (items.length < 2) return items.join("");
    const head = items.slice(0, -1).join(", "), last = items[items.length - 1];
    // English keeps its serial comma; Spanish says "e" before an "i" sound, Italian "ed" before an "e".
    const and = this.lang === "es" && /^h?i(?![aeo])/i.test(last) ? "e" : AND[this.lang];
    return `${head}${this.lang === "en" && items.length > 2 ? "," : ""} ${and} ${last}`;
  }
}

const DAYS: Record<Lang, { near: Record<number, string>; after: (n: number) => string; before: (n: number) => string }> = {
  en: { near: { [-1]: "yesterday", 0: "today", 1: "tomorrow" }, after: (n) => `in ${n} days`, before: (n) => `${n} days ago` },
  it: { near: { [-2]: "l’altro ieri", [-1]: "ieri", 0: "oggi", 1: "domani", 2: "dopodomani" }, after: (n) => `tra ${n} giorni`, before: (n) => `${n} giorni fa` },
  es: { near: { [-2]: "anteayer", [-1]: "ayer", 0: "hoy", 1: "mañana", 2: "pasado mañana" }, after: (n) => `dentro de ${n} días`, before: (n) => `hace ${n} días` },
  de: { near: { [-2]: "vorgestern", [-1]: "gestern", 0: "heute", 1: "morgen", 2: "übermorgen" }, after: (n) => `in ${n} Tagen`, before: (n) => `vor ${n} Tagen` },
};

export class RelativeTimeFormat {
  private readonly lang: Lang;
  constructor(locale: string) { this.lang = lang(locale); }
  format(days: number, _unit: "day"): string {
    const words = DAYS[this.lang];
    return words.near[days] ?? (days > 0 ? words.after(days) : words.before(-days));
  }
}

export function fillNativeGaps() {
  const intl = Intl as unknown as Record<string, unknown>;
  intl.ListFormat ??= ListFormat;
  intl.RelativeTimeFormat ??= RelativeTimeFormat;
  const array = Array.prototype as unknown as Record<string, unknown>;
  const method = (name: string, value: unknown) => { if (!array[name]) Object.defineProperty(Array.prototype, name, { value, writable: true, configurable: true }); };
  method("toSorted", function (this: unknown[], compare?: (a: unknown, b: unknown) => number) { return this.slice().sort(compare); });
  method("toReversed", function (this: unknown[]) { return this.slice().reverse(); });
}
