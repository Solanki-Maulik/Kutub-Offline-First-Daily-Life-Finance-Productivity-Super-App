# 🏪 Google Play Store & Release Requirements Guide

This document contains everything needed to list **Kutub (કુટુંબ)** on the **Google Play Store** or publish official **GitHub Releases**, including ready-to-copy answers for the Google Play Console **Data Safety Form** and the upgraded **Google Apps Script** for remote version updates (`"Not Now"` vs. `"Force Update"`).

---

## 1. Google Play Store Listing Metadata

- **App Title (≤ 30 characters):** `Kutub: Finance, Fuel & Tasks` *(28 characters — compliant with Google Play's 30-char limit)*
- **Short Description (≤ 80 characters):**
  `Offline money ledger, Udhaar, vehicle fuel km/L mileage, meditation & tasks.` *(76 characters)*
- **Primary Category:** Finance / Productivity
- **Content Rating / Target Audience:** Everyone (PEGI 3 / IARC 3+)
- **Public Privacy Policy URL (for Google Play Console):**
  Link directly to your GitHub file:
  `https://github.com/<your-github-username>/<your-repo-name>/blob/main/docs/PRIVACY_POLICY.md`

---

## 2. Google Play Console — Data Safety Questionnaire Answers

When filling out the **Data Safety** section in Google Play Console:

| Google Play Console Question | Recommended Answer for Kutub |
| :--- | :--- |
| **Does your app collect or share any of the required user data types?** | **No** for all offline core features. If declaring the optional in-app Bug Report form or optional Google Sign-In backup, select **Yes (Optional / User-Initiated only)**. |
| **Is all of the user data collected by your app encrypted in transit?** | **Yes** (All optional webhook and Firebase calls use HTTPS / TLS). |
| **Do you provide a way for users to request that their data is deleted?** | **Yes** (In-app **Settings → Reset All Data** wipes 100% of local data immediately, and users can email `mrmaulik1112@gmail.com`). |
| **Data Types (if declaring optional Bug Report / Cloud Sync):** | • **Name / Email** *(Optional, only if typed in Bug Report or Google Sign-In)*<br>• **App info and performance → Diagnostics** *(Device model & Android SDK attached to voluntary bug reports)* |

---

## 3. Remote "New Version Available" Popup (`Not Now` vs. `Force Update`)

Kutub includes a built-in **App Version Update Checker** (`AppUpdateAndLegalUtils.kt` & `AppVersionUpdateDialog`).

### How It Works
1. **Installed Version**: `v1.0.0` (`versionCode = 1`).
2. **Startup Check & Manual Check**:
   - When the app opens (if internet is connected) or when the user taps **Settings → App Version v1.0.0 — Check for Updates**, the app sends a `GET` request (`?action=version_check`) to your Google Apps Script Web App URL.
3. **Two Update Modes Controlled by You**:
   - **Mode A — Optional Update (`forceUpdate: false`)**:
     - Shows the **New Version Available** dialog with `"What's New"` notes, **"Not Now"** (snoozes for 24 hours), and **"Update Now"** (opens your APK download / GitHub Release link).
   - **Mode B — Critical Forced Update (`forceUpdate: true`)**:
     - Locks the dialog (`dismissOnBackPress = false`), hides the `"Not Now"` button, and requires the user to tap **"Update Now (Required)"**.

### Upgraded Google Apps Script (`doPost` for Bug Reports + `doGet` for App Updates)

Paste this into your Google Sheet (**Extensions → Apps Script**) and click **Deploy → Manage deployments → Edit → New version → Deploy**:

```javascript
// 1. Receives In-App Bug Reports & Feedback (doPost)
function doPost(e) {
  try {
    var data = JSON.parse(e.postData.contents);
    if (data.appSignature !== "KUTUB_ANDROID_V1_SAFE_REPORT") {
      return ContentService.createTextOutput("Unauthorized").setMimeType(ContentService.MimeType.TEXT);
    }
    var sheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
    if (sheet.getLastRow() === 0) {
      sheet.appendRow(["Timestamp", "Category", "Name (Optional)", "Contact / Extra Info", "Issue / Feedback", "Device & Android", "Hash"]);
    }
    sheet.appendRow([
      data.timestampIso || new Date().toISOString(),
      data.category || "FEEDBACK",
      data.name || "Anonymous",
      data.contactOrExtraInfo || "-",
      data.message || "",
      data.deviceInfo || "",
      data.contentHash || ""
    ]);
    return ContentService.createTextOutput(JSON.stringify({status: "ok"}))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService.createTextOutput(JSON.stringify({status: "error", message: err.toString()}))
      .setMimeType(ContentService.MimeType.JSON);
  }
}

// 2. Controls Remote App Version Update Popup (doGet)
// Whenever you release a new APK (e.g. v1.1.0), change latestVersionCode to 2 and latestVersionName to "1.1.0"!
// Set forceUpdate: false for Optional ("Not Now" + "Update Now") or forceUpdate: true for Forced Update.
function doGet(e) {
  var versionConfig = {
    latestVersionCode: 1,
    latestVersionName: "1.0.0",
    forceUpdate: false,
    releaseTitle: "Kutub v1.0.0 — Latest Release",
    releaseNotes: "• Petrol Pump Fuel Draft & Editable Odometer Mileage (km/L)\n• Live 4-4-6 Meditation Countdown\n• Play Store Privacy Policy & Terms Center",
    downloadUrl: "https://maulik-solanki.vercel.app"
  };
  return ContentService.createTextOutput(JSON.stringify(versionConfig))
    .setMimeType(ContentService.MimeType.JSON);
}
```
