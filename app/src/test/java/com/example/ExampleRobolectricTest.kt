package com.example

import com.example.data.Habit
import com.example.data.HabitLog
import com.example.data.TaskItem
import com.example.utils.FormatUtils
import com.example.utils.HabitUtils
import com.example.utils.LocalAiFallbackEngine
import com.example.utils.TaskUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun `verify greeting, habit streak, task streak, and multi-module AI data entry`() {

        // Verify Morning, Afternoon, Evening, and Night greetings
        val morning = FormatUtils.computeGreetingTimeSnapshot(overridePeriod = "MORNING")
        assertEquals("Good morning", morning.greetingEnglish)
        assertEquals("સુપ્રભાત", morning.greetingGujarati)

        val afternoon = FormatUtils.computeGreetingTimeSnapshot(overridePeriod = "AFTERNOON")
        assertEquals("Good afternoon", afternoon.greetingEnglish)
        assertEquals("શુભ બપોર", afternoon.greetingGujarati)

        val evening = FormatUtils.computeGreetingTimeSnapshot(overridePeriod = "EVENING")
        assertEquals("Good evening", evening.greetingEnglish)
        assertEquals("શુભ સાંજ", evening.greetingGujarati)

        val night = FormatUtils.computeGreetingTimeSnapshot(overridePeriod = "NIGHT")
        assertEquals("Good night", night.greetingEnglish)
        assertEquals("શુભ રાત્રિ", night.greetingGujarati)
        assertTrue(night.formattedTime.isNotBlank())

        // Verify newly created habit does not jump to 33 streak before any prior days have elapsed
        val now = System.currentTimeMillis()
        val todayIso = HabitUtils.getTodayIso()
        val newNoSpendHabit = Habit(
            id = 1L,
            name = "No Junk Food",
            moneyRuleType = "NO_SPEND_DAY",
            createdAt = now
        )
        val statsDay1 = HabitUtils.computeHabitStats(
            habit = newNoSpendHabit,
            selectedDateIso = todayIso,
            logsForHabit = listOf(HabitLog(habitId = 1L, dateIso = todayIso, status = "COMPLETED")),
            transactions = emptyList(),
            goalContributions = emptyList()
        )
        assertEquals(1, statsDay1.currentStreak)
        assertEquals(1, statsDay1.longestStreak)

        // Verify Task Day Streak calculation (completing 1 task sets streak = 1, unchecking resets to 0)
        val completedTask = TaskItem(
            id = 1L,
            title = "Log daily expenses",
            status = "DONE",
            completedAt = now
        )
        val (streakAfterDone, bestAfterDone, _) = TaskUtils.computeStreakFromTasks(listOf(completedTask), previousMaxStreak = 0)
        assertEquals(1, streakAfterDone)
        assertEquals(1, bestAfterDone)

        val uncompletedTask = completedTask.copy(status = "TODO", completedAt = null)
        val (streakAfterUncheck, _, _) = TaskUtils.computeStreakFromTasks(listOf(uncompletedTask), previousMaxStreak = bestAfterDone)
        assertEquals(0, streakAfterUncheck)

        // Verify on-device AI fallback parser across financial + productivity modules
        val parsed = LocalAiFallbackEngine.parseSmartEntryLocally(
            "chai 20 cash, petrol 300 bank, got 5000 from Raj, task pay electricity bill, habit morning walk, schedule client meeting 4pm, note tax receipt saved",
            listOf("Cash", "Bank", "UPI"),
            listOf("Food", "Transport", "Udhaar")
        )
        assertEquals(7, parsed.entries.size)
        assertEquals(20.0, parsed.entries[0].amount, 0.01)
        assertEquals(300.0, parsed.entries[1].amount, 0.01)
        assertEquals("UDHAAR_GOT", parsed.entries[2].entryKind)
        assertEquals("TASK", parsed.entries[3].entryKind)
        assertTrue(parsed.entries[3].isReadyToSave)
        assertEquals("HABIT", parsed.entries[4].entryKind)
        assertTrue(parsed.entries[4].isReadyToSave)
        assertEquals("SCHEDULE", parsed.entries[5].entryKind)
        assertTrue(parsed.entries[5].isReadyToSave)
        assertEquals("NOTE", parsed.entries[6].entryKind)
        assertTrue(parsed.entries[6].isReadyToSave)

        // Verify Vehicle Fuel Mileage & Service Tracker calculations
        val fuelLogs = listOf(
            com.example.utils.FuelLogEntry(
                id = 1L,
                vehicleName = "Honda Activa",
                odometerKm = 12400.0,
                litres = 4.0,
                totalCostInr = 384.0,
                pricePerLitre = 96.0,
                nextServiceKm = 15000.0
            ),
            com.example.utils.FuelLogEntry(
                id = 2L,
                vehicleName = "Honda Activa",
                odometerKm = 12610.0,
                litres = 4.0,
                totalCostInr = 384.0,
                pricePerLitre = 96.0,
                nextServiceKm = 15000.0
            )
        )
        val mileageStats = com.example.utils.DailyToolkitUtils.computeVehicleMileageStats(fuelLogs)
        assertEquals(210.0, mileageStats.totalDistanceKm, 0.01)
        assertEquals(52.5, mileageStats.averageKmPerLitre, 0.01)
        assertEquals(384.0 / 210.0, mileageStats.costPerKmInr, 0.01)

        // Verify Single-Entry Draft -> Later Odometer Edit Mileage Calculation
        val singleDraftEdited = listOf(
            com.example.utils.FuelLogEntry(
                id = 10L,
                vehicleName = "Honda Activa",
                odometerKm = 15000.0,
                endOdometerKm = 15160.0,
                litres = 3.2,
                totalCostInr = 320.0,
                pricePerLitre = 100.0,
                isDraft = false
            )
        )
        val editedDraftStats = com.example.utils.DailyToolkitUtils.computeVehicleMileageStats(singleDraftEdited)
        assertEquals(160.0, editedDraftStats.totalDistanceKm, 0.01)
        assertEquals(50.0, editedDraftStats.averageKmPerLitre, 0.01)
        assertEquals(2.0, editedDraftStats.costPerKmInr, 0.01)

        // Verify Live Meditation Countdown & 4-4-6 Breathing Pacer
        assertEquals("10:00", com.example.utils.DailyToolkitUtils.formatTimerMmSs(600))
        assertEquals("Breathe In", com.example.utils.DailyToolkitUtils.computeBreathingPhase(1).label)
        assertEquals("Hold Gently", com.example.utils.DailyToolkitUtils.computeBreathingPhase(5).label)
        assertEquals("Breathe Out", com.example.utils.DailyToolkitUtils.computeBreathingPhase(10).label)

        // Verify Safe-to-Spend & Subscription Burn
        val subs = listOf(
            com.example.utils.SubscriptionItem(
                name = "WiFi",
                amountInr = 500.0,
                billingCycle = "MONTHLY",
                nextRenewalMillis = now + 86_400_000L
            )
        )
        val safeSpend = com.example.utils.DailyToolkitUtils.computeSafeToSpend(
            totalBalanceInr = 15500.0,
            unpaidBillsInr = 3000.0,
            subscriptions = subs
        )
        assertEquals(500.0, safeSpend.monthlySubscriptionBurnInr, 0.01)
        assertEquals(12000.0, safeSpend.netAvailableForMonthInr, 0.01)
        assertTrue(safeSpend.safeDailySpendInr > 0.0)

        // Verify EMI Prepayment Saver & WhatsApp Reminder
        val emiRes = com.example.utils.DailyToolkitUtils.calculateEmiAndPrepayment(
            principal = 500000.0,
            annualRatePercent = 9.5,
            tenureMonths = 60,
            extraMonthlyPayment = 2000.0
        )
        assertTrue(emiRes.monthlyEmi > 10000.0)
        assertTrue(emiRes.interestSaved > 15000.0)
        assertTrue(emiRes.monthsSaved >= 8)

        val gujReminder = com.example.utils.DailyToolkitUtils.buildWhatsAppReminderText(
            personName = "Raj",
            amountInr = 1500.0,
            upiId = "kutub@upi",
            language = "GUJARATI"
        )
        assertTrue(gujReminder.contains("Raj"))
        assertTrue(gujReminder.contains("kutub@upi"))

        val wrapScore = com.example.utils.DailyToolkitUtils.computeDailyWrapUpScore(
            loggedExpenseToday = true,
            completedTasksToday = 2,
            completedHabitsToday = 2,
            meditationMinutesToday = 10
        )
        assertEquals(100, wrapScore.scorePercent)

        // Verify SupportAndFeedbackUtils anti-spam, rate limiting, and Google Sheet formula sanitization
        assertEquals("'=IMPORTXML(\"http://evil\")", com.example.utils.SupportAndFeedbackUtils.sanitizeForSheetCell("=IMPORTXML(\"http://evil\")"))
        assertTrue(com.example.utils.SupportAndFeedbackUtils.isRepetitiveGibberish("aaaaaaaaaaaa"))
        assertEquals("https://maulik-solanki.vercel.app", com.example.utils.SupportAndFeedbackUtils.PORTFOLIO_URL)

        // Verify Today's Task completion rate & recurring task loop prevention:
        // Completing 1 DAILY task spawns tomorrow's TODO clone, which MUST NOT appear in Today's Tasks or drop % to 50%.
        val tomorrowMillis = now + 24L * 60L * 60L * 1000L
        val completedTodayRecurring = TaskItem(
            id = 101L,
            title = "Morning Workout",
            status = "DONE",
            dueDateTime = now,
            completedAt = now,
            repeatFrequency = "DAILY"
        )
        val spawnedTomorrowClone = TaskItem(
            id = 102L,
            title = "Morning Workout",
            status = "TODO",
            dueDateTime = tomorrowMillis,
            completedAt = null,
            repeatFrequency = "DAILY"
        )
        val todayFiltered = TaskUtils.filterTasksForTodayView(listOf(completedTodayRecurring, spawnedTomorrowClone), nowMillis = now)
        assertEquals(1, todayFiltered.size)
        assertEquals(101L, todayFiltered.first().id)

        val (completedTodayCount, totalTodayCount, completionPercent) =
            TaskUtils.computeTodayCompletionMetrics(listOf(completedTodayRecurring, spawnedTomorrowClone), nowMillis = now)
        assertEquals(1, totalTodayCount)
        assertEquals(1, completedTodayCount)
        assertEquals(100, completionPercent)

        // Verify AppUpdateAndLegalUtils remote update JSON parser (Optional "Not Now" vs Forced Update) & Legal docs
        val optionalUpdate = com.example.utils.AppUpdateAndLegalUtils.parseUpdateJsonPayload(
            """{"latestVersionCode":5,"latestVersionName":"1.4.0","forceUpdate":false,"releaseTitle":"Kutub v1.4.0","releaseNotes":"New features","downloadUrl":"https://maulik-solanki.vercel.app"}"""
        )
        assertTrue(optionalUpdate != null && optionalUpdate.isUpdateAvailable && !optionalUpdate.forceUpdate)
        assertEquals("1.4.0", optionalUpdate?.latestVersionName)

        val forcedUpdate = com.example.utils.AppUpdateAndLegalUtils.parseUpdateJsonPayload(
            """{"latestVersionCode":6,"latestVersionName":"1.5.0","forceUpdate":true,"releaseTitle":"Critical Update"}"""
        )
        assertTrue(forcedUpdate != null && forcedUpdate.isUpdateAvailable && forcedUpdate.forceUpdate)
        assertTrue(com.example.utils.AppUpdateAndLegalUtils.PRIVACY_POLICY_SECTIONS.size >= 5)
        assertTrue(com.example.utils.AppUpdateAndLegalUtils.PRIVACY_POLICY_SECTIONS.any { it.badge.contains("DPDP") && it.body.contains("2025–2026") })
        assertTrue(com.example.utils.AppUpdateAndLegalUtils.TERMS_AND_CONDITIONS_SECTIONS.size >= 5)
        assertTrue(com.example.utils.AppUpdateAndLegalUtils.TERMS_AND_CONDITIONS_SECTIONS.any { it.title.contains("18+") && it.body.contains("Indian Contract Act") })
        assertTrue(com.example.utils.AppUpdateAndLegalUtils.TERMS_AND_CONDITIONS_SECTIONS.any { it.badge.contains("BNS 2024") })
        assertTrue(com.example.utils.AppUpdateAndLegalUtils.TERMS_AND_CONDITIONS_SECTIONS.any { it.badge.contains("2026+ Future Laws") && it.body.contains("Digital India Act") })
        assertTrue(com.example.utils.AppUpdateAndLegalUtils.PLAY_STORE_COMPLIANCE_SECTIONS.size >= 3)

        // Verify "By Friend (No Wallet Debit)" ₹200 petrol does NOT deduct from wallet balance and computes separate per-person summary
        val cashAcc = com.example.data.Account(name = "Cash in Hand", type = "CASH", balance = 5000.0)
        val bankAcc = com.example.data.Account(name = "Bank Account", type = "BANK", balance = 10000.0)
        val tx1 = com.example.data.Transaction(
            id = 1,
            amount = 300.0,
            isIncome = false,
            category = "Food",
            account = "Cash in Hand",
            paymentMethod = "Cash",
            note = "Lunch",
            timestamp = now
        )
        val friendPetrolTx = com.example.data.Transaction(
            id = 999,
            amount = 200.0,
            isIncome = false,
            category = "Travel/Petrol",
            account = com.example.utils.AccountUtils.formatFriendAccountName("Rahul"),
            paymentMethod = com.example.utils.AccountUtils.BY_FRIEND_PAYMENT_METHOD,
            note = "Honda Activa Fuel (2.08L, Paid by Rahul)",
            timestamp = now
        )
        val snapshotWithFriendTx = com.example.utils.AccountUtils.buildAccountBalanceSnapshot(
            accounts = listOf(cashAcc, bankAcc),
            transactions = listOf(tx1, friendPetrolTx)
        )
        // Wallet total balance must remain identical (14700.0) and orphaned count must remain 0
        assertEquals(14700.0, snapshotWithFriendTx.totalBalance, 0.01)
        assertEquals(0, snapshotWithFriendTx.orphanedTransactionCount)
        assertTrue(com.example.utils.AccountUtils.reconcileBalances(listOf(cashAcc, bankAcc), listOf(tx1, friendPetrolTx)).isReconciled)

        val friendSummaries = com.example.utils.AccountUtils.buildFriendRecordSummaries(
            transactions = listOf(tx1, friendPetrolTx),
            people = listOf(com.example.data.Person(id = 7L, name = "Rahul"))
        )
        assertEquals(1, friendSummaries.size)
        assertEquals("Rahul", friendSummaries.first().personName)
        assertEquals(200.0, friendSummaries.first().friendPaidExpenseTotal, 0.01)

        // Verify UI Color Accent Palettes resolve properly
        assertEquals(com.example.ui.theme.AppThemePalette.OCEAN, com.example.ui.theme.AppThemePalette.fromId("OCEAN"))
        assertEquals(com.example.ui.theme.AppThemePalette.ROYAL, com.example.ui.theme.AppThemePalette.fromId("ROYAL"))
        assertEquals(com.example.ui.theme.AppThemePalette.CRIMSON, com.example.ui.theme.AppThemePalette.fromId("CRIMSON"))
        assertEquals(com.example.ui.theme.AppThemePalette.AMBER, com.example.ui.theme.AppThemePalette.fromId("AMBER"))

        // Verify Personalized WhatsApp Udhaar Message includes Person Name, Amount, Due Date, Overdue Status & Notes
        val udhaarPerson = com.example.data.Person(id = 11L, name = "Vikas Patel", phone = "9876543210")
        val twoDaysAgo = now - 2L * 86_400_000L
        val overdueEntry = com.example.data.UdhaarEntry(
            id = 501L,
            personId = 11L,
            type = "GAVE",
            amount = 2500.0,
            remainingAmount = 2000.0,
            note = "Shop inventory advance",
            date = now - 10L * 86_400_000L,
            dueDate = twoDaysAgo,
            isSettled = false
        )
        val singleMsg = com.example.utils.UdhaarShareUtils.buildSingleEntryWhatsAppText(
            person = udhaarPerson,
            entry = overdueEntry,
            senderName = "Maulik"
        )
        assertTrue(singleMsg.contains("Vikas Patel"))
        assertTrue(singleMsg.contains("Shop inventory advance"))
        assertTrue(singleMsg.contains("OVERDUE"))
        assertTrue(singleMsg.contains("Maulik"))

        val ledgerSummaryMsg = com.example.utils.UdhaarShareUtils.buildLedgerSummaryText(
            person = udhaarPerson,
            entries = listOf(overdueEntry),
            repayments = emptyList(),
            senderName = "Maulik"
        )
        assertTrue(ledgerSummaryMsg.contains("Vikas Patel"))
        assertTrue(ledgerSummaryMsg.contains("Shop inventory advance"))
        assertTrue(ledgerSummaryMsg.contains("Due Date:"))
        assertEquals("919876543210", com.example.utils.UdhaarShareUtils.normalizeWhatsAppPhone("9876543210"))
    }
}
