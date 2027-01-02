import crypto from "node:crypto";

export function formatWakeupTopic(utcHour) {
  const h = ((Number(utcHour) % 24) + 24) % 24;
  return `wake_h${String(h).padStart(2, "0")}`;
}

export function buildFcmPayload(topic, nowIso = new Date().toISOString()) {
  // Data-only high-priority payload (no 'notification' block so the app decides locally
  // whether to notify after applying quiet hours, daily caps, and on-device generation).
  return {
    message: {
      topic,
      android: {
        priority: "high",
        ttl: "3600s"
      },
      data: {
        type: "proactive_wakeup",
        slot: topic,
        sent_at_utc: nowIso
      }
    }
  };
}

function base64Url(input) {
  return Buffer.from(input)
    .toString("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
}

export function createServiceAccountJwt(serviceAccount, nowEpochSec = Math.floor(Date.now() / 1000)) {
  const header = base64Url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = base64Url(JSON.stringify({
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: serviceAccount.token_uri || "https://oauth2.googleapis.com/token",
    iat: nowEpochSec,
    exp: nowEpochSec + 3600
  }));
  const signingInput = `${header}.${claim}`;
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(signingInput);
  signer.end();
  const signature = base64Url(signer.sign(serviceAccount.private_key));
  return `${signingInput}.${signature}`;
}

export async function sendTopicWakeup({
  serviceAccount,
  utcHour,
  tokenEndpoint = serviceAccount.token_uri || "https://oauth2.googleapis.com/token",
  fcmBaseUrl = "https://fcm.googleapis.com",
  fetchImpl = fetch
}) {
  if (!serviceAccount?.project_id || !serviceAccount?.client_email || !serviceAccount?.private_key) {
    throw new Error("Invalid FCM_SERVICE_ACCOUNT JSON: missing project_id, client_email, or private_key");
  }
  const topic = formatWakeupTopic(utcHour);
  const assertion = createServiceAccountJwt(serviceAccount);

  const tokenRes = await fetchImpl(tokenEndpoint, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion
    })
  });
  if (!tokenRes.ok) {
    const errText = await tokenRes.text();
    throw new Error(`OAuth token exchange failed (${tokenRes.status}): ${errText}`);
  }
  const { access_token: accessToken } = await tokenRes.json();

  const payload = buildFcmPayload(topic);
  const url = `${fcmBaseUrl.replace(/\/$/, "")}/v1/projects/${serviceAccount.project_id}/messages:send`;
  const fcmRes = await fetchImpl(url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json"
    },
    body: JSON.stringify(payload)
  });
  const responseText = await fcmRes.text();
  if (!fcmRes.ok) {
    throw new Error(`FCM HTTP v1 send failed (${fcmRes.status}): ${responseText}`);
  }
  return { topic, response: JSON.parse(responseText) };
}

// CLI entry point
if (import.meta.url === `file://${process.argv[1]}`) {
  const raw = process.env.FCM_SERVICE_ACCOUNT;
  if (!raw) {
    console.error("FCM_SERVICE_ACCOUNT environment variable is required");
    process.exit(1);
  }
  const serviceAccount = JSON.parse(raw);
  const override = process.env.UTC_HOUR_OVERRIDE;
  const utcHour = override !== undefined && override !== "" ? Number(override) : new Date().getUTCHours();
  const result = await sendTopicWakeup({ serviceAccount, utcHour });
  console.log(`Sent FCM wake-up ping to topic ${result.topic}: ${result.response.name || "ok"}`);
}
