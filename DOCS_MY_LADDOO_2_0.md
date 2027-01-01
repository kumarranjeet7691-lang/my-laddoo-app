# My Laddoo 2.0 — Dependency, Security & Backend Setup Guide

## 1. Existing Technology Baseline (Verified)
- **Android Gradle Plugin (AGP):** `8.5.2`
- **Kotlin:** `2.0.0` (with `org.jetbrains.kotlin.plugin.compose`)
- **Compose BOM:** `2024.08.00`
- **minSdk / compileSdk / targetSdk:** `26` / `35` / `35`
- **Java Toolchain:** `17`

## 2. Dependency & License Inventory
| Library | Version | Purpose | Repository | License |
|---|---|---|---|---|
| `androidx.core:core-ktx` | `1.13.1` | Core Kotlin Android extensions | https://github.com/androidx/androidx | Apache-2.0 |
| `androidx.lifecycle:lifecycle-*` | `2.8.4` | ViewModel & lifecycle coroutines | https://github.com/androidx/androidx | Apache-2.0 |
| `androidx.activity:activity-compose` | `1.9.1` | Compose Activity integration | https://github.com/androidx/androidx | Apache-2.0 |
| `androidx.compose:compose-bom` | `2024.08.00` | Material 3 UI & icons | https://github.com/androidx/androidx | Apache-2.0 |
| `kotlinx-coroutines-android` | `1.8.1` | Async structured concurrency | https://github.com/Kotlin/kotlinx.coroutines | Apache-2.0 |
| `com.squareup.okhttp3:okhttp` | `4.12.0` | HTTP client (chosen over Ktor to avoid duplicate networking stack) | https://github.com/square/okhttp | Apache-2.0 |
| `io.coil-kt:coil-compose` | `2.7.0` | Compose image loading & caching | https://github.com/coil-kt/coil | Apache-2.0 |
| `com.airbnb.android:lottie-compose` | `6.5.2` | Smooth vector animations | https://github.com/airbnb/lottie-android | Apache-2.0 |
| `com.google.crypto.tink:tink-android` | `1.15.0` | Android Keystore AES-256-GCM encryption for API keys | https://github.com/google/tink | Apache-2.0 |

### Intentionally Deferred Dependencies
- **Firebase Android SDK** (`https://github.com/firebase/firebase-android-sdk`): Requires your own Firebase project & `google-services.json`. Do not enable the `google-services` Gradle plugin until `app/google-services.json` is added.
- **Ktor** (`https://github.com/ktorio/ktor`): Skipped to avoid duplicating `OkHttp 4.12.0`.

## 3. Security Architecture
- **API Keys at Rest:** Encrypted using **Google Tink** (`AES256_GCM`) backed by `android-keystore://my_laddoo_master_key`.
- **Fail-Closed Storage:** Encryption failure never returns plaintext and never allows a new key to be saved unencrypted. If a legacy plaintext key cannot be migrated, the insecure stored value is removed and the user must enter the key again.
- **App-Lock PIN:** The four-digit local PIN is encrypted with a separate purpose-specific associated-data label. Legacy plaintext PINs are encrypted and migrated on read; if secure storage is unavailable, the old plaintext PIN is removed and the lock is disabled instead of retaining an unsafe credential.
- **Action Safety:** Model-generated phone action tags are checked against the user's latest explicit request. URL actions are restricted to valid HTTP/HTTPS links and reject credential-bearing URLs.
- **Client-App Limitation:** Keystore-backed at-rest encryption does not make a provider key secret from a device owner or attacker who can inspect a compromised device/runtime. Public distribution should use a backend proxy with provider keys held server-side.
- **Backup Protection:** `android:allowBackup="false"` prevents chats, API keys, health logs & skin diary from leaking into cloud backups.
- **Production Backend Recommendation:** For public/Play Store distribution, deploy a Cloud Run backend holding `DEEPSEEK_API_KEY`, `QWEN_API_KEY`, `GEMINI_API_KEY`, `OPENAI_API_KEY`, `GROQ_API_KEY`, and `TAVILY_API_KEY` (never embed private keys in an APK).

## 4. Free-First Provider Behaviour
- Fresh installations default to Google Gemini and `gemini-3.5-flash-lite`.
- Existing saved Gemini `gemini-2.5-flash` selections are migrated to the current default; custom model IDs are preserved.
- Free-tier access, quotas and model availability are controlled by the provider and can vary by account/region. The app does not guarantee unlimited free inference and must not silently fall back to paid providers.

## 5. Required Android Permissions
- `INTERNET`, `ACCESS_NETWORK_STATE` — AI APIs, live search, newspapers, quizzes
- `RECORD_AUDIO` — native SpeechRecognizer voice input
- `POST_NOTIFICATIONS` — daily newspaper, water & period alerts (Android 13+)
- `ACTIVITY_RECOGNITION` — hardware step counter sensor (Android 10+)
- `CAMERA` — Doubt Solver & weekly skin progress photo
- `SET_ALARM` — voice alarms & timers
- App launching uses a launcher-intent `<queries>` declaration instead of the broad `QUERY_ALL_PACKAGES` permission to reduce installed-app inventory access.

## 6. Provider Setup (Create Your Own Accounts)

- **Gemini default model:** `gemini-3.5-flash-lite`. Existing saved `gemini-2.5-flash` selections are migrated automatically because Gemini 2.5 Flash was retired on October 20, 2026. Verify current model availability in the official Gemini model lifecycle documentation before future releases.
- **DeepSeek:** https://platform.deepseek.com
- **Qwen (DashScope):** https://dashscope.console.aliyun.com
- **Google Gemini:** https://aistudio.google.com/apikey
- **Groq:** https://console.groq.com
- **OpenAI:** https://platform.openai.com
- **Tavily Search (optional):** https://tavily.com
