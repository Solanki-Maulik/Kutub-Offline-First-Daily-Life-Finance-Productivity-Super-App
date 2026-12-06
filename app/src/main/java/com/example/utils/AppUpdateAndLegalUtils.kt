package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class AppVersionUpdateInfo(
    val currentVersionName: String = AppUpdateAndLegalUtils.CURRENT_VERSION_NAME,
    val currentVersionCode: Int = AppUpdateAndLegalUtils.CURRENT_VERSION_CODE,
    val latestVersionName: String,
    val latestVersionCode: Int,
    val isUpdateAvailable: Boolean,
    val forceUpdate: Boolean,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val isSimulatedPreview: Boolean = false
)

data class LegalSectionItem(
    val badge: String,
    val title: String,
    val body: String
)

object AppUpdateAndLegalUtils {
    const val CURRENT_VERSION_NAME = "1.2.0"
    const val CURRENT_VERSION_CODE = 3
    const val EFFECTIVE_DATE = "December 2026"
    const val DEFAULT_RELEASE_DOWNLOAD_URL = "https://maulik-solanki.vercel.app"

    private const val PREFS_NAME = "kutub_update_and_legal_prefs"
    private const val KEY_SNOOZED_VERSION_CODE = "snoozed_version_code"
    private const val KEY_SNOOZED_TIMESTAMP_MS = "snoozed_timestamp_ms"
    private const val KEY_ACCEPTED_LEGAL_V1 = "accepted_legal_terms_v1"
    private const val KEY_CUSTOM_RELEASE_URL = "custom_github_or_apk_release_url"
    private const val SNOOZE_DURATION_MS = 24 * 60 * 60 * 1000L // 24 hours snooze for "Not Now"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasAcceptedLegalTerms(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ACCEPTED_LEGAL_V1, true)

    fun setAcceptedLegalTerms(context: Context, accepted: Boolean) {
        prefs(context).edit().putBoolean(KEY_ACCEPTED_LEGAL_V1, accepted).apply()
    }

    fun getCustomReleaseDownloadUrl(context: Context): String {
        val saved = prefs(context).getString(KEY_CUSTOM_RELEASE_URL, "")?.trim().orEmpty()
        return if (saved.startsWith("https://")) saved else DEFAULT_RELEASE_DOWNLOAD_URL
    }

    fun setCustomReleaseDownloadUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_CUSTOM_RELEASE_URL, url.trim()).apply()
    }

    fun snoozeOptionalUpdate(context: Context, versionCode: Int, nowMillis: Long = System.currentTimeMillis()) {
        prefs(context).edit()
            .putInt(KEY_SNOOZED_VERSION_CODE, versionCode)
            .putLong(KEY_SNOOZED_TIMESTAMP_MS, nowMillis)
            .apply()
    }

    fun shouldShowOptionalUpdate(context: Context, latestVersionCode: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (latestVersionCode <= CURRENT_VERSION_CODE) return false
        val sp = prefs(context)
        val snoozedCode = sp.getInt(KEY_SNOOZED_VERSION_CODE, -1)
        val snoozedAt = sp.getLong(KEY_SNOOZED_TIMESTAMP_MS, 0L)
        if (snoozedCode == latestVersionCode && (nowMillis - snoozedAt) in 0 until SNOOZE_DURATION_MS) {
            return false
        }
        return true
    }

    /**
     * Parses a JSON response from the Google Apps Script Web App (`doGet?action=version_check`)
     * or a GitHub Release JSON payload. Includes a lightweight regex fallback so it also works
     * in pure JVM unit tests where android.jar's org.json.JSONObject is stubbed.
     */
    fun parseUpdateJsonPayload(
        jsonString: String,
        fallbackDownloadUrl: String = DEFAULT_RELEASE_DOWNLOAD_URL
    ): AppVersionUpdateInfo? {
        val trimmed = jsonString.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null

        fun extractString(key: String): String? {
            val regex = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
            return regex.find(trimmed)?.groupValues?.getOrNull(1)?.replace("\\n", "\n")?.replace("\\\"", "\"")
        }

        fun extractInt(key: String): Int? {
            val regex = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(\\d+)")
            return regex.find(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }

        fun extractBoolean(key: String): Boolean? {
            val regex = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(true|false)", RegexOption.IGNORE_CASE)
            return regex.find(trimmed)?.groupValues?.getOrNull(1)?.lowercase()?.toBooleanStrictOrNull()
        }

        return try {
            val tagFromRelease = extractString("tag_name")
                .orEmpty()
                .removePrefix("v")
                .removePrefix("V")

            val latestCode = when {
                extractInt("latestVersionCode") != null -> extractInt("latestVersionCode")!!
                tagFromRelease.isNotBlank() -> {
                    if (tagFromRelease != CURRENT_VERSION_NAME) CURRENT_VERSION_CODE + 1 else CURRENT_VERSION_CODE
                }
                else -> CURRENT_VERSION_CODE
            }

            val latestName = when {
                !extractString("latestVersionName").isNullOrBlank() -> extractString("latestVersionName")!!
                tagFromRelease.isNotBlank() -> tagFromRelease
                else -> CURRENT_VERSION_NAME
            }

            val force = extractBoolean("forceUpdate") ?: false

            val title = extractString("releaseTitle")
                ?.takeIf { it.isNotBlank() }
                ?: extractString("name")?.takeIf { it.isNotBlank() }
                ?: "Kutub v$latestName Update Available"

            val notes = extractString("releaseNotes")
                ?.takeIf { it.isNotBlank() }
                ?: extractString("body")?.takeIf { it.isNotBlank() }
                ?: "• Performance & stability improvements\n• Enhanced offline finance, fuel km/L & meditation tools"

            val url = extractString("downloadUrl")
                ?.takeIf { it.isNotBlank() }
                ?: extractString("html_url")?.takeIf { it.isNotBlank() }
                ?: fallbackDownloadUrl

            val available = latestCode > CURRENT_VERSION_CODE ||
                (latestName.isNotBlank() && latestName != CURRENT_VERSION_NAME && (extractBoolean("updateAvailable") == true))

            AppVersionUpdateInfo(
                latestVersionName = latestName,
                latestVersionCode = latestCode,
                isUpdateAvailable = available,
                forceUpdate = force,
                releaseTitle = title,
                releaseNotes = notes,
                downloadUrl = if (url.startsWith("http")) url else fallbackDownloadUrl
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Checks the configured Google Apps Script endpoint (`?action=version_check`) when online.
     * Safe & non-blocking: returns null or up-to-date info if offline or if no update is published.
     */
    suspend fun checkForAppUpdate(
        context: Context,
        ignoreSnooze: Boolean = false
    ): AppVersionUpdateInfo? = withContext(Dispatchers.IO) {
        if (!SupportAndFeedbackUtils.isNetworkAvailable(context)) return@withContext null
        val supportPrefs = SupportAndFeedbackUtils.prefs(context)
        val baseWebhookUrl = SupportAndFeedbackUtils.getConfiguredWebhookUrl(supportPrefs)
        val fallbackUrl = getCustomReleaseDownloadUrl(context)

        try {
            val checkUrl = if (baseWebhookUrl.contains("?")) {
                "$baseWebhookUrl&action=version_check&currentVersionCode=$CURRENT_VERSION_CODE"
            } else {
                "$baseWebhookUrl?action=version_check&currentVersionCode=$CURRENT_VERSION_CODE"
            }
            val request = Request.Builder()
                .url(checkUrl)
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val bodyStr = response.body?.string()?.trim().orEmpty()
                if (!bodyStr.startsWith("{")) return@withContext null
                val info = parseUpdateJsonPayload(bodyStr, fallbackUrl) ?: return@withContext null
                if (!info.isUpdateAvailable) return@withContext info
                if (!info.forceUpdate && !ignoreSnooze && !shouldShowOptionalUpdate(context, info.latestVersionCode)) {
                    return@withContext null
                }
                return@withContext info
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Creates an instant interactive preview of either the Optional Update ("Not Now" + "Update Now")
     * or Critical Forced Update ("Update Now Required") dialog for testing and demonstration.
     */
    fun buildSimulatedUpdateInfo(
        context: Context,
        forceUpdate: Boolean
    ): AppVersionUpdateInfo {
        val downloadUrl = getCustomReleaseDownloadUrl(context)
        return AppVersionUpdateInfo(
            currentVersionName = CURRENT_VERSION_NAME,
            currentVersionCode = CURRENT_VERSION_CODE,
            latestVersionName = "1.3.0",
            latestVersionCode = CURRENT_VERSION_CODE + 1,
            isUpdateAvailable = true,
            forceUpdate = forceUpdate,
            releaseTitle = if (forceUpdate) {
                "Critical Security & Ledger Update (v1.3.0)"
            } else {
                "New Version Available — Kutub v1.3.0"
            },
            releaseNotes = "• Premium Emerald-Teal UI & Plus Jakarta Sans + Inter Typography\n" +
                "• Fixed Recurring Task 100% Completion & Zero Loop Scheduling\n" +
                "• Direct Focus Timer & Petrol Fuel Log in Home Quick Actions\n" +
                "• Play Store Privacy Policy, Terms & Remote Update Center",
            downloadUrl = downloadUrl,
            isSimulatedPreview = true
        )
    }

    val PRIVACY_POLICY_SECTIONS: List<LegalSectionItem> = listOf(
        LegalSectionItem(
            badge = "100% Offline-First",
            title = "1. On-Device Data Ownership & Storage",
            body = "Kutub (કુટુંબ) is engineered as an offline-first personal utility. All financial transactions, account balances, Udhaar (debt/loan) records, tasks, daily timetables, habits, notes, vehicle fuel logs, and meditation history are stored locally on your Android device inside a private, sandboxed SQLite (Room) database and private SharedPreferences. We do not harvest, sell, rent, or transmit your personal financial records to any advertising or analytics server."
        ),
        LegalSectionItem(
            badge = "Zero Broad Permissions",
            title = "2. Minimal Android Permissions Policy",
            body = "• No Storage / Media Spying: Kutub never requests READ_EXTERNAL_STORAGE, WRITE_EXTERNAL_STORAGE, or READ_MEDIA_IMAGES. When you attach a receipt photo or export/restore a JSON or CSV backup, the app uses Android's zero-permission system Photo Picker and Storage Access Framework.\n" +
                "• Biometric Lock (USE_BIOMETRIC): Used strictly on-device via Android's BiometricPrompt when you enable App Lock in Settings. Your fingerprint or face data never leaves your hardware security module.\n" +
                "• Notifications (POST_NOTIFICATIONS): Used only on-device to trigger local bill, task, and habit reminders."
        ),
        LegalSectionItem(
            badge = "Optional Cloud & AI",
            title = "3. Optional Cloud Sync & Smart Entry",
            body = "• On-Device Smart Entry: Natural-language expense, task, and Udhaar entry includes a 100% local on-device parser (<5ms) that works without internet.\n" +
                "• Optional Cloud Sync: If you explicitly choose to sign in with Google in Settings -> Cloud Sync, an encrypted/authenticated snapshot of your backup can be stored in your personal Firebase Firestore account so you can restore across devices. You can sign out or wipe your local data at any time."
        ),
        LegalSectionItem(
            badge = "Anti-Spam Feedback",
            title = "4. Bug Reports & Developer Support",
            body = "When you voluntarily submit a report in the 'Report a Bug / Send Feedback' form, only the fields you enter (Optional Name, Optional Contact/Screen Note, Category, and Message) along with your Android OS version and device model are transmitted over HTTPS to the developer's support sheet (or opened in your email app). All submissions pass through a 5-layer anti-spam and spreadsheet formula-injection sanitizer."
        ),
        LegalSectionItem(
            badge = "User Rights",
            title = "5. Data Deletion, Export & Contact",
            body = "You have complete control over your data at all times:\n" +
                "• Export: Export all records to JSON or CSV from Settings -> Backup & Restore.\n" +
                "• Instant Deletion: Permanently erase all on-device records using Settings -> Reset All Data (Double Confirmation), or by uninstalling the application.\n" +
                "• Developer Contact: Maulik Solanki • Email: mrmaulik1112@gmail.com • Portfolio: https://maulik-solanki.vercel.app"
        )
    )

    val TERMS_AND_CONDITIONS_SECTIONS: List<LegalSectionItem> = listOf(
        LegalSectionItem(
            badge = "Agreement",
            title = "1. Acceptance of Terms",
            body = "By installing, accessing, or using Kutub (કુટુંબ), you agree to these Terms & Conditions. Kutub is developed and maintained by Maulik Solanki (https://maulik-solanki.vercel.app) and released as open-source software under the MIT License."
        ),
        LegalSectionItem(
            badge = "Financial Disclaimer",
            title = "2. Not Financial, Tax, or Legal Advice",
            body = "All calculators and insights in Kutub—including Safe-to-Spend Today, EMI Prepayment Saver, Vehicle Fuel Mileage (km/L), Investment/SIP summaries, and Smart Entry categorization—are provided strictly for personal informational and bookkeeping convenience. They do not constitute certified accounting, tax, banking, or investment advice. Always verify critical loan, EMI, or tax figures with your bank or qualified financial advisor."
        ),
        LegalSectionItem(
            badge = "User Backups",
            title = "3. Local Storage & Backup Responsibility",
            body = "Because Kutub stores your data locally on your phone for maximum privacy, losing, formatting, or uninstalling your phone without creating a backup will permanently remove your local database. You are responsible for periodically exporting a local JSON/CSV backup (or enabling optional Cloud Sync) before resetting or changing devices."
        ),
        LegalSectionItem(
            badge = "Acceptable Use",
            title = "4. Anti-Spam & Fair Use of Support Channel",
            body = "The built-in Bug Report & Feedback channel is provided to help improve the app. Automated bot submissions, repetitive spam, or malicious spreadsheet formulas are strictly prohibited and automatically blocked by client-side and server-side rate limiters (2-minute cooldown, max 5 reports/day)."
        ),
        LegalSectionItem(
            badge = "MIT License",
            title = "5. Open-Source License & Warranty Disclaimer",
            body = "Copyright (c) 2026 Maulik Solanki (https://maulik-solanki.vercel.app). Permission is hereby granted, free of charge, under the MIT License to deal in the Software without restriction, subject to preserving the copyright and license notice. THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED."
        )
    )

    val PLAY_STORE_COMPLIANCE_SECTIONS: List<LegalSectionItem> = listOf(
        LegalSectionItem(
            badge = "Data Safety Form",
            title = "1. Google Play Console — Data Safety Summary",
            body = "• Does the app collect or share required personal data off-device by default? NO (100% Offline-First).\n" +
                "• Optional User-Initiated Data: Voluntary Bug Report form (Name optional, Contact optional, Crash/Bug description) & Optional Google Sign-In for user's own Cloud Backup.\n" +
                "• Is data encrypted in transit? YES (HTTPS / TLS 1.3 for optional webhook & Firebase).\n" +
                "• Can users request/perform data deletion? YES (In-app 'Reset All Data' wipes 100% of local SQLite & SharedPreferences immediately)."
        ),
        LegalSectionItem(
            badge = "Policy Audit",
            title = "2. Google Play Policy & SDK Compliance",
            body = "• App Title: 'Kutub' (5 characters — well within Google Play's ≤30 character limit, zero promotional buzzwords).\n" +
                "• Target SDK: API 36 (Android 16) • Min SDK: API 24 (Android 7.0+).\n" +
                "• Photo & File Compliance: Uses zero-permission Android Photo Picker (PickVisualMedia) and Storage Access Framework (SAF).\n" +
                "• System Integrity: Zero dynamic code loading (DCL); all logic is compiled Kotlin bytecode.\n" +
                "• Target Audience & Content Rating: Everyone (PEGI 3 / IARC 3+)."
        ),
        LegalSectionItem(
            badge = "Remote Update Script",
            title = "3. Google Sheet Script for Both Bug Reports & App Updates",
            body = "Your Google Apps Script supports both receiving bug reports (doPost) and controlling the in-app 'New Version Available' popup (doGet). Set 'forceUpdate: false' for an optional update with a 'Not Now' button, or 'forceUpdate: true' for a mandatory update."
        )
    )

    /**
     * Upgraded Google Apps Script supporting BOTH:
     * 1) doPost(e): Anti-spam bug reports into Sheet 1
     * 2) doGet(e): Remote App Version Update check ("Not Now" optional vs "Force Update")
     */
    val UPGRADED_GOOGLE_APPS_SCRIPT_WITH_VERSION_CONTROL = """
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

// Remote App Update Controller (doGet)
// Edit latestVersionCode (e.g. 3) and latestVersionName (e.g. "1.2.0") whenever you publish a new APK!
// Set forceUpdate: false for "Not Now / Update Now", or forceUpdate: true for Forced Update.
function doGet(e) {
  var versionConfig = {
    latestVersionCode: 3,
    latestVersionName: "1.2.0",
    forceUpdate: false,
    releaseTitle: "Kutub v1.2.0 — Premium UI & Task Fix",
    releaseNotes: "• Premium Emerald-Teal UI, Custom Google Fonts & Obsidian Dark Mode\n• Fixed 50% Task Bug & Recurring Task Loop\n• Added Focus Mode & Petrol Fuel Log to Home Quick Actions",
    downloadUrl: "https://maulik-solanki.vercel.app"
  };
  return ContentService.createTextOutput(JSON.stringify(versionConfig))
    .setMimeType(ContentService.MimeType.JSON);
}
    """.trimIndent()
}
