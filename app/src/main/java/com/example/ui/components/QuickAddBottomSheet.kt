package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.utils.CategoryUtils
import com.example.utils.FormatUtils
import com.example.viewmodel.FinanceViewModel

import android.app.DatePickerDialog
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddBottomSheet(
    viewModel: FinanceViewModel,
    initialIsIncome: Boolean = false,
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val people by viewModel.people.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var amount by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(if (initialIsIncome) "Salary" else "Chai/Snacks") }
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()?.name ?: "Cash in Hand") }
    var isByFriendMode by remember { mutableStateOf(false) }
    var selectedFriendName by remember { mutableStateOf(people.firstOrNull()?.name ?: "") }
    var isIncome by remember { mutableStateOf(initialIsIncome) }
    var note by remember { mutableStateOf("") }
    var selectedTimestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    var keepCurrentWalletBalanceUnchanged by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val todayStartMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val isPastDate = selectedTimestamp < todayStartMillis

    fun pickQuickDate() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                selectedTimestamp = newCal.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    LaunchedEffect(accounts) {
        if (accounts.isNotEmpty() && accounts.none { it.name == selectedAccount }) {
            selectedAccount = accounts.first().name
        }
    }

    LaunchedEffect(people) {
        if (selectedFriendName.isBlank() && people.isNotEmpty()) {
            selectedFriendName = people.first().name
        }
    }

    val performQuickSave = {
        val parsed = amount.toDoubleOrNull()
        val cleanFriend = selectedFriendName.trim()
        if (parsed == null || parsed <= 0) {
            errorMessage = "Please enter a valid amount greater than 0"
        } else if (isByFriendMode && cleanFriend.isEmpty()) {
            errorMessage = "Please select or enter a Friend / Person name"
        } else {
            if (isByFriendMode && people.none { it.name.equals(cleanFriend, ignoreCase = true) }) {
                viewModel.addPerson(cleanFriend, "", "Added from By Friend record")
            }
            val finalAccount = if (isByFriendMode) {
                com.example.utils.AccountUtils.formatFriendAccountName(cleanFriend)
            } else {
                selectedAccount
            }
            val paymentMethod = when {
                isByFriendMode -> com.example.utils.AccountUtils.BY_FRIEND_PAYMENT_METHOD
                selectedAccount.contains("Cash", ignoreCase = true) -> "Cash"
                else -> "UPI"
            }
            viewModel.addTransaction(
                amount = parsed,
                isIncome = isIncome,
                category = selectedCategory,
                account = finalAccount,
                note = note,
                timestamp = selectedTimestamp,
                paymentMethod = paymentMethod,
                tags = if (keepCurrentWalletBalanceUnchanged && !isByFriendMode) "past-history-only" else "",
                keepCurrentWalletBalanceUnchanged = keepCurrentWalletBalanceUnchanged && !isByFriendMode
            )
            val suffix = when {
                isByFriendMode -> " • By Friend ($cleanFriend, No Wallet Debit)"
                keepCurrentWalletBalanceUnchanged -> " • Past History Only (Wallet Unchanged)"
                else -> ""
            }
            onSuccess("Added ${if (isIncome) "+" else "-"}${FormatUtils.formatInr(parsed)} ($selectedCategory)$suffix")
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("quick_add_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    AutoSizeSingleLineText(
                        text = if (isIncome) "Add Income" else "Add Expense",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Top-Right Checkmark ("Right Sign") Save Button
                Button(
                    onClick = performQuickSave,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("quick_add_top_check_btn")
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Save", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !isIncome,
                    onClick = {
                        isIncome = false
                        selectedCategory = "Chai/Snacks"
                    },
                    label = { Text("Expense", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (!isIncome) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("quick_expense_chip")
                )
                FilterChip(
                    selected = isIncome,
                    onClick = {
                        isIncome = true
                        selectedCategory = "Salary"
                    },
                    label = { Text("Income", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (isIncome) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("quick_income_chip")
                )
            }

            // Amount Field
            OutlinedTextField(
                value = amount,
                onValueChange = {
                    amount = it
                    errorMessage = null
                },
                label = { Text("Amount (₹)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = errorMessage != null,
                supportingText = { if (errorMessage != null) Text(errorMessage!!, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_add_amount_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                )
            )

            // Fast Amount Presets
            val presets = if (!isIncome) listOf(20, 50, 100, 200, 500) else listOf(500, 1000, 2000, 5000, 10000)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    SuggestionChip(
                        onClick = {
                            amount = preset.toString()
                            errorMessage = null
                        },
                        label = { Text("+₹$preset", fontWeight = FontWeight.Medium) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Categories
            Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            val availableCategories = categories.filter { it.isIncome == isIncome }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableCategories.take(10).forEach { cat ->
                    val isSelected = selectedCategory == cat.name
                    val catColor = CategoryUtils.parseColor(cat.colorHex)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat.name },
                        leadingIcon = {
                            Icon(
                                CategoryUtils.getIcon(cat.iconName),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else catColor,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text(cat.name) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("quick_cat_${cat.name}")
                    )
                }
            }

            // Payment Source: My Wallet vs By Friend / Person (No Wallet Debit)
            Text(
                "Payment Source",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    FilterChip(
                        selected = !isByFriendMode && selectedAccount == acc.name,
                        onClick = {
                            isByFriendMode = false
                            selectedAccount = acc.name
                            errorMessage = null
                        },
                        label = { Text(acc.name) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                FilterChip(
                    selected = isByFriendMode,
                    onClick = {
                        isByFriendMode = true
                        errorMessage = null
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("By Friend (No Wallet Debit)", fontWeight = FontWeight.Bold) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("quick_by_friend_chip")
                )
            }

            if (isByFriendMode) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Records ${if (isIncome) "income" else "expense"} separately under Friend's calculation — ₹0 deducted from your Cash/Bank wallet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (people.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                people.forEach { p ->
                                    FilterChip(
                                        selected = selectedFriendName.equals(p.name, ignoreCase = true),
                                        onClick = {
                                            selectedFriendName = p.name
                                            errorMessage = null
                                        },
                                        label = { Text(p.name) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = selectedFriendName,
                            onValueChange = {
                                selectedFriendName = it
                                errorMessage = null
                            },
                            label = { Text("Friend / Person Name (e.g. Rahul)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_friend_name_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Date & Past-Date Balance Mode
            val dateText = remember(selectedTimestamp) {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(selectedTimestamp)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !isPastDate,
                    onClick = {
                        selectedTimestamp = System.currentTimeMillis()
                        keepCurrentWalletBalanceUnchanged = false
                    },
                    label = { Text("Today") },
                    shape = RoundedCornerShape(12.dp)
                )
                FilterChip(
                    selected = isPastDate,
                    onClick = {
                        val yCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                        selectedTimestamp = yCal.timeInMillis
                    },
                    label = { Text(if (isPastDate) "Past ($dateText)" else "Yesterday") },
                    shape = RoundedCornerShape(12.dp)
                )
                AssistChip(
                    onClick = { pickQuickDate() },
                    leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Pick Date") },
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (isPastDate && !isByFriendMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !keepCurrentWalletBalanceUnchanged,
                        onClick = { keepCurrentWalletBalanceUnchanged = false },
                        label = {
                            Text(
                                if (isIncome) "Add to Current Balance" else "Deduct Current Balance",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = keepCurrentWalletBalanceUnchanged,
                        onClick = { keepCurrentWalletBalanceUnchanged = true },
                        label = {
                            Text(
                                "History Only (Keep Balance)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick Note (Optional)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Bottom Back + Save Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(0.38f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Back", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Button(
                    onClick = performQuickSave,
                    modifier = Modifier
                        .weight(0.62f)
                        .height(50.dp)
                        .testTag("quick_add_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isIncome) "Save Income" else "Save Expense",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
