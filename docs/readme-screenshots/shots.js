// Retakes every README screenshot: run it with the Playwright MCP `browser_run_code_unsafe` (filename) while `npm run dev` serves :8080.
// Use a fresh origin (127.0.0.1, not localhost): it loads docs/readme-screenshots/fixture.json through load.mjs and replaces that origin's data.
async (page) => {
  const base = "http://127.0.0.1:8080";
  const out = "docs/readme-screenshots/";
  const quiet = async () => { await page.addStyleTag({ content: "::-webkit-scrollbar{display:none}" }); await page.waitForTimeout(1800); await page.evaluate(() => document.activeElement?.blur()); };
  const shot = async (name) => { await page.waitForTimeout(400); await page.screenshot({ path: out + name + ".png", scale: "css", type: "png" }); };
  await page.setViewportSize({ width: 412, height: 915 });
  await page.goto(base + "/metronome");
  await page.evaluate(async () => { await (await import("/docs/readme-screenshots/load.mjs?v=" + Date.now())).default(); });
  const ids = await page.evaluate(async () => {
    const { db } = await import("/src/infrastructure/dexie/db.ts");
    const today = new Date().toLocaleDateString("sv");
    const series = await db.tasks.filter((t) => t.title === "Ballade — first theme (slow, voicing)" && !!t.recurrence).first();
    const merge = await db.tasks.filter((t) => /Intro \+ First theme \(slow run-through\)/.test(t.title) && t.date === today).first();
    return { series: series.id, merge: merge.id };
  });
  await page.goto(base + "/"); await quiet();
  await shot("today");
  const li = page.locator("[role=status]", { hasText: "Last time" }).first().locator("xpath=ancestor::li[1]");
  await li.evaluate((el) => { el.scrollIntoView({ block: "start" }); window.scrollBy(0, -30); });
  await shot("methods-hint");
  await page.goto(base + "/library"); await quiet(); await shot("library");
  await page.goto(base + "/tasks/routines/edit/" + (await page.evaluate(async () => (await (await import("/src/infrastructure/dexie/db.ts")).db.studyRoutines.filter((r) => /Adaptive workshop/.test(r.name ?? "")).first()).id))); await quiet(); await shot("routine");
  await page.goto(base + "/metronome"); await quiet(); await shot("metronome");
  // Practice mode on the series task: hint dismissed for the plain shot, then methods + outcome, then the history sheet.
  await page.goto(base + "/?practice=" + ids.series); await quiet();
  const dlg = page.getByRole("dialog");
  await dlg.locator("[role=status]", { hasText: "Last time" }).getByRole("button", { name: "Ignore" }).click();
  await page.evaluate(() => document.activeElement?.blur()); await shot("practice");
  await dlg.locator("button[aria-pressed]", { hasText: "Hands apart" }).click();
  await dlg.getByRole("tab", { name: /Outcome/ }).click();
  await dlg.getByRole("button", { name: "With methods" }).click();
  await dlg.getByRole("button", { name: "3 — Fairly secure" }).click();
  await page.evaluate(() => document.activeElement?.blur()); await shot("methods-practice");
  await dlg.getByRole("button", { name: /Last sessions/ }).click();
  await page.waitForTimeout(600); await page.evaluate(() => document.activeElement?.blur()); await shot("recent-sessions");
  // Subtask merge offered once both sections hold their target, then applied.
  await page.goto(base + "/?practice=" + ids.merge); await quiet();
  const hint = dlg.locator("[role=status]", { hasText: "together" });
  await hint.waitFor({ timeout: 5000 });
  await page.evaluate(() => document.activeElement?.blur()); await shot("merge-hint");
  await hint.getByRole("button").first().click();
  await page.waitForTimeout(6500); await page.evaluate(() => document.activeElement?.blur()); await shot("merge-done");
  return ids;
}
