/** The language's own weekday name (cutting "Dienstag" to "Die" is wrong); 2024-01-07 is a Sunday. */
export const weekdayName = (day: number, lang: string, weekday: "short" | "long" | "narrow" = "short") =>
  new Date(Date.UTC(2024, 0, 7 + day)).toLocaleDateString(lang, { weekday, timeZone: "UTC" });
