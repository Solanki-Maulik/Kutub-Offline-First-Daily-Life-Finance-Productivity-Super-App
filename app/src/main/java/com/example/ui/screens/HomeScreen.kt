package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.data.Account
import com.example.data.AccountType
import com.example.data.Transaction
import com.example.ui.components.*
import com.example.ui.theme.HeroDarkEmeraldEnd
import com.example.ui.theme.HeroDarkEmeraldMid
import com.example.ui.theme.HeroDarkEmeraldStart
import com.example.ui.theme.HeroEmeraldEnd
import com.example.ui.theme.HeroEmeraldMid
import com.example.ui.theme.HeroEmeraldStart
import com.example.utils.AccountUtils
import com.example.utils.CategoryUtils
import com.example.utils.FormatUtils
import com.example.viewmodel.FinanceViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: FinanceViewModel, navController: NavController) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE) }
    val userName by viewModel.userName.collectAsStateWithLifecycle()

    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val debts by viewModel.debts.collectAsStateWithLifecycle()
    val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()

    val overallToReceive by viewModel.overallToReceive.collectAsStateWithLifecycle()
    val overallToPay by viewModel.overallToPay.collectAsStateWithLifecycle()
    val overdueEntries by viewModel.overdueEntries.collectAsStateWithLifecycle()
    val allBills by viewModel.allBills.collectAsStateWithLifecycle()
    val pendingApprovals by viewModel.pendingApprovalRecurring.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val allScheduleEvents by viewModel.allScheduleEvents.collectAsStateWithLifecycle()
    val taskStats by viewModel.taskStats.collectAsStateWithLifecycle()
    val activeHabits by viewModel.activeHabits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()
    val allGoalContributions by viewModel.allGoalContributions.collectAsStateWithLifecycle()
    val enabledModules by viewModel.enabledModules.collectAsStateWithLifecycle()

    val overdueBills = remember(allBills) {
        val now = System.currentTimeMillis()
        allBills.filter { !it.isPaid && it.dueDate < now }
    }

    // Single-pass O(N) balance snapshot (reconciled across all accounts)
    val balanceSnapshot = remember(accounts, transactions) {
        AccountUtils.buildAccountBalanceSnapshot(accounts, transactions)
    }
    val totalBalance = balanceSnapshot.totalBalance
    val cashBalance = balanceSnapshot.cashBalance
    val bankBalance = FormatUtils.round2(
        balanceSnapshot.bankBalance + balanceSnapshot.upiBalance + balanceSnapshot.creditCardBalance
    )

    // Legacy debts compatibility
    val legacyOwedByMe = debts.filter { !it.isOwedToMe && !it.isSettled }.sumOf { it.amount }
    val legacyOwedToMe = debts.filter { it.isOwedToMe && !it.isSettled }.sumOf { it.amount }
    val totalOwedByMe = overallToPay + legacyOwedByMe
    val totalOwedToMe = overallToReceive + legacyOwedToMe

    fun formatMoney(amount: Double): String =
        if (privacyMode) "${FormatUtils.currentCurrencySymbol}••••" else FormatUtils.formatInr(amount)

    // Automatic phone clock & time-of-day greeting
    var currentNowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentNowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val greetingSnapshot = remember(currentNowMillis) {
        FormatUtils.computeGreetingTimeSnapshot(nowMillis = currentNowMillis)
    }
    val greeting = greetingSnapshot.greetingEnglish

    // Today's Spend calculation
    val todaySpend = remember(transactions) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        transactions
            .filter { !it.isIncome && it.category != "Transfer" && it.category != "Adjustment" && it.category != "Udhaar" && it.category != "Investment" && it.timestamp >= startOfDay }
            .sumOf { it.amount }
    }

    // This Month's Income, Expense, and Savings %
    val (monthIncome, monthExpense, savingsPercent) = remember(transactions) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfMonth = cal.timeInMillis

        val inc = transactions
            .filter { it.isIncome && it.category != "Transfer" && it.category != "Adjustment" && it.category != "Udhaar" && it.category != "Investment" && it.timestamp >= startOfMonth }
            .sumOf { it.amount }

        val exp = transactions
            .filter { !it.isIncome && it.category != "Transfer" && it.category != "Adjustment" && it.category != "Udhaar" && it.category != "Investment" && it.timestamp >= startOfMonth }
            .sumOf { it.amount }

        val savings = inc - exp
        val percent = if (inc > 0) ((savings / inc) * 100).toInt().coerceIn(0, 100) else 0

        Triple(inc, exp, percent)
    }

    // Latest 5 transactions
    val latestTransactions = remember(transactions) {
        transactions.take(5)
    }

    // Dialog & Sheet States
    var showQuickAddExpense by remember { mutableStateOf(false) }
    var showQuickAddIncome by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var showQuickNoteDialog by remember { mutableStateOf(false) }
    var showQuickTaskDialog by remember { mutableStateOf(false) }
    var showAddEventFromHome by remember { mutableStateOf(false) }
    var taskToEditFromHome by remember { mutableStateOf<com.example.data.TaskItem?>(null) }
    var eventToEditFromHome by remember { mutableStateOf<com.example.data.ScheduleEvent?>(null) }
    var showGlobalSearchDialog by remember { mutableStateOf(false) }
    var showAppQuickGuideDialog by remember { mutableStateOf(false) }
    var showBugReportDialog by remember { mutableStateOf(false) }
    var activeUpdateInfo by remember { mutableStateOf<com.example.utils.AppVersionUpdateInfo?>(null) }
    var showHomeGuideBanner by remember {
        mutableStateOf(!prefs.getBoolean("dismissed_home_quick_guide_v1", false))
    }
    var showAllAccountsInline by remember {
        mutableStateOf(prefs.getBoolean("home_balance_show_all_accounts_inline", true))
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Non-blocking remote version update check on startup when online
    LaunchedEffect(Unit) {
        val update = com.example.utils.AppUpdateAndLegalUtils.checkForAppUpdate(
            context = context,
            ignoreSnooze = false
        )
        if (update != null && update.isUpdateAvailable) {
            activeUpdateInfo = update
        }
    }

    if (activeUpdateInfo != null) {
        val info = activeUpdateInfo!!
        com.example.ui.components.AppVersionUpdateDialog(
            updateInfo = info,
            onDismissOrNotNow = {
                if (!info.isSimulatedPreview) {
                    com.example.utils.AppUpdateAndLegalUtils.snoozeOptionalUpdate(
                        context = context,
                        versionCode = info.latestVersionCode
                    )
                }
                activeUpdateInfo = null
            },
            onUpdateNowClick = { url ->
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                    )
                }
                if (!info.forceUpdate || info.isSimulatedPreview) {
                    activeUpdateInfo = null
                }
            }
        )
    }

    if (showAppQuickGuideDialog) {
        AppQuickGuideDialog(
            onDismiss = { showAppQuickGuideDialog = false },
            onOpenBugReport = {
                showAppQuickGuideDialog = false
                showBugReportDialog = true
            }
        )
    }

    if (showBugReportDialog) {
        BugReportAndFeedbackDialog(
            onDismiss = { showBugReportDialog = false },
            onShowMessage = { msg ->
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    if (showGlobalSearchDialog) {
        GlobalSearchDialog(
            viewModel = viewModel,
            navController = navController,
            onDismiss = { showGlobalSearchDialog = false }
        )
    }

    // Sheets & Dialogs
    if (showQuickAddExpense) {
        QuickAddBottomSheet(
            viewModel = viewModel,
            initialIsIncome = false,
            onDismiss = { showQuickAddExpense = false },
            onSuccess = { msg ->
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    if (showQuickAddIncome) {
        QuickAddBottomSheet(
            viewModel = viewModel,
            initialIsIncome = true,
            onDismiss = { showQuickAddIncome = false },
            onSuccess = { msg ->
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    if (showTransferDialog) {
        TransferDialog(
            accounts = accounts,
            transactions = transactions,
            initialFromAccount = accounts.firstOrNull()?.name ?: "",
            onDismiss = { showTransferDialog = false },
            onTransfer = { amount, from, to ->
                viewModel.addTransfer(amount, from, to, System.currentTimeMillis())
                showTransferDialog = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Transferred ${FormatUtils.formatInr(amount)} from $from to $to")
                }
            }
        )
    }

    if (showQuickNoteDialog) {
        QuickNoteDialog(
            onDismiss = { showQuickNoteDialog = false },
            onSave = { title, content ->
                viewModel.addNote(title, content)
                showQuickNoteDialog = false
                coroutineScope.launch { snackbarHostState.showSnackbar("Note \"$title\" saved!") }
            }
        )
    }

    if (showQuickTaskDialog) {
        AddTaskDialog(
            onDismiss = { showQuickTaskDialog = false },
            accounts = accounts,
            categories = categories,
            onSaveTask = { title, desc, prio, cat, due, repeat, subtasks, isMoney, amt, acc, lCat, reminder ->
                viewModel.addTask(
                    title = title,
                    description = desc,
                    priority = prio,
                    category = cat,
                    dueDateTime = due ?: System.currentTimeMillis(),
                    repeatFrequency = repeat,
                    subtasks = subtasks,
                    isLinkedToMoney = isMoney,
                    linkedAmount = amt,
                    linkedAccount = acc,
                    linkedCategory = lCat,
                    reminderEnabled = reminder
                )
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Task \"$title\" added!")
                }
            }
        )
    }

    if (showAddEventFromHome) {
        AddScheduleEventDialog(
            onDismiss = { showAddEventFromHome = false },
            onSaveEvent = { title, desc, start, end, loc, cat, rem, off ->
                viewModel.addScheduleEvent(
                    title = title,
                    description = desc,
                    startTime = start,
                    endTime = end,
                    location = loc,
                    category = cat,
                    reminderEnabled = rem,
                    reminderOffsetMinutes = off
                )
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Schedule \"$title\" saved!")
                }
            }
        )
    }

    if (taskToEditFromHome != null) {
        val editingTask = taskToEditFromHome!!
        AddTaskDialog(
            onDismiss = { taskToEditFromHome = null },
            accounts = accounts,
            categories = categories,
            existingTask = editingTask,
            onSaveTask = { title, desc, prio, cat, due, repeat, subtasks, isMoney, amt, acc, lCat, reminder ->
                viewModel.updateTask(
                    editingTask.copy(
                        title = title,
                        description = desc,
                        priority = prio,
                        category = cat,
                        dueDateTime = due,
                        repeatFrequency = repeat,
                        subtasksJson = com.example.utils.TaskUtils.serializeSubtasks(subtasks),
                        isLinkedToMoney = isMoney,
                        linkedAmount = amt,
                        linkedAccount = acc,
                        linkedCategory = lCat,
                        reminderEnabled = reminder
                    )
                )
                taskToEditFromHome = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Task \"$title\" updated!")
                }
            }
        )
    }

    if (eventToEditFromHome != null) {
        val editingEvt = eventToEditFromHome!!
        AddScheduleEventDialog(
            onDismiss = { eventToEditFromHome = null },
            existingEvent = editingEvt,
            onSaveEvent = { title, desc, start, end, loc, cat, rem, off ->
                viewModel.updateScheduleEvent(
                    editingEvt.copy(
                        title = title,
                        description = desc,
                        startTime = start,
                        endTime = end,
                        location = loc,
                        category = cat,
                        reminderEnabled = rem,
                        reminderOffsetMinutes = off
                    )
                )
                eventToEditFromHome = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Schedule \"$title\" updated!")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    val periodIcon = when (greetingSnapshot.periodLabel) {
                        "Morning" -> Icons.Default.WbSunny
                        "Afternoon" -> Icons.Default.LightMode
                        "Evening" -> Icons.Default.WbTwilight
                        else -> Icons.Default.NightsStay
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 4.dp)
                            .testTag("home_top_left_greeting"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = periodIcon,
                            contentDescription = greetingSnapshot.periodLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        AutoSizeSingleLineText(
                            text = if (userName.isNotBlank()) "$greeting, $userName" else greeting,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            minFontSizeSp = 10.5f,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                },
                actions = {
                    // Quick Guide (?) shortcut
                    IconButton(
                        onClick = { showAppQuickGuideDialog = true },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_quick_guide_top_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "App Quick Start Guide",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Global Search across all modules
                    IconButton(
                        onClick = { showGlobalSearchDialog = true },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_global_search_btn")
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Global Ecosystem Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Privacy mode eye toggle
                    IconButton(
                        onClick = { viewModel.togglePrivacyMode() },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_privacy_toggle")
                    ) {
                        Icon(
                            if (privacyMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle Privacy Mode",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Avatar button (48dp accessible touch target)
                    IconButton(
                        onClick = { navController.navigate("profile") },
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("home_profile_avatar_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            val initial = if (userName.isNotBlank()) userName.first().uppercase() else "ક"
                            Text(
                                initial,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 90.dp)
        ) {
            // 0a. Quick Start Guide Banner (dismissible, or reopen anytime via '?' in top bar)
            if (showHomeGuideBanner) {
                item {
                    HomeQuickGuideBanner(
                        onOpenFullGuide = { showAppQuickGuideDialog = true },
                        onOpenBugReport = { showBugReportDialog = true },
                        onDismissBanner = {
                            showHomeGuideBanner = false
                            prefs.edit().putBoolean("dismissed_home_quick_guide_v1", true).apply()
                        }
                    )
                }
            }

            // 0b. AI Assistant Quick Data Entry & Helpers Banner (if enabled)
            if ("ai_assistant" in enabledModules) {
                item {
                    var quickAiInput by remember { mutableStateOf("") }
                    var quickAiFeedback by remember { mutableStateOf<String?>(null) }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_ai_assistant_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            "Gemini AI Fast Data Entry",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "Add Expense, Income, Udhaar, Task, Habit or Note instantly",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { navController.navigate("ai_assistant") }) {
                                        Text("AI Hub", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    IconButton(
                                        onClick = { viewModel.setModuleEnabled("ai_assistant", false) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("home_close_ai_card_btn")
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Close AI Tab",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = quickAiInput,
                                    onValueChange = {
                                        quickAiInput = it
                                        quickAiFeedback = null
                                    },
                                    placeholder = {
                                        Text(
                                            "e.g. chai 20 cash, task pay bill, habit walk",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_quick_ai_input"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Button(
                                    onClick = {
                                        if (quickAiInput.isNotBlank()) {
                                            val toParse = quickAiInput
                                            viewModel.quickSaveSmartEntryWithAi(toParse) { count, msg ->
                                                quickAiFeedback = msg
                                                if (count > 0) {
                                                    quickAiInput = ""
                                                }
                                            }
                                        }
                                    },
                                    enabled = quickAiInput.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier.testTag("home_quick_ai_add_btn")
                                ) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }

                            if (quickAiFeedback != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = quickAiFeedback ?: "",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AssistChip(
                                    onClick = { navController.navigate("ai_assistant?tab=0") },
                                    leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Smart Entry") },
                                    modifier = Modifier.testTag("home_ai_smart_entry_chip")
                                )
                                AssistChip(
                                    onClick = { navController.navigate("ai_assistant?tab=1") },
                                    leadingIcon = { Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Scan Receipt") },
                                    modifier = Modifier.testTag("home_ai_receipt_scan_chip")
                                )
                                AssistChip(
                                    onClick = { navController.navigate("ai_assistant?tab=2") },
                                    leadingIcon = { Icon(Icons.Default.QuestionAnswer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Ask My Data") },
                                    modifier = Modifier.testTag("home_ai_ask_data_chip")
                                )
                                AssistChip(
                                    onClick = { navController.navigate("ai_assistant?tab=3") },
                                    leadingIcon = { Icon(Icons.Default.Insights, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Monthly Insights") },
                                    modifier = Modifier.testTag("home_ai_insights_chip")
                                )
                            }
                        }
                    }
                }
            }

            // Overdue Udhaar Alert Banner (if any)
            if (overdueEntries.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, Color(0xFFEF9A9A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate("udhaar") }
                            .testTag("home_overdue_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${overdueEntries.size} Udhaar payment${if (overdueEntries.size > 1) "s" else ""} overdue",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB71C1C)
                                )
                                Text("Tap to view details and settle", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC62828))
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Overdue Bills Alert Banner (if any)
            if (overdueBills.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, Color(0xFFEF9A9A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate("bills") }
                            .testTag("home_overdue_bills_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${overdueBills.size} Bill${if (overdueBills.size > 1) "s" else ""} overdue!",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB71C1C)
                                )
                                Text("Total due: ${FormatUtils.formatInr(overdueBills.sumOf { it.amount })} • Tap to pay", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC62828))
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 1. Hero Net Balance Card (Signature Emerald-Teal Gradient + Direct Inline Account Breakdown + Full-Card Click)
            item {
                val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.3f
                val activePalette = com.example.ui.theme.LocalThemePalette.current
                val heroGradient = if (isDarkTheme) {
                    activePalette.heroDarkStops
                } else {
                    activePalette.heroLightStops
                }
                Surface(
                    onClick = {
                        showAllAccountsInline = !showAllAccountsInline
                        prefs.edit().putBoolean("home_balance_show_all_accounts_inline", showAllAccountsInline).apply()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_total_balance_card"),
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = if (isDarkTheme) 2.dp else 6.dp,
                    border = BorderStroke(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = if (isDarkTheme) 0.14f else 0.22f)
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(colors = heroGradient))
                            .drawBehind {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.08f),
                                    radius = size.width * 0.42f,
                                    center = Offset(size.width * 0.92f, size.height * 0.08f)
                                )
                                drawCircle(
                                    color = Color(0xFF34D399).copy(alpha = 0.10f),
                                    radius = size.width * 0.32f,
                                    center = Offset(size.width * 0.10f, size.height * 0.95f)
                                )
                            }
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = Color.White
                                        )
                                    }
                                    Text(
                                        "Total Balance",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    Icon(
                                        if (showAllAccountsInline) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Toggle Inline Accounts",
                                        tint = Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Surface(
                                    onClick = { navController.navigate("accounts") },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                                    modifier = Modifier.testTag("home_manage_accounts_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            "${accounts.size} ACCOUNTS",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Icon(
                                            Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            AutoSizeSingleLineText(
                                text = formatMoney(totalBalance),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                minFontSizeSp = 18f
                            )

                            Spacer(Modifier.height(14.dp))

                            // Glassmorphic Cash in Hand & Bank Balance Split Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Cash in Hand
                                Surface(
                                    onClick = { navController.navigate("accounts") },
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF34D399).copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Payments,
                                                contentDescription = null,
                                                tint = Color(0xFFA7F3D0),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            AutoSizeSingleLineText(
                                                text = "Cash in Hand",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.78f),
                                                minFontSizeSp = 9f
                                            )
                                            AutoSizeSingleLineText(
                                                text = formatMoney(cashBalance),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                minFontSizeSp = 10f
                                            )
                                        }
                                    }
                                }

                                // Bank Balance
                                Surface(
                                    onClick = { navController.navigate("accounts") },
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF93C5FD).copy(alpha = 0.24f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.AccountBalance,
                                                contentDescription = null,
                                                tint = Color(0xFFDBEAFE),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            AutoSizeSingleLineText(
                                                text = "Bank & UPI",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.78f),
                                                minFontSizeSp = 9f
                                            )
                                            AutoSizeSingleLineText(
                                                text = formatMoney(bankBalance),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                minFontSizeSp = 10f
                                            )
                                        }
                                    }
                                }
                            }

                            // Inline All-Accounts Live Breakdown (Visible directly on Home without clicking "3 ACCOUNTS")
                            AnimatedVisibility(
                                visible = showAllAccountsInline && accounts.isNotEmpty(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = Color.White.copy(alpha = 0.18f),
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                    accounts.forEach { acc ->
                                        val accType = AccountType.fromId(acc.type)
                                        val accBal = balanceSnapshot.getBalance(acc.name)
                                        val accIcon = AccountUtils.getIconForName(acc.iconName, accType)
                                        Surface(
                                            onClick = { navController.navigate("accounts") },
                                            shape = RoundedCornerShape(13.dp),
                                            color = Color.White.copy(alpha = 0.10f),
                                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.15f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        accIcon,
                                                        contentDescription = null,
                                                        tint = Color.White.copy(alpha = 0.9f),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    AutoSizeSingleLineText(
                                                        text = acc.name,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White,
                                                        minFontSizeSp = 10f
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = Color.White.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = accType.displayName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White.copy(alpha = 0.85f),
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                                AutoSizeSingleLineText(
                                                    text = formatMoney(accBal),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    minFontSizeSp = 10.5f
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Quick Actions Row (Expense, Income, Transfer, Focus, Fuel, Task, Note, Bills, Goals & more)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Quick Actions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "Swipe for more →",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Add Expense
                        QuickActionButton(
                            label = "Expense",
                            icon = Icons.Default.ArrowOutward,
                            accentColor = Color(0xFFDC2626),
                            testTag = "quick_action_expense",
                            onClick = { showQuickAddExpense = true }
                        )

                        // 2. Add Income
                        QuickActionButton(
                            label = "Income",
                            icon = Icons.Default.ArrowDownward,
                            accentColor = Color(0xFF0D7A67),
                            testTag = "quick_action_income",
                            onClick = { showQuickAddIncome = true }
                        )

                        // 3. Transfer
                        QuickActionButton(
                            label = "Transfer",
                            icon = Icons.Default.SwapHoriz,
                            accentColor = Color(0xFF2563EB),
                            testTag = "quick_action_transfer",
                            onClick = { showTransferDialog = true }
                        )

                        // 4. Focus Mode (Deep Focus & Meditation Timer)
                        QuickActionButton(
                            label = "Focus",
                            icon = Icons.Default.SelfImprovement,
                            accentColor = Color(0xFF7C3AED),
                            testTag = "quick_action_focus_mode",
                            onClick = { navController.navigate("daily_toolkit?tab=0") }
                        )

                        // 5. Petrol & Fuel Manager
                        QuickActionButton(
                            label = "Fuel Log",
                            icon = Icons.Default.LocalGasStation,
                            accentColor = Color(0xFFD97706),
                            testTag = "quick_action_fuel_manager",
                            onClick = { navController.navigate("daily_toolkit?tab=1") }
                        )

                        // 6. Add Task
                        if ("tasks" in enabledModules) {
                            QuickActionButton(
                                label = "Add Task",
                                icon = Icons.Default.Checklist,
                                accentColor = Color(0xFF9333EA),
                                testTag = "quick_action_task",
                                onClick = { navController.navigate("tasks") }
                            )
                        }

                        // 7. Add Note
                        if ("notes" in enabledModules) {
                            QuickActionButton(
                                label = "Add Note",
                                icon = Icons.Default.EditNote,
                                accentColor = Color(0xFFEA580C),
                                testTag = "quick_action_note",
                                onClick = { showQuickNoteDialog = true }
                            )
                        }

                        // 8. Bills
                        QuickActionButton(
                            label = "Bills",
                            icon = Icons.Default.Receipt,
                            accentColor = Color(0xFF4F46E5),
                            testTag = "quick_action_bills",
                            onClick = { navController.navigate("bills") }
                        )

                        // 9. Goals
                        QuickActionButton(
                            label = "Goals",
                            icon = Icons.Default.Savings,
                            accentColor = Color(0xFF0F766E),
                            testTag = "quick_action_goals",
                            onClick = { navController.navigate("goals") }
                        )

                        // 10. Split Bills
                        if ("split_bills" in enabledModules) {
                            QuickActionButton(
                                label = "Split Bills",
                                icon = Icons.Default.Groups,
                                accentColor = Color(0xFF0284C7),
                                testTag = "quick_action_split_bills",
                                onClick = { navController.navigate("split_bills") }
                            )
                        }

                        // 11. Habits
                        if ("habits" in enabledModules) {
                            QuickActionButton(
                                label = "Habits",
                                icon = Icons.Default.LocalFireDepartment,
                                accentColor = Color(0xFFE11D48),
                                testTag = "quick_action_habits",
                                onClick = { navController.navigate("habits") }
                            )
                        }

                        // 12. Investments & Net Worth
                        if ("investments" in enabledModules) {
                            QuickActionButton(
                                label = "Invest",
                                icon = Icons.Default.TrendingUp,
                                accentColor = Color(0xFF16A34A),
                                testTag = "quick_action_investments",
                                onClick = { navController.navigate("investments") }
                            )
                        }

                        // 13. Document Vault
                        if ("document_vault" in enabledModules) {
                            QuickActionButton(
                                label = "Doc Vault",
                                icon = Icons.Default.FolderSpecial,
                                accentColor = Color(0xFF6D28D9),
                                testTag = "quick_action_document_vault",
                                onClick = { navController.navigate("document_vault") }
                            )
                        }

                        // 14. All Notes
                        if ("notes" in enabledModules) {
                            QuickActionButton(
                                label = "Notes Hub",
                                icon = Icons.Default.Notes,
                                accentColor = Color(0xFFCA8A04),
                                testTag = "quick_action_notes_hub",
                                onClick = { navController.navigate("notes") }
                            )
                        }
                    }
                }
            }

            // 3. Today's Spend, This Month's Income vs Expense, Savings %
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Monthly & Daily Snapshot",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    "Savings: $savingsPercent%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Today's Spend Mini Tile
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    AutoSizeSingleLineText(
                                        "Today's Spend",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        minFontSizeSp = 8.5f
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    AutoSizeSingleLineText(
                                        formatMoney(todaySpend),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        minFontSizeSp = 10.5f
                                    )
                                }
                            }

                            // This Month Income Mini Tile
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    AutoSizeSingleLineText(
                                        "Month Income",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        minFontSizeSp = 8.5f
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    AutoSizeSingleLineText(
                                        formatMoney(monthIncome),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        minFontSizeSp = 10.5f
                                    )
                                }
                            }

                            // This Month Expense Mini Tile
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.40f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    AutoSizeSingleLineText(
                                        "Month Expense",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        minFontSizeSp = 8.5f
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    AutoSizeSingleLineText(
                                        formatMoney(monthExpense),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        minFontSizeSp = 10.5f
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Savings Progress Bar
                        LinearProgressIndicator(
                            progress = { (savingsPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = Color(0xFF2E7D32),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            // 4. Mini Chart: Last 7 Days Spending
            item {
                SpendingMiniChart(transactions = transactions, privacyMode = privacyMode)
            }

            // 5. Today's Tasks and Upcoming Schedule (Gated by Tasks module toggle)
            if ("tasks" in enabledModules) {
                item {
                    DailyTasksScheduleCard(
                        onAddTaskClick = { showQuickTaskDialog = true },
                        onViewAllClick = { navController.navigate("tasks") },
                        onAddEventClick = { showAddEventFromHome = true },
                        liveTasks = allTasks,
                        liveEvents = allScheduleEvents,
                        currentStreak = taskStats.currentStreak,
                        onToggleLiveTask = { task ->
                            val nextStatus = if (task.status == "DONE") "TODO" else "DONE"
                            viewModel.toggleTaskStatus(task, nextStatus)
                        },
                        onEditLiveTask = { task -> taskToEditFromHome = task },
                        onEditLiveEvent = { evt -> eventToEditFromHome = evt },
                        onQuickAddStarterTask = { title, repeatFreq ->
                            viewModel.addTask(
                                title = title,
                                description = "",
                                priority = "MEDIUM",
                                category = "Finance",
                                dueDateTime = System.currentTimeMillis(),
                                repeatFrequency = repeatFreq
                            )
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Added \"$title\" ($repeatFreq) — tap its circle to complete & build your streak!")
                            }
                        }
                    )
                }
            }

            // 5b. Today's Habits & Consistency Card (Gated by Habits module toggle)
            if ("habits" in enabledModules) {
                item {
                    com.example.ui.components.DailyHabitsDashboardCard(
                        habits = activeHabits,
                        habitLogs = habitLogs,
                        transactions = transactions,
                        goalContributions = allGoalContributions,
                        onToggleHabitToday = { habit ->
                            viewModel.toggleHabitForDate(habit, com.example.utils.HabitUtils.getTodayIso())
                        },
                        onAdjustHabitCountToday = { habit, delta ->
                            viewModel.adjustHabitCountForDate(habit, com.example.utils.HabitUtils.getTodayIso(), delta)
                        },
                        onOpenHabitsScreen = { navController.navigate("habits") }
                    )
                }
            }

            // 6. Pending Udhaar (To Receive / To Pay) (Gated by Udhaar module toggle)
            if ("udhaar" in enabledModules) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate("udhaar") }
                            .testTag("home_udhaar_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Text("Pending Udhaar (Khata)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // To Receive
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("To Receive", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(4.dp))
                                        AutoSizeSingleLineText(
                                            text = formatMoney(totalOwedToMe),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            minFontSizeSp = 12f
                                        )
                                        Text("They owe you", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                // To Pay
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.22f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("To Pay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(4.dp))
                                        AutoSizeSingleLineText(
                                            text = formatMoney(totalOwedByMe),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            minFontSizeSp = 12f
                                        )
                                        Text("You owe them", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Latest 5 Transactions
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Latest Transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = { navController.navigate("history") },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text("View All", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }

            if (latestTransactions.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No transactions logged yet", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Use Quick Actions above to log your first spend.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(latestTransactions, key = { it.id }) { transaction ->
                    val isTransfer = transaction.category == "Transfer"
                    val isUdhaar = transaction.category == "Udhaar"
                    val sign = if (isTransfer) "" else if (transaction.isIncome) "+" else "-"
                    val amountColor = when {
                        isTransfer -> MaterialTheme.colorScheme.tertiary
                        isUdhaar -> if (transaction.isIncome) Color(0xFF2E7D32) else Color(0xFFC62828)
                        transaction.isIncome -> Color(0xFF2E7D32)
                        else -> MaterialTheme.colorScheme.error
                    }

                    val categoryObj = categories.firstOrNull { it.name.equals(transaction.category, ignoreCase = true) }
                    val categoryColor = when {
                        isTransfer -> MaterialTheme.colorScheme.tertiary
                        isUdhaar -> Color(0xFF1565C0)
                        categoryObj != null -> CategoryUtils.parseColor(categoryObj.colorHex)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val categoryIcon = when {
                        isTransfer -> Icons.Default.SwapHoriz
                        isUdhaar -> Icons.Default.People
                        categoryObj != null -> CategoryUtils.getIcon(categoryObj.iconName)
                        else -> Icons.Default.Category
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate("add?id=${transaction.id}") }
                            .testTag("latest_transaction_item_${transaction.id}"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.75.dp),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        categoryIcon,
                                        contentDescription = null,
                                        tint = categoryColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isTransfer || isUdhaar) transaction.note.ifBlank { transaction.category } else transaction.category,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${transaction.account} • ${FormatUtils.formatDate(transaction.timestamp)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    AutoSizeSingleLineText(
                                        text = "$sign${formatMoney(transaction.amount)}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = amountColor,
                                        minFontSizeSp = 11f
                                    )
                                    if (transaction.paymentMethod.isNotBlank() && transaction.paymentMethod != "Transfer") {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                transaction.paymentMethod,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { navController.navigate("add?id=${transaction.id}") },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("home_edit_tx_${transaction.id}")
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit Transaction",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.3f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = if (isDarkSurface) 0.dp else 1.5.dp,
        border = BorderStroke(
            width = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
        ),
        modifier = Modifier
            .width(72.dp)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (isDarkSurface) 0.22f else 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = if (isDarkSurface) accentColor.copy(alpha = 0.95f) else accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(7.dp))
            AutoSizeSingleLineText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                minFontSizeSp = 9.5f
            )
        }
    }
}
