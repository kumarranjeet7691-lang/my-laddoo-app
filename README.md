# My Laddoo — Personal Android Assistant

A native **Kotlin + Jetpack Compose + Material 3** personal AI assistant app for Android with voice input/output, persistent memory, notes, and real device actions.

## Features

- **Multi-Provider AI Brain**
  - **Google Gemini** (`gemini-3.5-flash-lite` default and free-tier option)
  - **Groq** (`llama-3.3-70b-versatile` default)
  - **OpenRouter** (user-selected models, including eligible free models)
  - **DeepSeek, Qwen, OpenAI** and custom OpenAI-compatible APIs (may be paid)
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
- **Offline Mode** — Basic study coaching, arithmetic, greetings, notes, memory, alarms/timers and supported phone commands work without an AI API key. Generative AI still needs a provider key and internet access.
- **Safer AI Actions** — Model-produced phone actions require matching explicit user intent; external links are restricted to valid HTTP/HTTPS URLs.
- **Privacy & App Lock** — API keys and the four-digit app-lock PIN are encrypted at rest with purpose-scoped Google Tink AES-256-GCM and Android Keystore.
- **Persistent Local Storage (SQLite)** — Chat history, Notes/To-Do list, and Personal Memory survive app restarts.

## How to Build the APK (2 Ways)

### Option 1: GitHub Actions (No Android Studio Needed)
1. Open this repository in GitHub (or clone `my-laddoo-app`).
2. Open the **Actions** tab → click **Build My Laddoo APK** → **Run workflow** (or push to `main`).
3. When it finishes, download **`My-Laddoo-debug-apk`** and install `app-debug.apk` on your Android phone.

### Option 2: Android Studio (Local)
1. Install **Android Studio**.
2. Open the repository root (the folder containing `settings.gradle.kts`).
3. Let Gradle sync, connect your Android phone (or emulator), and click **Run ▶**.
   - Or run `Build → Build Bundle(s) / APK(s) → Build APK(s)`.

## First-Time App Setup
1. Open **My Laddoo** → go to **Settings** tab.
2. Select **Google Gemini** (free key from Google AI Studio) or **Groq** (free key from Groq Console).
3. Paste your API key → tap **Save Settings** → tap **Test Key**.
4. Add your name & personal facts in **Personal Memory** so My Laddoo knows you!

> **Free-tier note:** Free provider quotas can change, are limited by each provider/account/model, and are not unlimited. My Laddoo does not silently switch to a paid provider.
>
> **Security:** Each provider has a separate saved API-key slot; keys are encrypted at rest with Google Tink AES-256-GCM using an Android Keystore-backed key. If encryption cannot initialize, the app refuses to save the key in plaintext. A key entered directly into a mobile app can still be extracted from a compromised device; use a backend proxy with server-held provider keys before public distribution.
