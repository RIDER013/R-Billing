import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

const env = {};

test("health endpoint reports the Worker is reachable", async () => {
  const response = await worker.fetch(new Request("https://example.test/health"), env);
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { ok: true, service: "r-billing-api", gst: "not_configured" });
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

test("Razorpay webhook rejects a missing event ID", async () => {
  const body = JSON.stringify({ event: "payment.captured" });
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode("test-secret"), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const signature = [...new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(body)))]
    .map(value => value.toString(16).padStart(2, "0")).join("");
  const DB = { prepare() { return { bind() { return { async run() { return { meta: { changes: 1 } }; } }; } }; } };
  const response = await worker.fetch(new Request("https://example.test/razorpay/webhook", {
    method: "POST",
    headers: { "X-Razorpay-Signature": signature },
    body
  }), { RAZORPAY_WEBHOOK_SECRET: "test-secret", DB });
  assert.equal(response.status, 400);
  assert.match((await response.json()).error, /event ID/);
});

test("Razorpay webhook rejects an invalid signature before database access", async () => {
  const response = await worker.fetch(new Request("https://example.test/razorpay/webhook", {
    method: "POST",
    headers: { "X-Razorpay-Signature": "bad", "X-Razorpay-Event-Id": "evt-1" },
    body: JSON.stringify({ event: "payment.captured" })
  }), { RAZORPAY_WEBHOOK_SECRET: "test-secret", DB: {} });
  assert.equal(response.status, 400);
  assert.match((await response.json()).error, /Invalid webhook signature/);
});

test("Razorpay webhook acknowledges duplicate event IDs without processing twice", async () => {
  const body = JSON.stringify({ event: "payment.captured", payload: {} });
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode("test-secret"), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const signature = [...new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(body)))]
    .map(value => value.toString(16).padStart(2, "0")).join("");
  let databaseWrites = 0;
  const DB = {
    prepare(sql) {
      return { bind() {
        return {
          async first() { return sql.startsWith("SELECT event_id") ? { event_id: "evt-duplicate" } : null; },
          async run() { databaseWrites++; return { meta: { changes: 1 } }; }
        };
      } };
    }
  };
  const response = await worker.fetch(new Request("https://example.test/razorpay/webhook", {
    method: "POST",
    headers: { "X-Razorpay-Signature": signature, "X-Razorpay-Event-Id": "evt-duplicate" },
    body
  }), { RAZORPAY_WEBHOOK_SECRET: "test-secret", DB });
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { received: true, duplicate: true });
  assert.equal(databaseWrites, 0);
});
