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
    const val CURRENT_VERSION_NAME = "1.3.0"
    const val CURRENT_VERSION_CODE = 4
    const val EFFECTIVE_DATE = "December 2026"
    const val DEFAULT_RELEASE_DOWNLOAD_URL = "https://github.com/Solanki-Maulik/Kutub-Offline-First-Daily-Life-Finance-Productivity-Super-App/releases/download/v1.3.0/Kutub.apk"

    private const val PREFS_NAME = "kutub_update_and_legal_prefs"
    private const val KEY_SNOOZED_VERSION_CODE = "snoozed_version_code"
    private const val KEY_SNOOZED_TIMESTAMP_MS = "snoozed_timestamp_ms"
    private const val KEY_ACCEPTED_LEGAL_V1 = "accepted_legal_terms_v1"
    private const val KEY_COMPLETED_LEGAL_AGE_GATE_V1 = "completed_legal_age_gate_v1"
    private const val KEY_CONSENT_USER_NAME = "consent_user_name_v1"
    private const val KEY_CONSENT_TIMESTAMP_MS = "consent_timestamp_ms_v1"
    private const val KEY_CONSENT_VERSION = "consent_version_v1"
    private const val KEY_CUSTOM_RELEASE_URL = "custom_github_or_apk_release_url"
    private const val SNOOZE_DURATION_MS = 24 * 60 * 60 * 1000L // 24 hours snooze for "Not Now"
    const val LEGAL_CONSENT_SCHEMA_VERSION = "DPDP-2023-2026-BNS2024-18PLUS-v1.3"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasAcceptedLegalTerms(context: Context): Boolean =
        prefs(context).getBoolean(KEY_COMPLETED_LEGAL_AGE_GATE_V1, false)

    fun setAcceptedLegalTerms(context: Context, accepted: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_ACCEPTED_LEGAL_V1, accepted)
            .putBoolean(KEY_COMPLETED_LEGAL_AGE_GATE_V1, accepted)
            .apply()
    }

    /**
     * Mandatory First-Run Name + Dual Legal & 18+ Age Consent Gate check.
     * Defaults to false so new users MUST enter their name and tick BOTH checkboxes
     * (1: Privacy Policy & Terms, 2: 18+ Age Eligibility & Cyber/Financial Law Safe Harbor)
     * before the app opens.
     */
    fun hasCompletedLegalAndAgeGate(context: Context): Boolean =
        prefs(context).getBoolean(KEY_COMPLETED_LEGAL_AGE_GATE_V1, false)

    fun recordLegalAndAgeConsent(
        context: Context,
        acceptedUserName: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val cleanName = acceptedUserName.trim().ifEmpty { FormatUtils.DEFAULT_USER_NAME_GUJARATI }
        prefs(context).edit()
            .putBoolean(KEY_ACCEPTED_LEGAL_V1, true)
            .putBoolean(KEY_COMPLETED_LEGAL_AGE_GATE_V1, true)
            .putString(KEY_CONSENT_USER_NAME, cleanName)
            .putLong(KEY_CONSENT_TIMESTAMP_MS, nowMillis)
            .putString(KEY_CONSENT_VERSION, LEGAL_CONSENT_SCHEMA_VERSION)
            .apply()
    }

    fun resetLegalAndAgeGateForReview(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_COMPLETED_LEGAL_AGE_GATE_V1, false)
            .apply()
    }

    fun getConsentAuditSummary(context: Context): String {
        val sp = prefs(context)
        val completed = sp.getBoolean(KEY_COMPLETED_LEGAL_AGE_GATE_V1, false)
        if (!completed) {
            return "Pending User Verification (18+ Age & 2024–2026 Cyber Law Consent Required)"
        }
        val name = sp.getString(KEY_CONSENT_USER_NAME, "")?.takeIf { it.isNotBlank() } ?: "Verified User"
        val ts = sp.getLong(KEY_CONSENT_TIMESTAMP_MS, 0L)
        val version = sp.getString(KEY_CONSENT_VERSION, LEGAL_CONSENT_SCHEMA_VERSION) ?: LEGAL_CONSENT_SCHEMA_VERSION
        val dateStr = if (ts > 0L) {
            java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                .format(java.util.Date(ts))
        } else {
            EFFECTIVE_DATE
        }
        return "Verified 18+ & Accepted by $name on $dateStr ($version)"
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
            latestVersionName = "1.4.0",
            latestVersionCode = CURRENT_VERSION_CODE + 1,
            isUpdateAvailable = true,
            forceUpdate = forceUpdate,
            releaseTitle = if (forceUpdate) {
                "Critical Security & Ledger Update (v1.4.0)"
            } else {
                "New Version Available — Kutub v1.4.0"
            },
            releaseNotes = "• 'By Friend (No Wallet Debit)' Mode in Expense, Income & Petrol Fuel Log\n" +
                "• Separate Per-Person Friend Expense & Income Calculation in People & Udhaar\n" +
                "• Compact Collapsible 18+ & 2024–2026 Cyber Law Consent Gate\n" +
                "• Fixed Money Tab Top Margin & Added 1-Tap Close AI Tab Button",
            downloadUrl = downloadUrl,
            isSimulatedPreview = true
        )
    }

    val PRIVACY_POLICY_SECTIONS: List<LegalSectionItem> = listOf(
        LegalSectionItem(
            badge = "100% Offline-First",
            title = "1. On-Device Data Ownership & Zero-Collection Safe Harbor",
            body = "Kutub (કુટુંબ) is engineered as a 100% offline-first personal utility. All financial transactions, account balances, Udhaar (debt/loan) records, friend-paid logs, tasks, daily timetables, habits, notes, vehicle fuel logs, and meditation history are stored locally on your Android device inside a private, sandboxed SQLite (Room) database and private SharedPreferences. Because the developer does not collect, store, or process your personal financial database on any external server by default, Kutub avoids server-side Data Fiduciary breach risks and fines."
        ),
        LegalSectionItem(
            badge = "DPDP Act & Rules 2025–2026",
            title = "2. DPDP Act 2023 & Notified DPDP Rules (2025–2026 Compliance)",
            body = "• Affirmative Consent & Notice (Section 6, DPDP Act 2023 & DPDP Rules 2025/2026): Before opening Kutub, your explicit, free, specific, and informed affirmative consent is recorded on-device with a verifiable timestamp.\n" +
                "• 18+ Age & Verifiable Guardian Consent (Section 9, DPDP Act & 2025–2026 Rules): Any person under 18 years of age is classified as a minor. Kutub does not track, profile, or target minors. Users must be 18+ years of age (or use the app strictly under verifiable parental/legal guardian consent).\n" +
                "• Data Principal Rights & 1-Tap Erasure (Sections 11–14 & DPBI Norms): You can inspect, export (JSON/CSV), correct, or permanently erase 100% of your data at any time via Settings -> Reset All Data."
        ),
        LegalSectionItem(
            badge = "Zero Broad Permissions",
            title = "3. Minimal Android Permissions Policy (2024–2026 Play Policy)",
            body = "• No Storage / Media Spying: Kutub never requests READ_EXTERNAL_STORAGE, WRITE_EXTERNAL_STORAGE, or READ_MEDIA_IMAGES. When you attach a receipt photo or export/restore a JSON or CSV backup, the app uses Android's zero-permission system Photo Picker and Storage Access Framework.\n" +
                "• Biometric Lock (USE_BIOMETRIC): Used strictly on-device via Android's BiometricPrompt when you enable App Lock in Settings. Your fingerprint or face data never leaves your hardware security module.\n" +
                "• Notifications (POST_NOTIFICATIONS): Used only on-device to trigger local bill, task, and habit reminders."
        ),
        LegalSectionItem(
            badge = "AI & Cloud Disclosure",
            title = "4. Optional Cloud Sync & MeitY 2024–2026 AI Transparency",
            body = "• On-Device Smart Entry: Natural-language expense, task, and Udhaar entry includes a 100% local on-device parser (<5ms) that works without internet.\n" +
                "• MeitY AI Advisory (2024–2026) & 1-Tap Disable: If you optionally use the AI Assistant, AI responses are generated algorithmically for informational convenience only and may contain inaccuracies. You can turn OFF and hide the AI Assistant in 1 tap anytime from the top of the More tab or inside the AI screen."
        ),
        LegalSectionItem(
            badge = "Future-Proof & Contact",
            title = "5. Future Laws (Digital India Act) & Grievance Officer Contact",
            body = "• Evergreen Future-Law Alignment: This privacy architecture automatically aligns with successor legislation, including the upcoming Digital India Act (DIA) and future Data Protection Board of India (DPBI) directives, by keeping user records under the user's exclusive local custody.\n" +
                "• Developer & Data Grievance Contact: Maulik Solanki • Email: mrmaulik1112@gmail.com • Portfolio: https://maulik-solanki.vercel.app"
        )
    )

    val TERMS_AND_CONDITIONS_SECTIONS: List<LegalSectionItem> = listOf(
        LegalSectionItem(
            badge = "18+ Contract Law",
            title = "1. 18+ Age Eligibility & Competency to Contract",
            body = "Under Section 11 of the Indian Contract Act, 1872, Section 9 of the Digital Personal Data Protection Act, 2023, and the notified DPDP Rules (2025–2026), you must be at least 18 years of age and of sound mind to independently enter into a legally binding agreement. By ticking the 18+ confirmation checkbox on the welcome screen, you represent and warrant that you are 18+ years old (or that your parent/legal guardian has reviewed and accepted these terms on your behalf)."
        ),
        LegalSectionItem(
            badge = "RBI / SEBI 2024–2026",
            title = "2. Non-Custodial, Non-Lending & Non-Advisory Safe Harbor",
            body = "• RBI Digital Lending & Payment Safe Harbor (2024–2026): Kutub (કુટુંબ) is purely a personal offline calculator and notebook (digital bahi-khata / diary). Kutub does NOT hold, transfer, process, lend, pool, or collect real money, UPI payments, or deposits, and is not a bank, NBFC, Digital Lending App (DLA), or payment intermediary under Reserve Bank of India (RBI) regulations.\n" +
                "• SEBI 2024–2026 Unregistered Advisory Safe Harbor: Calculators such as Safe-to-Spend, EMI Prepayment Saver, Fuel Mileage (km/L), Investment/SIP trackers, and Udhaar/Friend split logs are for personal mathematical convenience only and do not constitute SEBI-registered investment advice, stock tips, tax advice, or legally enforceable debt claims."
        ),
        LegalSectionItem(
            badge = "BNS 2024 & IT Act",
            title = "3. Bharatiya Nyaya Sanhita (BNS) 2024, BSA 2024 & IT Act Compliance",
            body = "• Modernized 2024–2026 Cyber & Criminal Law Compliance: Effective July 2024, the Bharatiya Nyaya Sanhita (BNS, 2023/2024) and Bharatiya Sakshya Adhiniyam (BSA, 2023/2024) govern cyber offenses and electronic records alongside the Information Technology Act, 2000. You agree to use Kutub strictly for lawful personal bookkeeping and never for fraudulent records, impersonation, or unlawful acts.\n" +
                "• User Device & Backup Responsibility: Because all records reside locally on your device, you are solely responsible for device security (PIN/Biometric App Lock) and periodic JSON/CSV backups. Self-entered local logs are personal notes and not certified third-party electronic evidence under Section 63 of the BSA 2024."
        ),
        LegalSectionItem(
            badge = "2026+ Future Laws",
            title = "4. Evergreen Future-Law Adaptation & Remote Update Clause",
            body = "• Automatic Adaptation to Upcoming Laws (2026 & Beyond): All references to existing statutes automatically extend to their 2024, 2025, 2026, and future amendments, subordinate rules, or replacement enactments (including the Digital India Act, future DPBI notifications, and global digital safety standards).\n" +
                "• Severability & Mandatory Compliance Updates: If any future law modifies a requirement, that provision shall be enforced to the maximum extent required by law without invalidating the remaining terms, and mandatory legal updates can be delivered immediately via Kutub's remote version-check notice."
        ),
        LegalSectionItem(
            badge = "MIT License & Zero Fine Shield",
            title = "5. Open-Source MIT License, Limitation of Liability & Indemnity",
            body = "Copyright (c) 2026 Maulik Solanki (https://maulik-solanki.vercel.app). Released free of charge under the open-source MIT License. THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND. TO THE MAXIMUM EXTENT PERMITTED BY APPLICABLE 2024–2026 AND FUTURE LAWS, THE DEVELOPER SHALL NOT BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, OR REGULATORY PENALTIES, FINES, DATA LOSS, OR FINANCIAL DISPUTES BETWEEN FRIENDS OR THIRD PARTIES ARISING FROM YOUR USE OF THE APP. Governed by the laws of India."
        )
    )

    val PLAY_STORE_COMPLIANCE_SECTIONS: List<LegalSectionItem> = listOf(
        LegalSectionItem(
            badge = "2023–2026+ Law Shield",
            title = "1. Comprehensive 2023, 2024, 2025, 2026 & Future Cyber Law Audit",
            body = "• DPDP Act 2023 + Notified DPDP Rules (2025–2026): Mandatory pre-entry affirmative consent gate + 18+ age verification checkbox + 1-tap data export & erasure.\n" +
                "• Bharatiya Nyaya Sanhita (BNS) 2024 & BSA 2024: Explicit lawful-use covenant and self-authored electronic note disclaimer.\n" +
                "• RBI & SEBI 2024–2026 Safe Harbor: Non-custodial, non-lending, non-advisory offline calculator disclosure.\n" +
                "• Future Digital India Act (DIA) & Evergreen Clause: Automatic statutory successor coverage + remote Force-Update capability via Google Sheet."
        ),
        LegalSectionItem(
            badge = "Data Safety Form",
            title = "2. Google Play Console — Data Safety Summary",
            body = "• Does the app collect or share required personal data off-device by default? NO (100% Offline-First).\n" +
                "• Optional User-Initiated Data: Voluntary Bug Report form (Name optional, Contact optional, Crash/Bug description) & Optional Google Sign-In for user's own Cloud Backup.\n" +
                "• Is data encrypted in transit? YES (HTTPS / TLS 1.3 for optional webhook & Firebase).\n" +
                "• Can users request/perform data deletion? YES (In-app 'Reset All Data' wipes 100% of local SQLite & SharedPreferences immediately)."
        ),
        LegalSectionItem(
            badge = "Remote Update Script",
            title = "3. Google Sheet Script for Both Bug Reports & App Updates",
            body = "Your Google Apps Script supports both receiving bug reports (doPost) and controlling the in-app 'New Version Available' popup (doGet). Set 'forceUpdate: false' for an optional update with a 'Not Now' button, or 'forceUpdate: true' for a mandatory update if a future law ever requires all users to upgrade."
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
// Edit latestVersionCode (e.g. 4) and latestVersionName (e.g. "1.3.0") whenever you publish a new APK!
// Set forceUpdate: false for "Not Now / Update Now", or forceUpdate: true for Forced Update.
function doGet(e) {
  var versionConfig = {
    latestVersionCode: 4,
    latestVersionName: "1.3.0",
    forceUpdate: false,
    releaseTitle: "Kutub v1.3.0 — Friend Ledger, 2024–2026+ Cyber Law Shield & 5 UI Themes",
    releaseNotes: "• 'By Friend (No Wallet Debit)' Mode in Expense, Income & Petrol Fuel Log\n• Separate Per-Person Friend Expense & Income Calculation in People & Udhaar\n• Compact Collapsible 18+ & 2023–2026+ Cyber Law Consent Gate (DPDP Rules 2025/2026, BNS 2024 & Future Laws)\n• 5 Custom UI Color Accent Themes, Fixed Money Tab Top Margin & 1-Tap Close AI Tab Button",
    downloadUrl: "https://github.com/Solanki-Maulik/Kutub-Offline-First-Daily-Life-Finance-Productivity-Super-App/releases/download/v1.3.0/Kutub.apk"
  };
  return ContentService.createTextOutput(JSON.stringify(versionConfig))
    .setMimeType(ContentService.MimeType.JSON);
}
    """.trimIndent()
}
