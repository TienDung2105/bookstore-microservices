import { chromium } from "playwright";
import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";

const browser = await chromium.launch({
  channel: process.env.CHROME_CHANNEL || "chrome",
});
try {
  const page = await browser.newPage({
    baseURL: process.env.WEB_URL || "http://127.0.0.1:5173",
  });
  const errors = [];
  page.on("pageerror", (e) => errors.push(e.message));
  page.setDefaultTimeout(10000);
  const fill = (name, value) =>
    page.locator('[name="' + name + '"]').fill(value);
  const click = (name) =>
    page.getByRole("button", { name, exact: true }).click();
  for (const width of [1280, 390]) {
    await page.setViewportSize({ width, height: 840 });
    await page.goto("/");
    await page.locator("article a").first().waitFor();
    assert(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    );
  }
  await fill("q", "Mắt biếc");
  await click("Tìm kiếm");
  await page
    .locator("article a")
    .filter({ hasText: "Mắt biếc" })
    .first()
    .click();
  await click("Thêm vào giỏ");
  await page.waitForURL("**/login");
  console.log("Catalog and login redirect OK");
  if (process.env.TEST_DEMO === "1") {
    const email = "react-" + randomUUID() + "@example.com",
      password = "Demo9" + randomUUID();
    await page.getByText("Tạo tài khoản").click();
    await fill("email", email);
    await fill("password", password);
    await fill("confirmPassword", password);
    await click("Đăng ký");
    await fill("identifier", email);
    await fill("password", password);
    await click("Đăng nhập");
    await page.waitForURL("**/books/*");
    await click("Yêu thích Mắt biếc");
    await click("Bỏ yêu thích Mắt biếc");
    await click("Thêm vào giỏ");
    await page.getByText("Đã thêm vào giỏ hàng").waitFor();
    await page.goto("/cart");
    await click("Tăng số lượng");
    await page.locator(".quantity").filter({ hasText: "2" }).waitFor();
    await click("Xem trước đơn hàng");
    await fill("recipientName", "Kiểm thử giao diện");
    await fill("recipientPhone", "0900000000");
    await fill("shippingAddress", "Địa chỉ kiểm thử nội bộ");
    await page.getByRole("button", { name: /Đặt hàng/ }).click();
    page.on("dialog", (dialog) => dialog.accept());
    await click("Hủy đơn hàng");
    await page
      .getByText(/Đã hủy/)
      .first()
      .waitFor();
    await page.goto("/admin/books");
    await page.getByText(/không có quyền quản trị/).waitFor();
    console.log(
      "Registration, favorites, cart, COD, cancellation and role guard OK",
    );
  }
  assert.deepEqual(errors, []);
} finally {
  await browser.close();
}
