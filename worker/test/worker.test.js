import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

const env = {};

test("health endpoint reports the Worker is reachable", async () => {
  const response = await worker.fetch(new Request("https://example.test/health"), env);
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { ok: true, service: "r-billing-api", gst: "placeholder" });
});

test("CORS preflight is handled without authentication", async () => {
  const response = await worker.fetch(new Request("https://example.test/razorpay/orders", { method: "OPTIONS" }), env);
  assert.equal(response.status, 204);
  assert.equal(response.headers.get("Access-Control-Allow-Methods"), "GET,POST,OPTIONS");
});

test("Razorpay order creation rejects requests without Firebase authentication", async () => {
  const response = await worker.fetch(new Request("https://example.test/razorpay/orders", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ amountPaise: 10000, invoiceId: "123" })
  }), env);
  assert.equal(response.status, 401);
  assert.match((await response.json()).error, /Firebase ID token/);
});

test("Razorpay webhook fails closed when its secret is not configured", async () => {
  const response = await worker.fetch(new Request("https://example.test/razorpay/webhook", {
    method: "POST",
    body: JSON.stringify({ event: "payment.captured" })
  }), env);
  assert.equal(response.status, 503);
  assert.match((await response.json()).error, /Webhook secret not configured/);
});
