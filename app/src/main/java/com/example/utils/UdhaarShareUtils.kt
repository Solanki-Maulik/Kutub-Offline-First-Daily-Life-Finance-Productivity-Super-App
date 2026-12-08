package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.Person
import com.example.data.UdhaarEntry
import com.example.data.UdhaarRepayment

object UdhaarShareUtils {

    /**
     * Normalizes an entered phone number for WhatsApp `wa.me` links.
     * Automatically prepends India country code (91) for 10-digit mobile numbers.
     */
    fun normalizeWhatsAppPhone(rawPhone: String): String {
        val digitsOnly = rawPhone.filter { it.isDigit() }
        return when {
            digitsOnly.length == 10 -> "91$digitsOnly"
            digitsOnly.length == 11 && digitsOnly.startsWith("0") -> "91${digitsOnly.drop(1)}"
            digitsOnly.length >= 11 -> digitsOnly
            else -> ""
        }
    }

    private fun formatDueDateLine(dueDate: Long?): String {
        if (dueDate == null || dueDate <= 0L) return ""
        val formattedDate = FormatUtils.formatDate(dueDate)
        return when (val dueStatus = FormatUtils.calculateDueStatus(dueDate)) {
            is com.example.data.DueStatus.Overdue ->
                "⚠️ *Due Date:* $formattedDate (*OVERDUE by ${dueStatus.days} day${if (dueStatus.days == 1L) "" else "s"}*)"
            com.example.data.DueStatus.DueToday ->
                "⏰ *Due Date:* $formattedDate (*DUE TODAY*)"
            is com.example.data.DueStatus.DueSoon ->
                "⏰ *Due Date:* $formattedDate (Due in ${dueStatus.days} day${if (dueStatus.days == 1L) "" else "s"})"
            is com.example.data.DueStatus.DueLater ->
                "📅 *Due Date:* $formattedDate"
            com.example.data.DueStatus.None -> ""
        }
    }

    /**
     * Builds a personalized WhatsApp message for a single Udhaar entry,
     * addressed directly to [person.name] with the exact amount, date, due date, and note/reason.
     */
    fun buildSingleEntryWhatsAppText(
        person: Person,
        entry: UdhaarEntry,
        repaymentsForEntry: List<UdhaarRepayment> = emptyList(),
        senderName: String = ""
    ): String {
        val cleanSender = senderName.trim().takeIf { it.isNotBlank() && it != "કુતુબ" } ?: "Kutub User"
        val entryDateStr = FormatUtils.formatDate(entry.date)
        val paidSoFar = (entry.amount - entry.remainingAmount).coerceAtLeast(0.0)
        val dueLine = if (!entry.isSettled) formatDueDateLine(entry.dueDate) else ""
        val sb = StringBuilder()

        if (entry.type == "GAVE") {
            sb.appendLine("Namaste *${person.name}* 🙏,")
            sb.appendLine("Friendly payment reminder from *$cleanSender*:")
            sb.appendLine()
            sb.appendLine("💰 *Amount to Pay:* *${FormatUtils.formatInr(entry.remainingAmount)}*")
            if (paidSoFar > 0.0) {
                sb.appendLine("   *(Total Given: ${FormatUtils.formatInr(entry.amount)} • Paid so far: ${FormatUtils.formatInr(paidSoFar)})*")
            }
            sb.appendLine("📅 *Taken On:* $entryDateStr (${entry.account})")
            if (entry.note.isNotBlank()) {
                sb.appendLine("📝 *Note / Reason:* ${entry.note}")
            }
            if (dueLine.isNotBlank()) {
                sb.appendLine(dueLine)
            }
            if (repaymentsForEntry.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("✅ *Previous Part-Payments:*")
                repaymentsForEntry.sortedBy { it.date }.forEach { rep ->
                    sb.appendLine("• ${FormatUtils.formatInr(rep.amount)} on ${FormatUtils.formatDate(rep.date)}" +
                        if (rep.note.isNotBlank()) " (${rep.note})" else "")
                }
            }
            sb.appendLine()
            if (entry.isSettled) {
                sb.appendLine("✅ This entry of ${FormatUtils.formatInr(entry.amount)} is now *Fully Settled*. Thank you! 🙏")
            } else {
                val dueHint = if (entry.dueDate != null) " by *${FormatUtils.formatDate(entry.dueDate)}*" else ""
                sb.appendLine("Please send *${FormatUtils.formatInr(entry.remainingAmount)}*$dueHint via UPI or Cash whenever convenient. Thank you! 🙏")
            }
        } else {
            sb.appendLine("Namaste *${person.name}* 🙏,")
            sb.appendLine("Udhaar record update from *$cleanSender*:")
            sb.appendLine()
            sb.appendLine("📌 *Amount I Borrowed from You:* *${FormatUtils.formatInr(entry.remainingAmount)}* pending")
            if (paidSoFar > 0.0) {
                sb.appendLine("   *(Total: ${FormatUtils.formatInr(entry.amount)} • Returned so far: ${FormatUtils.formatInr(paidSoFar)})*")
            }
            sb.appendLine("📅 *Date:* $entryDateStr")
            if (entry.note.isNotBlank()) {
                sb.appendLine("📝 *Note / Reason:* ${entry.note}")
            }
            if (dueLine.isNotBlank()) {
                sb.appendLine(dueLine)
            }
        }
        sb.appendLine("— *$cleanSender* (via Kutub)")
        return sb.toString().trim()
    }

    /**
     * Builds a personalized, recipient-friendly WhatsApp message for [person.name]
     * showing the exact amount to pay/receive, due dates, overdue highlights, and notes for every active entry.
     */
    fun buildLedgerSummaryText(
        person: Person,
        entries: List<UdhaarEntry>,
        repayments: List<UdhaarRepayment>,
        currentDateStr: String = FormatUtils.formatDate(System.currentTimeMillis()),
        senderName: String = ""
    ): String {
        val cleanSender = senderName.trim().takeIf { it.isNotBlank() && it != "કુતુબ" } ?: ""
        val totalGave = entries.filter { it.type == "GAVE" }.sumOf { it.amount }
        val totalTook = entries.filter { it.type == "TOOK" }.sumOf { it.amount }
        val remainingToReceive = entries.filter { it.type == "GAVE" && !it.isSettled }.sumOf { it.remainingAmount }
        val remainingToPay = entries.filter { it.type == "TOOK" && !it.isSettled }.sumOf { it.remainingAmount }
        val netBalance = remainingToReceive - remainingToPay

        val activeEntries = entries.filter { !it.isSettled }.sortedWith(
            compareBy<UdhaarEntry> { it.dueDate ?: Long.MAX_VALUE }.thenByDescending { it.date }
        )
        val settledEntries = entries.filter { it.isSettled }.sortedByDescending { it.date }

        val sb = StringBuilder()
        sb.appendLine("Namaste *${person.name}* 🙏,")
        if (cleanSender.isNotBlank()) {
            sb.appendLine("Here is our updated Udhaar / Khata summary from *$cleanSender* (as of $currentDateStr):")
        } else {
            sb.appendLine("Here is our updated Udhaar / Khata summary (as of $currentDateStr):")
        }
        sb.appendLine("----------------------------------")

        when {
            netBalance > 0 -> {
                sb.appendLine("💰 *Total Pending from ${person.name}:* *${FormatUtils.formatInr(netBalance)}*")
                sb.appendLine("*(Amount to be paid by ${person.name})*")
            }
            netBalance < 0 -> {
                sb.appendLine("📌 *Pending to Pay ${person.name}:* *${FormatUtils.formatInr(kotlin.math.abs(netBalance))}*")
                sb.appendLine("*(Amount I owe ${person.name})*")
            }
            else -> {
                sb.appendLine("✅ *All Settled! (₹0 Pending)*")
            }
        }

        // Find earliest upcoming or overdue due date across active "GAVE" entries
        val nextDueEntry = activeEntries
            .filter { it.type == "GAVE" && it.dueDate != null && it.dueDate > 0L }
            .minByOrNull { it.dueDate!! }
        if (nextDueEntry != null) {
            val dueHeadline = formatDueDateLine(nextDueEntry.dueDate)
            if (dueHeadline.isNotBlank()) {
                sb.appendLine(dueHeadline)
            }
        }
        sb.appendLine("----------------------------------")

        if (activeEntries.isNotEmpty()) {
            sb.appendLine("\n📋 *Pending Details (${activeEntries.size}):*")
            activeEntries.forEachIndexed { idx, entry ->
                val dateStr = FormatUtils.formatDate(entry.date)
                val directionLabel = if (entry.type == "GAVE") {
                    "Taken by ${person.name}"
                } else {
                    "Given by ${person.name}"
                }
                val paidPart = (entry.amount - entry.remainingAmount).coerceAtLeast(0.0)
                val amountDetail = if (paidPart > 0.0) {
                    "*${FormatUtils.formatInr(entry.remainingAmount)} pending* (of ${FormatUtils.formatInr(entry.amount)})"
                } else {
                    "*${FormatUtils.formatInr(entry.remainingAmount)}*"
                }
                sb.appendLine("${idx + 1}. $amountDetail — $directionLabel on *$dateStr*")
                if (entry.note.isNotBlank()) {
                    sb.appendLine("   📝 *Note:* ${entry.note}")
                }
                if (entry.dueDate != null) {
                    val dueLine = formatDueDateLine(entry.dueDate)
                    if (dueLine.isNotBlank()) {
                        sb.appendLine("   $dueLine")
                    }
                }
                val entryRepayments = repayments.filter { it.entryId == entry.id }.sortedBy { it.date }
                entryRepayments.forEach { rep ->
                    val repDate = FormatUtils.formatDate(rep.date)
                    sb.appendLine("   ✅ *Part Paid:* ${FormatUtils.formatInr(rep.amount)} on $repDate" +
                        if (rep.note.isNotBlank()) " (${rep.note})" else "")
                }
            }
        }

        if (settledEntries.isNotEmpty()) {
            sb.appendLine("\n✅ *Settled History (${settledEntries.size}):*")
            settledEntries.take(5).forEach { entry ->
                val dateStr = FormatUtils.formatDate(entry.date)
                val noteSuffix = if (entry.note.isNotBlank()) " — ${entry.note}" else ""
                sb.appendLine("• $dateStr: ${FormatUtils.formatInr(entry.amount)}$noteSuffix [SETTLED]")
            }
        }

        sb.appendLine("\n📊 *Overall Totals:*")
        sb.appendLine("• Total Taken by ${person.name}: ${FormatUtils.formatInr(totalGave)}")
        if (totalTook > 0.0) {
            sb.appendLine("• Total Given by ${person.name}: ${FormatUtils.formatInr(totalTook)}")
        }

        if (netBalance > 0) {
            sb.appendLine("\nPlease send *${FormatUtils.formatInr(netBalance)}* via UPI or Cash by the due date whenever convenient. Thank you! 🙏")
        }
        val footerAuthor = if (cleanSender.isNotBlank()) "— *$cleanSender* (via Kutub)" else "— Sent via Kutub"
        sb.appendLine(footerAuthor)
        return sb.toString().trim()
    }

    /**
     * Opens WhatsApp directly to [person.phone] (if saved) with [messageText],
     * or falls back to the system share sheet if no phone number is present or WhatsApp is unavailable.
     */
    fun launchWhatsAppOrShare(
        context: Context,
        person: Person,
        messageText: String
    ) {
        val cleanPhone = normalizeWhatsAppPhone(person.phone)
        if (cleanPhone.isNotEmpty()) {
            try {
                val waUri = Uri.parse("https://wa.me/$cleanPhone?text=${Uri.encode(messageText)}")
                val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                    setPackage("com.whatsapp")
                }
                context.startActivity(waIntent)
                return
            } catch (_: Exception) {
                try {
                    val browserWaUri = Uri.parse("https://wa.me/$cleanPhone?text=${Uri.encode(messageText)}")
                    context.startActivity(Intent(Intent.ACTION_VIEW, browserWaUri))
                    return
                } catch (_: Exception) {
                    // Fall through to standard share chooser
                }
            }
        }

        // Try direct WhatsApp share first, then general chooser
        try {
            val waSendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_SUBJECT, "Udhaar Reminder - ${person.name}")
                putExtra(Intent.EXTRA_TEXT, messageText)
            }
            context.startActivity(waSendIntent)
        } catch (_: Exception) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Udhaar Summary - ${person.name}")
                putExtra(Intent.EXTRA_TEXT, messageText)
            }
            val chooser = Intent.createChooser(sendIntent, "Send WhatsApp / Share with ${person.name}")
            context.startActivity(chooser)
        }
    }

    fun shareSummary(
        context: Context,
        person: Person,
        entries: List<UdhaarEntry>,
        repayments: List<UdhaarRepayment>,
        senderName: String = ""
    ) {
        val summaryText = buildLedgerSummaryText(
            person = person,
            entries = entries,
            repayments = repayments,
            senderName = senderName
        )
        launchWhatsAppOrShare(context, person, summaryText)
    }

    fun shareSingleEntryReminder(
        context: Context,
        person: Person,
        entry: UdhaarEntry,
        repaymentsForEntry: List<UdhaarRepayment> = emptyList(),
        senderName: String = ""
    ) {
        val messageText = buildSingleEntryWhatsAppText(
            person = person,
            entry = entry,
            repaymentsForEntry = repaymentsForEntry,
            senderName = senderName
        )
        launchWhatsAppOrShare(context, person, messageText)
    }
}
