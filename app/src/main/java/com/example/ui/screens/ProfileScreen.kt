package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.NotificationHelper
import com.example.utils.FormatUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: com.example.viewmodel.FinanceViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val savedName by viewModel.userName.collectAsState()
    val savedEmail by viewModel.userEmail.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val themeColorPalette by viewModel.themeColorPalette.collectAsState()

    var isEditing by remember { mutableStateOf(false) }
    var editName by remember(savedName) { mutableStateOf(savedName) }
    var editEmail by remember(savedEmail) { mutableStateOf(savedEmail) }

    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        coroutineScope.launch {
            if (granted) {
                NotificationHelper.scheduleDailyReminder(context)
                snackbarHostState.showSnackbar("Notifications enabled!")
            } else {
                snackbarHostState.showSnackbar("Notifications turned off.")
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("My Profile & Appearance", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isEditing) {
                        Button(
                            onClick = {
                                viewModel.updateUserProfile(editName, editEmail)
                                isEditing = false
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Profile name updated to \"${editName.trim().ifEmpty { FormatUtils.DEFAULT_USER_NAME_GUJARATI }}\"!")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("profile_top_save_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Save Profile", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. User Profile Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_user_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val activeDisplayName = if (isEditing) editName.ifBlank { savedName } else savedName
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = if (activeDisplayName.isNotBlank()) activeDisplayName.trim().first().uppercase() else "ક"
                        Text(
                            initial,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isEditing) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Your Name") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = { editName = "કુતુબ" },
                                label = { Text("કુતુબ") }
                            )
                            AssistChip(
                                onClick = { editName = "Kutub" },
                                label = { Text("Kutub") }
                            )
                            AssistChip(
                                onClick = { editName = "Maulik" },
                                label = { Text("Maulik") }
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = editEmail,
                            onValueChange = { editEmail = it },
                            label = { Text("Email or Note (Optional)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_email_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    editName = savedName
                                    editEmail = savedEmail
                                    isEditing = false
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    viewModel.updateUserProfile(editName, editEmail)
                                    isEditing = false
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Profile saved! Updated everywhere.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_save_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save")
                            }
                        }
                    } else {
                        Text(
                            savedName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (savedEmail.isNotBlank()) {
                            Text(
                                savedEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                editName = savedName
                                editEmail = savedEmail
                                isEditing = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_edit_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Profile Name")
                        }
                    }
                }
            }

            // 1b. Day / Night Theme & Custom UI Color Palette Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_theme_palette_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Theme & UI Color Customization",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Switch Day / Night mode and pick your favorite UI accent color",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    com.example.ui.components.QuickThemeSwitcherBar(
                        currentThemeMode = themeMode,
                        onSelectThemeMode = { mode -> viewModel.setThemeMode(mode) }
                    )

                    com.example.ui.components.ThemeColorPaletteSelector(
                        currentPaletteId = themeColorPalette,
                        onSelectPalette = { paletteId -> viewModel.setThemeColorPalette(paletteId) }
                    )
                }
            }

            // 2. Reminders & Alerts Card (Simple, user-friendly)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_permissions_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Reminders & Alerts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (hasNotifPerm) "Notifications are turned on for your tasks, bills, and daily reminders."
                                else "Turn on notifications to receive bill, task, and habit reminders on time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("request_notif_permission_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Turn On Alerts")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                if (!NotificationHelper.hasNotificationPermission(context) &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    NotificationHelper.sendTaskNotification(
                                        context = context,
                                        title = "Kutub (કુતુબ)",
                                        message = "Your reminders and notifications are working properly."
                                    )
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Test notification sent!")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("send_test_notification_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Test Alert")
                        }
                    }
                }
            }

            // 3. Legal, 18+ Age & Cyber Law Protection Card (Compact with Expandable Arrow)
            var showProfileLegalDialog by remember { mutableStateOf(false) }
            var expandProfileLegalDetails by remember { mutableStateOf(false) }
            if (showProfileLegalDialog) {
                com.example.ui.components.LegalAndPrivacyCenterDialog(
                    initialTabIndex = 0,
                    onDismiss = { showProfileLegalDialog = false },
                    onShowMessage = { msg ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_device_requirements_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Privacy, Terms & 2026+ Law Shield",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                com.example.utils.AppUpdateAndLegalUtils.getConsentAuditSummary(context),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { expandProfileLegalDetails = !expandProfileLegalDetails },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (expandProfileLegalDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Show or hide legal details"
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(visible = expandProfileLegalDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider()
                            Text(
                                "• DPDP Act 2023 & Notified DPDP Rules (2025–2026) Compliant\n" +
                                "• Bharatiya Nyaya Sanhita (BNS) 2024, BSA 2024 & IT Act 2000\n" +
                                "• 18+ Competency to Contract (Indian Contract Act, 1872 Sec. 11)\n" +
                                "• Non-Custodial Utility (RBI / SEBI 2024–2026 Safe Harbor & Future Digital India Act)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showProfileLegalDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_open_legal_dialog_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Read Privacy Policy, Terms & Cyber Law")
                            }
                        }
                    }
                }
            }
        }
    }
}
