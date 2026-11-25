# Kutub (કુટુંબ) — Offline-First Daily Life, Finance & Productivity Super-App

<p align="center">
  <img src="./assets/kutub_logo.png" width="220" alt="Kutub — money • goals • habits • tasks" />
</p>

[![License: MIT](https://img.shields.io/badge/License-MIT-emerald.svg)](./LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-3DDC84.svg)](https://developer.android.com)
[![UI: Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20(Material%203)-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Author: Maulik Solanki](https://img.shields.io/badge/Author-Maulik%20Solanki-orange.svg)](https://maulik-solanki.vercel.app)

**Kutub (કુટુંબ)** is a fast, privacy-first, **100% offline-capable** Android application designed for everyday Indian household & personal utility. It brings together personal finance, Udhaar (debt/loan) tracking, tasks, daily timetables, habit streaks, notes, and a complete **Daily Life & Pro Toolkit**—including a **Vehicle Fuel & Mileage (`km/L`) Tracker** and a **Live Meditation Countdown & Breathing Pacer**—in a single clean app with zero subscriptions or paywalls.

- **Created & Designed by:** [Maulik Solanki](https://maulik-solanki.vercel.app)
- **Portfolio Website:** [https://maulik-solanki.vercel.app](https://maulik-solanki.vercel.app)

---

## 🔒 Public Repository Security & Offline-First Architecture

- **Zero API Keys in Repository**: This repository contains **no `GEMINI_API_KEY`** or hardcoded credentials in source code, Gradle files, or `.env.example`. It is completely safe to publish and fork as a **Public GitHub Repository**.
- **100% Offline-First Operation**:
  - All financial transactions, accounts, budgets, bills, Udhaar records, tasks, schedules, habits, notes, fuel logs, and meditation sessions are stored locally on the device using **Android Room (SQLite)** and **SharedPreferences**.
  - **Instant Offline Smart Data Entry**: The Smart Entry & Assistant module includes a built-in **on-device local NLP & Regex parser** (`< 5 ms` response time) that parses natural-language commands into **Expenses, Income, Transfers, Udhaar (Got/Gave), Tasks, Schedules, Habits, and Notes** even with **no internet connection**.
  - When online and configured with Firebase AI Logic (`Firebase.ai` + App Check), cloud-assisted insights and receipt scanning are optionally supported with automatic instant fallback to the on-device engine.

---

## ✨ Highlighted Daily Life & Pro Toolkit Features (100% Free)

### 1. 🧘 Live Meditation & Focus Countdown Timer (`MEDITATION_FOCUS`)
- **Live Circular Countdown Ring**: Real-time `MM:SS` countdown ring with smooth progress animation.
- **4-4-6 Guided Breathing Pacer**: Cycles automatically through **Breathe In (4s)** → **Hold Gently (4s)** → **Breathe Out (6s)** while your session is active to help reduce stress and improve focus.
- **Preset & Custom Durations**: Choose **5 min**, **10 min**, **15 min**, **25 min (Pomodoro Focus)**, or enter any custom duration (`1–180 min`), with live **Start / Pause**, **+5m**, and **Reset** controls.
- **Automatic Habit Streak Sync**: Completing a meditation session automatically checks off your **Meditation Habit** for today and logs your peaceful minutes.

### 2. ⛽ Vehicle Fuel & Mileage (`km/L`) Tracker (`VEHICLE_FUEL`)
- **Real-Life Petrol Pump "Save Draft" Workflow**: At the petrol pump, simply enter **Fuel Paid (`₹`)** and **Fuel Rate (`₹/L`)** (with optional **Start Odo (`km`)**) and tap **Save Draft**—no need to know your future odometer reading on the spot.
- **Editable Odometer Days/Weeks Later**: On your next refill days or weeks later, tap **Edit Odo** on your saved entry, enter your **Start Odo (`km`)** and **Next / End Odo (`km`)**, and tap **Update Fuel & Mileage** to compute exact **`km/L` mileage**, **distance driven (`km`)**, and **`₹/km` running cost**.
- **Auto-Computed Litres & Multi-Fill Efficiency**: Automatically computes fuel volume (`L`), supports both single-entry odometer ranges (`Start Odo → End Odo`) and consecutive fill-up comparisons, and tracks lifetime fuel spend.
- **1-Tap Ledger Sync**: Automatically logs each fuel fill-up as a **Transport** expense in your Money Ledger.

### 3. 🛡️ Safe-to-Spend Today & Subscription Renewal Radar (`SAFE_SPEND_SUBS`)
- **Safe Daily Spend (`₹/day`)**: Automatically subtracts unpaid upcoming bills and active subscriptions from your total reconciled balance and divides by the remaining days in the current month.
- **Subscription Renewal Radar**: Tracks monthly and yearly subscriptions with renewal countdowns and **1-Tap Pay & Log** into the Money Ledger.

### 4. 🛒 Smart Grocery Price Memory List (`GROCERY_MEMORY`)
- **Last Price Memory**: Remembers the last price (`₹`) you paid for each grocery item so you can spot price increases and estimate your basket total before leaving home.
- **1-Tap Checkout to Ledger**: Logs your checked grocery cart directly as a single **Groceries** expense in your Money Ledger.

### 5. 🧮 EMI Prepayment Saver & 1-Tap WhatsApp Reminder (`EMI_WHATSAPP`)
- **Loan Prepayment Calculator**: Calculates your monthly EMI, total interest saved (`₹`), and loan tenure months saved when making an extra monthly prepayment.
- **Polite Payment Reminders (Gujarati / Hindi / English)**: Generates polite Udhaar/payment reminder messages in **ગુજરાતી (Gujarati)**, **हिन्दी (Hindi)**, and **English** with **1-Tap WhatsApp Share** or clipboard copy.

### 6. 📋 60-Second Daily Wrap-Up & Passbook Statement (`DAILY_WRAPUP`)
- **Daily Completion Score (`0–100%`)**: Evaluates your daily progress across four pillars—Expenses Logged, Tasks Completed, Habits Checked Off, and Mindful Meditation Minutes.
- **Bank-Passbook Statement Export**: Generates a clean, text-formatted mini passbook statement (Opening/Closing Balance, Total Cr/Dr, Net Flow, and recent transactions) ready to share via WhatsApp or save to notes.

---

## 📚 Project Documentation (`docs/`)

Detailed documentation is organized in the [`docs/`](./docs) folder:
- 📖 [**Complete Features Guide (`docs/FEATURES.md`)**](./docs/FEATURES.md) — Deep dive into all financial, productivity, offline AI, and Daily Toolkit modules.
- 🔒 [**Security, Privacy & Anti-Spam Architecture (`docs/SECURITY_AND_PRIVACY.md`)**](./docs/SECURITY_AND_PRIVACY.md) — Offline-first storage, zero-key repository safety, permissions, and Google Sheet anti-spam security.
- 🛡️ [**Official Privacy Policy (`docs/PRIVACY_POLICY.md`)**](./docs/PRIVACY_POLICY.md) — Play Store compliant privacy disclosure & user data rights.
- 📜 [**Terms & Conditions (`docs/TERMS_AND_CONDITIONS.md`)**](./docs/TERMS_AND_CONDITIONS.md) — Terms of use, financial calculation disclaimer, and MIT license terms.
- 🏪 [**Play Store & Remote Update Requirements (`docs/PLAY_STORE_REQUIREMENTS.md`)**](./docs/PLAY_STORE_REQUIREMENTS.md) — Google Play Data Safety answers, Store Listing copy, and remote `"Not Now" / "Force Update"` Google Apps Script.
- 🤝 [**Open Source, Release & Contributing Guide (`docs/OPEN_SOURCE_AND_CONTRIBUTING.md`)**](./docs/OPEN_SOURCE_AND_CONTRIBUTING.md) — MIT License, building from source, publishing GitHub APK releases, and portfolio guide.

---

## 💰 Core Ecosystem Modules

| Module | Key Capabilities |
| :--- | :--- |
| **Money Hub & Ledger** | Track Expenses, Income, and Account-to-Account Transfers across Cash, Bank, UPI, and Wallet accounts with full edit/delete support and category breakdowns. |
| **Udhaar (Debts & Loans)** | Track money **You Got** (`મળ્યા`) and **You Gave** (`આપ્યા`), partial settlements, due dates, and polite WhatsApp reminders. |
| **Tasks & Priorities** | Manage daily tasks with High/Medium/Low priorities, interactive Material 3 Date & Clock pickers, edit support, and active task completion streaks. |
| **Daily Schedule & Timetable** | Plan time-blocked events (`Start Time – End Time`) with Daily/Weekly recurrence and quick time pickers. |
| **Habits & Streak Tracker** | Build daily habits with 1-tap check-in, current/best streak calculation, and automatic Meditation timer integration. |
| **Notes & Knowledge Vault** | Capture quick notes, checklists, and ideas, attach notes to a **Transaction**, **Person**, or **Task** with responsive single-line buttons, and convert checklist items into tasks. |
| **Backup & CSV Export** | Export transactions to CSV or create/restore full local JSON backups on your device. |

---

## 📱 Device Compatibility & Minimum Requirements

- **Minimum Android Version**: **Android 7.0 (Nougat / API Level 24)**
- **Target / Compiled SDK**: **Android 16 (API Level 36)**
- **Supported Screen Sizes**: Responsive Material 3 layouts with `AutoSizeSingleLineText` and adaptive cards that fit compact phones, large phones, foldables, and tablets without text clipping or button overlap.

---

## 🔐 App Permissions

Kutub follows strict **least-privilege** privacy standards:
- `INTERNET` & `ACCESS_NETWORK_STATE` *(Install-time normal permissions)*: Used only when optional cloud features are invoked. Core app features work completely offline.
- `USE_BIOMETRIC` *(Install-time normal permission)*: Used only if you enable the optional Biometric App Lock in Settings.
- `POST_NOTIFICATIONS` *(Optional runtime permission on Android 13+)*: Requested only when scheduling local reminders.
- **Zero Storage Permissions Required**: Uses Android's zero-permission **Photo Picker (`PickVisualMedia`)** and **Storage Access Framework (`CreateDocument` / `OpenDocument`)** for receipt images and JSON/CSV backups.

---

## 🛠️ Tech Stack & Project Structure

- **Language**: Kotlin (JVM compatible)
- **UI Framework**: Jetpack Compose + Material Design 3 (Dynamic & Custom Light/Dark Themes, Adaptive Typography)
- **Architecture**: MVVM (`FinanceViewModel`, `StateFlow`, `collectAsStateWithLifecycle`)
- **Local Persistence**: Room SQLite Database (`AppDatabase`, `FinanceDao`) + SharedPreferences JSON persistence (`DailyToolkitUtils`)
- **Testing**: JUnit 4 + Robolectric JVM unit tests (`ExampleRobolectricTest`)

```text
app/src/main/java/com/example/
├── data/           # Room entities (Transaction, Account, DebtRecord, TaskItem, ScheduleEvent, Habit, Note, etc.) & DAO
├── ui/
│   ├── components/ # Reusable responsive components (AutoSizeSingleLineText, QuickAddSheet, etc.)
│   ├── screens/    # HomeScreen, DailyToolkitScreen, EcosystemHubScreens, AddTransactionScreen, AiAssistantScreen, SettingsScreen, etc.
│   └── theme/      # Material 3 Color, Typography & Theme definitions
├── utils/          # DailyToolkitUtils, GeminiAiService (Offline NLP + AI), AccountUtils, HabitUtils, TaskUtils, BackupUtils
└── viewmodel/      # FinanceViewModel (Unified state & repository layer)
```

---

## 🚀 Getting Started (Clone & Build)

1. **Clone the repository**:
   ```bash
   git clone <your-github-repo-url>
   cd kutub
   ```

2. **Open in Android Studio**:
   - Open the project folder in **Android Studio Ladybug (or newer)**.
   - No `.env` file or `GEMINI_API_KEY` is required—Gradle automatically uses `.env.example` and builds out-of-the-box.

3. **Build Debug APK via CLI**:
   ```bash
   gradle :app:assembleDebug
   ```

4. **Run Unit Tests**:
   ```bash
   gradle :app:testDebugUnitTest --tests com.example.ExampleRobolectricTest
   ```

---

## 🛡️ In-App Quick Guide & Anti-Spam Google Sheet Bug Reporting

- **Home Screen Quick Start Guide**: Includes a dismissible first-launch guide banner and a `?` help icon in the top bar explaining all core modules in plain language.
- **Secure Bug Report & Feedback Pipeline**:
  - Users can submit bug reports or feature feedback with **Name (Optional)**, **Email / Contact / Screen Info (Optional)**, **Category**, and **Description**.
  - **Anti-Spam & Security Layers**:
    1. **Rate Limiting**: Enforces a 2-minute cooldown between reports and a maximum of 5 reports/day per device.
    2. **Duplicate Content Hashing**: Blocks repeated submissions of identical messages using SHA-256 hashing.
    3. **Google Sheet Formula-Injection Protection**: Automatically sanitizes leading `=`, `+`, `-`, `@` characters (`sanitizeForSheetCell`) and strips HTML tags so malicious formulas cannot be injected into the developer's Google Sheet.
    4. **Offline Queue & Direct Email Fallback**: Saves reports locally when offline and connects to Google Sheets via a zero-key Google Apps Script Web App (`doPost`) or direct email.

---

## 👤 Author

**Maulik Solanki**
- 🌐 **Portfolio:** [https://maulik-solanki.vercel.app](https://maulik-solanki.vercel.app)
- ✉️ **Contact & Support:** `mrmaulik1112@gmail.com`

---

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](./LICENSE) file for details.

Copyright (c) 2026 **Maulik Solanki** ([https://maulik-solanki.vercel.app](https://maulik-solanki.vercel.app))
