import { afterEach, expect, test } from "vitest";
import { demoApi } from "./demoApi.js";

afterEach(() => sessionStorage.clear());

const asha = { role: "CUSTOMER", userId: 2, username: "asha" };
const send = (amount, requestId) =>
  demoApi("/transfers", { method: "POST", body: { requestId, fromAccount: "100000000001", toAccount: "100000000002", amount } }, asha);

test("demo transfer moves 5000 once and returns a reference", async () => {
  const first = await send(5000, "a");
  const again = await send(5000, "a");
  expect(first.reference).toMatch(/^TXN/);
  expect(again.reference).toBe(first.reference);
  expect((await demoApi("/accounts", {}, asha))[0].balance).toBe(20000);
});

test("demo refuses an overdraft and customer access to admin data", async () => {
  await expect(send(999999, "b")).rejects.toThrow("Insufficient balance");
  await expect(demoApi("/accounts/admin/all", {}, asha)).rejects.toThrow("Only the bank");
});
