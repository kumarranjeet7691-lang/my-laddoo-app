# My Laddoo — Personal Android Assistant

A native **Kotlin + Jetpack Compose + Material 3** personal AI assistant app for Android with voice input/output, persistent memory, notes, and real device actions.

## Features

- **Multi-Provider AI Brain**
  - **Google Gemini** (`gemini-3.5-flash-lite` default)
  - **Groq** (`llama-3.3-70b-versatile` default — ultra fast)
  - **OpenAI / Any OpenAI-Compatible API** (`gpt-4o-mini` or custom URL/model)
- **Voice Input & Spoken Replies**
  - Real-time `SpeechRecognizer` (supports **Hinglish `en-IN`**, **Hindi `hi-IN`**, **English `en-US`**)
  - `TextToSpeech` auto-speak toggle & per-message replay
- **Real Phone Actions (via AI or Offline)**
  - Torch / Flashlight ON & OFF
  - Open installed apps (YouTube, WhatsApp, Chrome, Settings, etc.)
  - Dialer / Call, SMS, WhatsApp message launcher
  - Set Alarm & Timer
  - Google Web Search, Open URL, Google Maps navigation
  - Volume Up / Down / Mute / Max
  - Save Notes & Personal Memory facts directly by voice
- **Offline Command Mode** — Works for Torch, Open App, Volume, Notes, and Search even before entering an API key.
- **Persistent Local Storage (SQLite)** — Chat history, Notes/To-Do list, and Personal Memory survive app restarts.

## How to Build the APK (2 Ways)

### Option 1: GitHub Actions (No Android Studio Needed)
1. Open this repository in GitHub (or clone `my-laddoo-app`).
2. Open the **Actions** tab → click **Build My Laddoo APK** → **Run workflow** (or push to `main`).
3. When it finishes, download **`My-Laddoo-debug-apk`** and install `app-debug.apk` on your Android phone.

### Option 2: Android Studio (Local)
1. Install **Android Studio**.
2. Open the `nova_ai_android` folder.
3. Let Gradle sync, connect your Android phone (or emulator), and click **Run ▶**.
   - Or run `Build → Build Bundle(s) / APK(s) → Build APK(s)`.

## First-Time App Setup
1. Open **My Laddoo** → go to **Settings** tab.
2. Select **Google Gemini** (free key from Google AI Studio) or **Groq** (free key from Groq Console).
3. Paste your API key → tap **Save Settings** → tap **Test Key**.
4. Add your name & personal facts in **Personal Memory** so My Laddoo knows you!

> **Security:** API keys are encrypted at rest with Google Tink AES-256-GCM using an Android Keystore-backed key. If encryption cannot initialize, the app refuses to save the key in plaintext. A key entered directly into a mobile app can still be extracted from a compromised device; use a backend proxy with server-held provider keys before public distribution.
