# 🔒 Privacy Policy — Kutub (કુટુંબ)

**Effective Date:** November 2026  
**Application Name:** Kutub (કુટુંબ)  
**Developer / Maintainer:** [Maulik Solanki](https://maulik-solanki.vercel.app)  
**Contact Email:** `mrmaulik1112@gmail.com`

---

## 1. Overview & Offline-First Commitment

**Kutub (કુટુંબ)** is built as an **Offline-First, Privacy-First** personal utility for Android. We believe your personal financial records, Udhaar (debts/loans), tasks, habits, notes, vehicle fuel logs, and meditation sessions belong exclusively to you.

By default, **100% of your personal data is stored locally on your Android device** and is never transmitted to any external advertising, analytics, or tracking server.

---

## 2. Information Stored Locally on Your Device

All data you enter into Kutub is stored inside your device's private application sandbox using **Android Room (SQLite)** and **SharedPreferences**:
- **Financial Ledger**: Expenses, income, account transfers, budgets, bills, and account balances.
- **Udhaar (Debts & Loans)**: Person names, amounts you got (`મળ્યા`) or gave (`આપ્યા`), due dates, and partial settlement history.
- **Productivity & Vault**: Tasks, daily schedules/timetables, habit check-ins, notes, and document expiry reminders.
- **Daily Life & Pro Toolkit**: Vehicle fuel logs, draft odometer entries, mileage (`km/L`) history, meditation timer logs, grocery price memory items, and subscription renewal trackers.

---

## 3. Android Permissions & Zero-Permission File Access

Kutub follows Google Play's **Least-Privilege Permissions Policy**:

| Permission | Category | Purpose |
| :--- | :--- | :--- |
| `INTERNET` & `ACCESS_NETWORK_STATE` | Normal (Install-time) | Used only when you voluntarily submit a bug report, check for app updates, or enable optional cloud features. |
| `USE_BIOMETRIC` | Normal (Install-time) | Used strictly on-device via Android `BiometricPrompt` when you enable Biometric App Lock in Settings. Biometric credentials never leave your device's hardware keystore. |
| `POST_NOTIFICATIONS` | Runtime (Android 13+) | Used only on-device to display local task, bill, and habit reminders. |

- **No Broad Storage Permissions**: Kutub **never** requests `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, or `READ_MEDIA_VIDEO`. When you pick a receipt image or export/import a JSON or CSV backup, the app uses Android's zero-permission **Photo Picker (`PickVisualMedia`)** and **Storage Access Framework (`CreateDocument` / `OpenDocument`)**.

---

## 4. Optional User-Initiated Features

### 4.1 Voluntary Bug Reports & Feedback
When you voluntarily submit feedback via the in-app **Report a Bug / Send Feedback** form:
- You may optionally provide your **Name** and **Email / Contact / Screen Note**, along with your **Feedback Category** and **Issue Description**.
- The app attaches your Android OS version and device model name solely to help diagnose device-specific layout or software bugs.
- Submissions are protected by a 5-layer anti-spam and formula-injection sanitizer and sent over HTTPS to the developer's Google Sheet webhook (or via your chosen email client).

### 4.2 Optional Cloud Backup (Google Sign-In & Firebase Firestore)
If you explicitly choose to sign in with Google under **Settings → Optional Cloud Sync**, your backup snapshot is stored in your authenticated Firebase Firestore container so you can restore your records across devices. You may sign out at any time.

---

## 5. Data Export, Retention & Instant Deletion Rights

You retain full control over your data at all times:
1. **Export Your Data**: Go to **Settings → Backup & Restore** to export your records as a portable **JSON** or **CSV** file.
2. **Delete All Data Instantly**: Go to **Settings → Offline Support & Data Management → Reset All Data (Double Confirmation)** to permanently erase 100% of your local database and preferences, or simply uninstall the application from your device.

---

## 6. Children's Privacy

Kutub does not knowingly collect personal information from children under the age of 13. All core features operate locally on the user's device.

---

## 7. Contact Us

If you have any questions about this Privacy Policy or data practices, please contact:
- **Developer:** Maulik Solanki
- **Website:** [https://maulik-solanki.vercel.app](https://maulik-solanki.vercel.app)
- **Email:** `mrmaulik1112@gmail.com`
