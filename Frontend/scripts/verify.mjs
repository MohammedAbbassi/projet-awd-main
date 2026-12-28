import { chromium } from "playwright";
import { mkdirSync, writeFileSync } from "node:fs";

const BASE = process.env.VERIFY_BASE ?? "http://localhost:3000";
const EMAIL = process.env.VERIFY_EMAIL ?? "seller@esprit.tn";
const PASSWORD = process.env.VERIFY_PASSWORD ?? "password123";
const OUT = "verify-shots";
mkdirSync(OUT, { recursive: true });

const log = [];
const problems = [];
const say = (line) => {
  log.push(line);
  console.log(line);
};

function watch(page, label) {
  page.on("console", (msg) => {
    if (msg.type() === "error") problems.push(`[console:${label}] ${msg.text()}`);
  });
  page.on("pageerror", (err) => problems.push(`[pageerror:${label}] ${err.message}`));
  page.on("requestfailed", (req) => {
    const url = req.url();
    if (url.includes("localhost:8085") || url.startsWith(BASE)) {
      const reason = req.failure()?.errorText ?? "unknown";
      if (reason.includes("ERR_ABORTED")) return;
      problems.push(`[requestfailed:${label}] ${req.method()} ${url} :: ${reason}`);
    }
  });
  page.on("response", (res) => {
    const url = res.url();
    if (res.status() >= 400 && url.includes("localhost:8085")) {
      problems.push(`[http:${label}] ${res.status()} ${url}`);
    }
  });
}

async function settle(page) {
  await page.waitForLoadState("domcontentloaded");
  await page.waitForTimeout(1200);
}

const browser = await chromium.launch({ headless: true });
const context = await browser.newContext({ viewport: { width: 1440, height: 950 } });
const page = await context.newPage();
watch(page, "global");

try {
  await page.goto(`${BASE}/`, { waitUntil: "domcontentloaded", timeout: 20000 });
  await page.waitForTimeout(1500);
  await page.screenshot({ path: `${OUT}/landing.png` });
  const hero = await page.locator("h1").first().innerText({ timeout: 8000 });
  say(`landing h1: ${hero.replace(/\s+/g, " ").slice(0, 90)}`);

  await page.goto(`${BASE}/login`, { waitUntil: "domcontentloaded", timeout: 20000 });
  await page.waitForTimeout(600);
  await page.fill("#email", EMAIL);
  await page.fill("#password", PASSWORD);
  await page.click('button[type="submit"]');
  await page.waitForURL("**/app", { timeout: 20000 });
  await settle(page);
  await page.screenshot({ path: `${OUT}/dashboard.png` });
  say("login ok");

  const routes = [
    ["/app", "Tableau de bord"],
    ["/app/analytics", "Analytique"],
    ["/app/campaigns", "Marketing"],
    ["/app/campaigns/1", "Campagne"],
    ["/app/publications", "Marketing"],
    ["/app/accounts", "Marketing"],
    ["/app/copilot", "Copilote"],
    ["/app/orders", "Commerce"],
    ["/app/inventory", "Commerce"],
    ["/app/products", "Commerce"],
    ["/app/settings", "Compte"],
  ];

  for (const [route, eyebrow] of routes) {
    await page.goto(`${BASE}${route}`, { waitUntil: "domcontentloaded", timeout: 20000 });
    await settle(page);
    const name = route === "/app" ? "dashboard" : route.replaceAll("/", "_").replace(/^_/, "");
    await page.screenshot({ path: `${OUT}/${name}.png` });
    const body = await page.locator("body").innerText();
    if (/^Tableau de bord$/.test(eyebrow)) {
      say(`route ${route} rendered (${body.length} chars)`);
      continue;
    }
    const matched = body.toLowerCase().includes(eyebrow.toLowerCase());
    if (!matched) problems.push(`[missing-eyebrow] ${route} expected "${eyebrow}"`);
    say(`route ${route} ${matched ? "ok" : "MISSING EYEBROW"}`);
  }

  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto(`${BASE}/`, { waitUntil: "domcontentloaded", timeout: 20000 });
  await page.waitForTimeout(1000);
  await page.screenshot({ path: `${OUT}/mobile-landing.png` });
  await page.goto(`${BASE}/app`, { waitUntil: "domcontentloaded", timeout: 20000 });
  await settle(page);
  await page.screenshot({ path: `${OUT}/mobile-dashboard.png` });
  const overflow = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  if (overflow > 2) problems.push(`[overflow-mobile] horizontal scroll ${overflow}px on /app`);
  say(`mobile overflow: ${overflow}px`);

  await page.setViewportSize({ width: 834, height: 1112 });
  await page.goto(`${BASE}/app/orders`, { waitUntil: "domcontentloaded", timeout: 20000 });
  await settle(page);
  await page.screenshot({ path: `${OUT}/tablet-orders.png` });
  say("tablet orders captured");
} catch (error) {
  problems.push(`[script] ${error.message}`);
  say(`script error: ${error.message}`);
} finally {
  await browser.close();
}

say("");
if (problems.length === 0) {
  say("CLEAN: no console errors, no failed gateway calls, no missing eyebrows, no mobile overflow.");
} else {
  say(`${problems.length} problem(s):`);
  for (const problem of [...new Set(problems)]) say(` - ${problem}`);
}
writeFileSync(`${OUT}/report.txt`, log.join("\n"));
process.exit(problems.length === 0 ? 0 : 1);
