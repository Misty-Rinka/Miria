import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import {
  formatWakeupTopic,
  buildFcmPayload,
  createServiceAccountJwt,
  sendTopicWakeup
} from "./fcm-wakeup.mjs";

test("formatWakeupTopic pads and wraps UTC hours cleanly", () => {
  assert.equal(formatWakeupTopic(0), "wake_h00");
  assert.equal(formatWakeupTopic(8), "wake_h08");
  assert.equal(formatWakeupTopic(23), "wake_h23");
  assert.equal(formatWakeupTopic(24), "wake_h00");
  assert.equal(formatWakeupTopic(-1), "wake_h23");
});

test("buildFcmPayload is high-priority and strictly data-only", () => {
  const body = buildFcmPayload("wake_h00", "2027-01-02T00:00:00.000Z");
  assert.equal(body.message.topic, "wake_h00");
  assert.equal(body.message.android.priority, "high");
  assert.equal(body.message.notification, undefined);
  assert.equal(body.message.data.type, "proactive_wakeup");
  assert.equal(body.message.data.slot, "wake_h00");
});

test("sendTopicWakeup signs RS256 JWT, exchanges OAuth token, and calls FCM HTTP v1", async () => {
  const { privateKey } = crypto.generateKeyPairSync("rsa", { modulusLength: 2048 });
  const pem = privateKey.export({ type: "pkcs8", format: "pem" }).toString();
  const sa = {
    project_id: "miria-app-test",
    client_email: "fcm-sender@miria-app-test.iam.gserviceaccount.com",
    private_key: pem,
    token_uri: "https://mock.oauth/token"
  };

  const jwt = createServiceAccountJwt(sa, 1700000000);
  assert.equal(jwt.split(".").length, 3);

  const calls = [];
  const fakeFetch = async (url, init) => {
    calls.push({ url, init });
    if (url === "https://mock.oauth/token") {
      return { ok: true, status: 200, json: async () => ({ access_token: "ya29.mock" }) };
    }
    return { ok: true, status: 200, text: async () => JSON.stringify({ name: "projects/miria-app-test/messages/123" }) };
  };

  const res = await sendTopicWakeup({
    serviceAccount: sa,
    utcHour: 13,
    fcmBaseUrl: "https://mock.fcm",
    fetchImpl: fakeFetch
  });

  assert.equal(res.topic, "wake_h13");
  assert.equal(calls.length, 2);
  assert.equal(calls[1].url, "https://mock.fcm/v1/projects/miria-app-test/messages:send");
  assert.equal(calls[1].init.headers.Authorization, "Bearer ya29.mock");
  const sentBody = JSON.parse(calls[1].init.body);
  assert.equal(sentBody.message.topic, "wake_h13");
  assert.equal(sentBody.message.data.type, "proactive_wakeup");
});
