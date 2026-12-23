// Optional local check. Install frontend dependencies and Google Chrome first.
import { chromium } from "../../frontend/node_modules/playwright/index.mjs";
const browser = await chromium.launch({ channel: "chrome" });
const page = await browser.newPage();
const errors = [];
page.on("pageerror", (e) => errors.push(e.message));
try {
  for (let attempt = 0; attempt < 90; attempt++) {
    const ready = await page.request
      .get("http://127.0.0.1:19120/ready")
      .catch(() => null);
    if (ready?.ok()) break;
    await new Promise((resolve) => setTimeout(resolve, 1000));
  }
  await page.goto("http://127.0.0.1:19120/swagger-ui/index.html");
  await page.waitForFunction(
    () =>
      window.ui?.getSystem().specSelectors.specJson().get("paths")?.size > 0,
    {},
    { timeout: 90000 },
  );
  const count = await page.evaluate(() =>
    Object.values(
      window.ui.getSystem().specSelectors.specJson().toJS().paths,
    ).reduce(
      (n, p) =>
        n +
        Object.keys(p).filter((k) =>
          ["get", "post", "put", "patch", "delete"].includes(k),
        ).length,
      0,
    ),
  );
  if (count !== 56) throw new Error("Expected 56 operations, got " + count);
  await page.locator(".opblock-tag").first().click();
  await page.locator(".opblock").first().waitFor();
  await page
    .getByRole("button", { name: /Authorize/ })
    .first()
    .click();
  await page.locator(".dialog-ux input").waitFor();
  if (errors.length) throw new Error(errors.join("\n"));
  console.log("Swagger browser OK", count, "operations and JWT dialog");
} finally {
  await browser.close();
}
