package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BangladeshGeography
import com.example.data.CargoTransaction
import com.example.data.LocationNode
import com.example.data.PaymentMethod
import com.example.data.PaymentStage
import com.example.data.TransactionStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.BangladeshLocationCascade
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.InlineBanglaError
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.MetricTile
import com.example.ui.components.SelectedLocation
import com.example.ui.components.StatusPill
import com.example.ui.components.TransactionStatusPill
import com.example.ui.components.formatBdt

@Composable
fun LedgerScreen(
    language: AppLanguage,
    currentUserId: String,
    profile: UserProfile?,
    authDisplayName: String,
    authEmail: String,
    dynamicLocations: List<LocationNode>,
    customerTransactionsState: UiState<List<CargoTransaction>>,
    driverTransactionsState: UiState<List<CargoTransaction>>,
    isBusy: Boolean,
    onSaveProfile: (String, String, UserRole, String, String, String, UserProfile?, (Boolean) -> Unit) -> Unit,
    onSettleTransaction: (String, PaymentMethod, PaymentStage, String, Boolean, String, (Boolean) -> Unit) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = language == AppLanguage.BN
    var activeTx by remember { mutableStateOf<CargoTransaction?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val customerTxs = (customerTransactionsState as? UiState.Success)?.data.orEmpty()
    val driverTxs = (driverTransactionsState as? UiState.Success)?.data.orEmpty()
    val mergedTxs = remember(customerTxs, driverTxs) {
        (customerTxs + driverTxs).distinctBy { it.id }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    val paidTotal = mergedTxs.filter { it.statusEnum == TransactionStatus.PAID }.sumOf { it.amountBdt }
    val pendingTotal = mergedTxs.filter { it.statusEnum == TransactionStatus.PENDING }.sumOf { it.amountBdt }
    val verifiedCount = mergedTxs.count { it.verified }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = if (isBn) "লেনদেন ও অ্যাকাউন্ট" else "Ledger & Account",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = if (isBn) "অগ্রিম, বাকি, চালকের পেমেন্ট ও যাচাইকৃত রেকর্ড" else "Advance, balance, driver payout & verified records",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Account Profile Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.ifBlank { authDisplayName } ?: authDisplayName.ifBlank { "Bahon User" },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = authEmail.ifBlank { "Verified Google Account" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val roleLabel = (profile?.roleEnum ?: UserRole.CUSTOMER).let { if (isBn) it.labelBn else it.labelEn }
                            val homeDist = profile?.homeDistrict?.ifBlank { profile.defaultArea }.orEmpty().ifBlank { "Dhaka" }
                            val homeDiv = profile?.homeDivision?.ifBlank { "Dhaka" }.orEmpty()
                            Text(
                                text = "$roleLabel · $homeDist, $homeDiv",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showProfileSheet = true },
                            modifier = Modifier.weight(1f).testTag("edit_profile_button"),
                        ) {
                            Text(if (isBn) "প্রোফাইল সম্পাদনা" else "Edit Profile")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.sign_out))
                        }
                    }
                }
            }
        }

        // Totals Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = if (isBn) "পরিশোধিত" else "Paid",
                    value = formatBdt(paidTotal),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = if (isBn) "বকেয়া" else "Pending",
                    value = formatBdt(pendingTotal),
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = if (isBn) "যাচাইকৃত" else "Verified",
                    value = "$verifiedCount",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Text(
                text = if (isBn) "লেনদেনের ইতিহাস (${mergedTxs.size})" else "Transaction History (${mergedTxs.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        val combinedError = (customerTransactionsState as? UiState.Error)?.messageBn
            ?: (driverTransactionsState as? UiState.Error)?.messageBn
        val isLoading = customerTransactionsState is UiState.Loading || driverTransactionsState is UiState.Loading

        when {
            isLoading && mergedTxs.isEmpty() -> item { LoadingStateCard(if (isBn) "লেনদেনের তথ্য লোড হচ্ছে…" else "Loading transactions…") }
            combinedError != null && mergedTxs.isEmpty() -> item { ErrorStateCard(combinedError) }
            mergedTxs.isEmpty() -> item {
                EmptyStateCard(
                    titleEn = if (isBn) "এখনো কোনো লেনদেন নেই" else "No transactions yet",
                    descriptionBn = if (isBn) "বুকিংয়ে অফার গ্রহণ করলে বা পেমেন্ট রেকর্ড করলে এখানে দেখাবে।" else "Transactions appear automatically when offers are accepted or payments are recorded.",
                    icon = Icons.Outlined.Payments,
                )
            }
            else -> items(mergedTxs, key = { it.id }) { tx ->
                val isPayer = tx.customerId == currentUserId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable {
                            if (tx.statusEnum == TransactionStatus.PENDING) activeTx = tx
                        },
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(tx.routeSummary, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(
                                text = formatBdt(tx.amountBdt),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${if (isPayer) (if (isBn) "প্রদেয়" else "Payable") else (if (isBn) "প্রাপ্য" else "Receivable")} · ${tx.paymentStageEnum.let { if (isBn) it.labelBn else it.labelEn }} · ${tx.paymentMethodEnum.let { if (isBn) it.labelBn else it.labelEn }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TransactionStatusPill(tx.statusEnum)
                            if (tx.verified) {
                                StatusPill(
                                    text = if (isBn) "যাচাইকৃত · Verified" else "Verified",
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = "Verified payment",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        if (tx.referenceCode.isNotBlank()) {
                            Text(
                                text = "Ref / TrxID: ${tx.referenceCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                        if (tx.notes.isNotBlank()) {
                            Text(
                                text = tx.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    activeTx?.let { tx ->
        SettleTransactionSheet(
            tx = tx,
            isBn = isBn,
            isBusy = isBusy,
            onDismiss = { activeTx = null },
            onConfirm = { method, stage, ref, paid, notes ->
                onSettleTransaction(tx.id, method, stage, ref, paid, notes) { ok ->
                    if (ok) activeTx = null
                }
            },
        )
    }

    if (showProfileSheet) {
        EditProfileSheet(
            language = language,
            existing = profile,
            defaultName = authDisplayName,
            dynamicLocations = dynamicLocations,
            isBusy = isBusy,
            onDismiss = { showProfileSheet = false },
            onSave = { name, phone, role, area, homeDiv, homeDist ->
                onSaveProfile(name, phone, role, area, homeDiv, homeDist, profile) { ok ->
                    if (ok) showProfileSheet = false
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettleTransactionSheet(
    tx: CargoTransaction,
    isBn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (PaymentMethod, PaymentStage, String, Boolean, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var method by remember { mutableStateOf(tx.paymentMethodEnum) }
    var stage by remember { mutableStateOf(tx.paymentStageEnum) }
    var refCode by remember { mutableStateOf(tx.referenceCode) }
    var notes by remember { mutableStateOf(tx.notes) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (isBn) "পেমেন্ট নিষ্পত্তি" else "Settle Payment", style = MaterialTheme.typography.titleLarge)
            Text("${tx.routeSummary} · ${formatBdt(tx.amountBdt)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Text(if (isBn) "পেমেন্টের ধাপ" else "Payment Stage", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentStage.entries.forEach { option ->
                    FilterChip(
                        selected = stage == option,
                        onClick = { stage = option },
                        label = { Text(if (isBn) option.labelBn else option.labelEn) },
                    )
                }
            }

            Text(if (isBn) "পেমেন্ট মাধ্যম" else "Payment Method", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { option ->
                    FilterChip(
                        selected = method == option,
                        onClick = { method = option },
                        label = { Text(if (isBn) option.labelBn else option.labelEn) },
                    )
                }
            }
            OutlinedTextField(
                value = refCode,
                onValueChange = { refCode = it.take(64) },
                label = { Text(if (isBn) "TrxID / রেফারেন্স নম্বর (ঐচ্ছিক)" else "TrxID / Reference (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(120) },
                label = { Text(if (isBn) "মন্তব্য (ঐচ্ছিক)" else "Notes (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onConfirm(method, stage, refCode, true, notes) },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("mark_tx_paid_button"),
            ) {
                Text(if (isBusy) (if (isBn) "সংরক্ষণ হচ্ছে…" else "Saving…") else (if (isBn) "পরিশোধিত নিশ্চিত করুন" else "Mark Paid"))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    language: AppLanguage,
    existing: UserProfile?,
    defaultName: String,
    dynamicLocations: List<LocationNode>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, UserRole, String, String, String) -> Unit,
) {
    val isBn = language == AppLanguage.BN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.displayName ?: defaultName) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var role by remember { mutableStateOf(existing?.roleEnum ?: UserRole.CUSTOMER) }
    var homeLoc by remember {
        val dist = existing?.homeDistrict?.ifBlank { existing.defaultArea } ?: "Dhaka"
        val div = existing?.homeDivision?.ifBlank { BangladeshGeography.divisionForDistrict(dist).nameEn } ?: "Dhaka"
        mutableStateOf(
            SelectedLocation(
                division = div,
                district = dist,
                upazila = "",
                union = "",
                area = existing?.defaultArea ?: dist,
            )
        )
    }
    var errorBn by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isBn) "প্রোফাইল সম্পাদনা" else "Edit Profile", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text(if (isBn) "পূর্ণ নাম *" else "Full Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(24) },
                label = { Text(if (isBn) "মোবাইল নম্বর (ঐচ্ছিক)" else "Phone (optional)") },
                placeholder = { Text("017XXXXXXXX") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(if (isBn) "আপনার ভূমিকা" else "Your Role", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                UserRole.entries.forEach { option ->
                    FilterChip(
                        selected = role == option,
                        onClick = { role = option },
                        label = { Text(if (isBn) option.labelBn else option.labelEn) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            BangladeshLocationCascade(
                labelPrefix = if (isBn) "আপনার নিজ বিভাগ ও জেলা" else "Home Division & District",
                language = language,
                dynamicLocations = dynamicLocations,
                value = homeLoc,
                onChange = { homeLoc = it },
            )

            errorBn?.let { InlineBanglaError(it) }

            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorBn = if (isBn) "অনুগ্রহ করে আপনার নাম লিখুন।" else "Please enter your name."
                    } else {
                        errorBn = null
                        onSave(
                            name,
                            phone,
                            role,
                            homeLoc.area.ifBlank { homeLoc.district },
                            homeLoc.division,
                            homeLoc.district,
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_profile_button"),
            ) {
                Text(if (isBusy) (if (isBn) "সংরক্ষণ হচ্ছে…" else "Saving…") else (if (isBn) "সংরক্ষণ করুন" else "Save Profile"))
            }
        }
    }
}
