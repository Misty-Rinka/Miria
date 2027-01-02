# Miria Free FCM Cloud Wake-Up Setup (Firebase Spark Plan)

Miria v0.15.0 uses **100% free** infrastructure for reliable proactive wake-up pings even under Android Doze mode:
- **Firebase Spark plan (free, no billing required)** — Firebase Cloud Messaging (FCM) only.
- **GitHub Actions hourly cron (free)** — sends high-priority, data-only pings to UTC hourly topics (`wake_h00`–`wake_h23`).
- **On-device generation** — all message content is still generated locally on the user's phone with their own API key.
- **GMS-absent fallback** — devices without Google Play Services (or builds without `app/google-services.json`) automatically fall back to local `WorkManager` / `AlarmManager`.

> **Roadmap Note**: Backend-generated cloud personalization (Firebase Cloud Functions / Blaze plan / Firestore) is **deferred** to keep Miria completely free to operate.

## One-Time Setup Steps (Firebase Console + GitHub)

1. **Create a free Firebase project (Spark plan)**:
   - Open [Firebase Console](https://console.firebase.google.com/) and create project `miria-app` (Spark / free plan, Google Analytics not required).
2. **Register the Android app**:
   - In **Project Settings → Your apps → Add app → Android**, register package name `io.github.mistyrinka.miria` (both `full` and `play` flavors share this applicationId).
   - Download `google-services.json` and place it at `app/google-services.json`.
   - Note: For a public open-source Android app, committing `app/google-services.json` is safe (it only contains public Firebase client identifiers, never admin secrets). Gradle automatically applies `com.google.gms.google-services` whenever `app/google-services.json` exists.
3. **Create a Service Account key for GitHub Actions (NEVER commit this file)**:
   - Open **Project Settings → Service accounts → Generate new private key** (JSON).
   - Ensure the service account has the **Firebase Cloud Messaging API Admin** (`roles/firebase.messaging.admin`) role.
   - In GitHub, open **Repository Settings → Secrets and variables → Actions → New repository secret**:
     - Name: `FCM_SERVICE_ACCOUNT`
     - Value: paste the entire service account JSON contents.
4. **Verify**:
   - In GitHub Actions, trigger **FCM Scheduled Wake-Up** (`.github/workflows/fcm-wakeup.yml`) manually via **Run workflow** with `utc_hour = 0` and confirm it prints `Sent FCM wake-up ping to topic wake_h00`.
