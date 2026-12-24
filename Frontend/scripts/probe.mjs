import { chromium } from "playwright";

const BASE = "http://localhost:3000";
const browser = await chromium.launch({ headless: true });
const ctx = await browser.newContext({ viewport: { width: 1440, height: 950 } });
const page = await ctx.newPage();
page.on("pageerror", (e) => console.log("PAGEERROR:", e.message));
page.on("console", (m) => { if (m.type() === "error") console.log("CONSOLE:", m.text()); });

await page.goto(`${BASE}/login`, { waitUntil: "domcontentloaded" });
await page.waitForTimeout(500);
await page.fill("#email", "seller@esprit.tn");
await page.fill("#password", "password123");
await page.click('button[type="submit"]');
await page.waitForURL("**/app", { timeout: 20000 });
await page.waitForTimeout(4000);
console.log("--- /app body ---");
console.log((await page.locator("body").innerText()).slice(0, 400));

for (const route of ["/app/analytics", "/app/orders", "/app/settings"]) {
  await page.goto(`${BASE}${route}`, { waitUntil: "domcontentloaded" });
  await page.waitForTimeout(4000);
  const text = await page.locator("body").innerText();
  console.log(`--- ${route} (${text.length} chars) ---`);
  console.log(text.slice(0, 300));
  await page.screenshot({ path: `verify-shots/probe${route.replaceAll("/", "_")}.png` });
}
await browser.close();
