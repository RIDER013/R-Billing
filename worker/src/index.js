import { createRemoteJWKSet, jwtVerify } from "jose";

const FIREBASE_KEYS = createRemoteJWKSet(new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"));
const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET,POST,OPTIONS",
  "Access-Control-Allow-Headers": "Authorization,Content-Type,Razorpay-Signature",
  "Content-Type": "application/json; charset=utf-8"
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: CORS_HEADERS });
}
function hex(buffer) {
  return [...new Uint8Array(buffer)].map(x => x.toString(16).padStart(2, "0")).join("");
}
async function hmacSha256(secret, message) {
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  return hex(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(message)));
}
function safeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let out = 0;
  for (let i = 0; i < a.length; i++) out |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return out === 0;
}
async function requireUser(request, env) {
  const projectId = env.FIREBASE_PROJECT_ID;
  if (!projectId || projectId.startsWith("REPLACE_WITH_")) throw new Error("Worker FIREBASE_PROJECT_ID is not configured");
  const token = request.headers.get("Authorization")?.replace(/^Bearer\s+/i, "");
  if (!token) throw new Error("Missing Firebase ID token");
  const { payload } = await jwtVerify(token, FIREBASE_KEYS, {
    issuer: `https://securetoken.google.com/${projectId}`,
    audience: projectId
  });
  if (!payload.sub || payload.user_id !== payload.sub) throw new Error("Invalid Firebase user");
  return payload.sub;
}
async function razorpay(env, path, init = {}) {
  if (!env.RAZORPAY_KEY_ID || !env.RAZORPAY_KEY_SECRET) throw new Error("Razorpay test keys are not configured");
  const auth = btoa(`${env.RAZORPAY_KEY_ID}:${env.RAZORPAY_KEY_SECRET}`);
  const response = await fetch(`https://api.razorpay.com/v1/${path}`, {
    ...init,
    headers: { Authorization: `Basic ${auth}`, "Content-Type": "application/json", ...(init.headers || {}) }
  });
  const body = await response.json();
  if (!response.ok) throw new Error(body.error?.description || "Razorpay request failed");
  return body;
}
async function handle(request, env) {
  const url = new URL(request.url);
  if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS_HEADERS });
  if (request.method === "GET" && url.pathname === "/health") return json({ ok: true, service: "r-billing-api", gst: "not_configured" });

  if (request.method === "POST" && url.pathname === "/razorpay/webhook") {
    const raw = await request.text();
    const signature = request.headers.get("X-Razorpay-Signature") || "";
    if (!env.RAZORPAY_WEBHOOK_SECRET) return json({ error: "Webhook secret not configured" }, 503);
    const expected = await hmacSha256(env.RAZORPAY_WEBHOOK_SECRET, raw);
    if (!safeEqual(signature, expected)) return json({ error: "Invalid webhook signature" }, 400);
    let event;
    try { event = JSON.parse(raw); }
    catch { return json({ error: "Invalid webhook JSON body" }, 400); }
    if (!event || typeof event !== "object" || Array.isArray(event)) return json({ error: "Invalid webhook payload" }, 400);
    const eventId = request.headers.get("X-Razorpay-Event-Id") || crypto.randomUUID();
    if (!env.DB) return json({ error: "D1 database binding is required to process webhooks" }, 503);
    if (!request.headers.get("X-Razorpay-Event-Id")?.trim()) {
      return json({ error: "Missing Razorpay event ID" }, 400);
    }
    {
      const existing = await env.DB.prepare("SELECT event_id FROM webhook_events WHERE event_id=?")
        .bind(eventId).first();
      if (existing) return json({ received: true, duplicate: true });
      const payment = event.payload?.payment?.entity;
      if (payment?.id && payment?.order_id) {
        const order = await env.DB.prepare("SELECT amount_paise,currency FROM payment_orders WHERE razorpay_order_id=?")
          .bind(payment.order_id).first();
        if (order && payment.status === "captured" &&
            Number(payment.amount) === Number(order.amount_paise) && payment.currency === order.currency) {
          // Failed/authorized attempts do not close an order: Razorpay may retry
          // another payment attempt against the same order. Only capture is final.
          await env.DB.prepare("UPDATE payment_orders SET payment_id=?,payment_status='captured',updated_at=? WHERE razorpay_order_id=? AND payment_status != 'captured'")
            .bind(payment.id, Date.now(), payment.order_id).run();
        }
      }
      // Record the event only after payment processing succeeds. If D1 fails
      // above, Razorpay can retry instead of being blocked by a premature
      // deduplication record.
      await env.DB.prepare("INSERT OR IGNORE INTO webhook_events (event_id,event_type,received_at) VALUES (?,?,?)")
        .bind(eventId, event.event || "unknown", Date.now()).run();
    }
    return json({ received: true });
  }

  let uid;
  try { uid = await requireUser(request, env); }
  catch (error) { return json({ error: error.message }, 401); }

  if (request.method === "POST" && url.pathname === "/razorpay/orders") {
    let input;
    try { input = await request.json(); }
    catch { return json({ error: "Invalid JSON body" }, 400); }
    if (!input || typeof input !== "object" || Array.isArray(input)) return json({ error: "Request body must be a JSON object" }, 400);
    const amount = Number(input.amountPaise);
    if (!Number.isSafeInteger(amount) || amount < 100 || amount > 100000000) return json({ error: "amountPaise must be a valid amount in paise" }, 400);
    if (!env.DB) return json({ error: "D1 database binding is required before creating payment orders" }, 503);
    const invoiceId = String(input.invoiceId || "").trim().slice(0, 80);
    if (!invoiceId) return json({ error: "invoiceId is required" }, 400);
    const receipt = `rb_${crypto.randomUUID().replaceAll("-", "").slice(0, 24)}`;
    const order = await razorpay(env, "orders", { method: "POST", body: JSON.stringify({ amount, currency: "INR", receipt, notes: { firebase_uid: uid, invoice_id: invoiceId } }) });
    await env.DB.prepare("INSERT INTO payment_orders (razorpay_order_id,user_id,invoice_id,amount_paise,currency,payment_status,created_at,updated_at) VALUES (?,?,?,?,?,?,?,?)")
      .bind(order.id, uid, invoiceId, amount, "INR", "created", Date.now(), Date.now()).run();
    return json({ orderId: order.id, amount: order.amount, currency: order.currency, keyId: env.RAZORPAY_KEY_ID });
  }

  if (request.method === "POST" && url.pathname === "/razorpay/verify") {
    let input;
    try { input = await request.json(); }
    catch { return json({ error: "Invalid JSON body" }, 400); }
    if (!input || typeof input !== "object" || Array.isArray(input)) return json({ error: "Request body must be a JSON object" }, 400);
    const { razorpay_order_id: orderId, razorpay_payment_id: paymentId, razorpay_signature: signature } = input;
    if (![orderId, paymentId, signature].every(v => typeof v === "string" && v.length > 0)) return json({ error: "Missing payment verification fields" }, 400);
    if (!env.DB) return json({ error: "D1 database binding is required for payment ownership verification" }, 503);
    const row = await env.DB.prepare("SELECT user_id,invoice_id,amount_paise,currency,payment_status,payment_id FROM payment_orders WHERE razorpay_order_id=?")
      .bind(orderId).first();
    if (!row || row.user_id !== uid) return json({ error: "Order not found for this user" }, 404);
    if (row.payment_status === "captured") {
      if (row.payment_id === paymentId) return json({ verified: true, paymentId, orderId, invoiceId: row.invoice_id, amountPaise: row.amount_paise, status: "captured" });
      return json({ error: "This order is already captured with another payment" }, 409);
    }
    const expected = await hmacSha256(env.RAZORPAY_KEY_SECRET, `${orderId}|${paymentId}`);
    if (!safeEqual(signature, expected)) return json({ error: "Invalid payment signature" }, 400);
    const payment = await razorpay(env, `payments/${encodeURIComponent(paymentId)}`);
    if (payment.order_id !== orderId || payment.status !== "captured") return json({ error: "Payment is not captured for this order" }, 409);
    if (Number(payment.amount) !== Number(row.amount_paise) || payment.currency !== row.currency) {
      return json({ error: "Captured payment amount or currency does not match the server order" }, 409);
    }
    const update = await env.DB.prepare("UPDATE payment_orders SET payment_id=?,payment_status='captured',updated_at=? WHERE razorpay_order_id=? AND user_id=? AND payment_status != 'captured'")
      .bind(paymentId, Date.now(), orderId, uid).run();
    if (Number(update.meta?.changes || 0) !== 1) {
      const latest = await env.DB.prepare("SELECT payment_id,payment_status FROM payment_orders WHERE razorpay_order_id=? AND user_id=?")
        .bind(orderId, uid).first();
      if (latest?.payment_status !== "captured" || latest.payment_id !== paymentId) {
        return json({ error: "Payment order changed during verification; retry verification." }, 409);
      }
    }
    return json({ verified: true, paymentId, orderId, invoiceId: row.invoice_id, amountPaise: row.amount_paise, status: "captured" });
  }

  if (request.method === "POST" && url.pathname === "/gst/einvoice") {
    return json({ status: "not_configured", mode: "placeholder", message: "Live GST e-invoice requires an authorised GSP/ASP account and backend credentials." }, 501);
  }
  if (request.method === "POST" && url.pathname === "/gst/ewaybill") {
    return json({ status: "not_configured", mode: "placeholder", message: "Live GST e-way bill requires an authorised GSP/ASP account and backend credentials." }, 501);
  }
  return json({ error: "Not found" }, 404);
}

export default {
  async fetch(request, env) {
    try { return await handle(request, env); }
    catch (error) {
      return json({ error: error.message || "Internal server error" }, 500);
    }
  }
};
