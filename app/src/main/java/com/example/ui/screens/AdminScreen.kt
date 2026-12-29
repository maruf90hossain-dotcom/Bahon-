package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BangladeshGeography
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.CargoTransaction
import com.example.data.CreateLocationInput
import com.example.data.DriverListing
import com.example.data.LocationLevel
import com.example.data.LocationNode
import com.example.data.UiState
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineBanglaError
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.TransactionStatusPill
import com.example.ui.components.formatBdt

private enum class AdminSection(val labelEn: String, val labelBn: String) {
    OVERVIEW("Overview", "সারসংক্ষেপ"),
    PAYMENTS("Verify Payments", "পেমেন্ট যাচাই"),
    LOCATIONS("Locations", "এলাকা ডাটাবেস"),
}

@Composable
fun AdminScreen(
    language: AppLanguage,
    bookingsState: UiState<List<Booking>>,
    driversState: UiState<List<DriverListing>>,
    transactionsState: UiState<List<CargoTransaction>>,
    locationsState: UiState<List<LocationNode>>,
    isBusy: Boolean,
    onVerifyTransaction: (String, Boolean, String) -> Unit,
    onAddLocation: (CreateLocationInput, (Boolean) -> Unit) -> Unit,
    onDeleteLocation: (String) -> Unit,
    onSeedGeography: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = language == AppLanguage.BN
    var section by remember { mutableStateOf(AdminSection.OVERVIEW) }

    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val drivers = (driversState as? UiState.Success)?.data.orEmpty()
    val txs = (transactionsState as? UiState.Success)?.data.orEmpty()
    val locations = (locationsState as? UiState.Success)?.data.orEmpty()

    val openBookingsCount = bookings.count { it.statusEnum == BookingStatus.OPEN }
    val unverifiedCount = txs.count { !it.verified }
    val totalVolume = txs.sumOf { it.amountBdt }

    // Add Location Form State
    var newLevel by remember { mutableStateOf(LocationLevel.UPAZILA) }
    var newDivName by remember { mutableStateOf("Dhaka") }
    var newDistName by remember { mutableStateOf("Narayanganj") }
    var newNameEn by remember { mutableStateOf("") }
    var newNameBn by remember { mutableStateOf("") }
    var locError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Column {
                    Text(
                        text = if (isBn) "অ্যাডমিন ড্যাশবোর্ড" else "Admin Dashboard",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = if (isBn) "সারা বাংলাদেশ নিয়ন্ত্রণ, পেমেন্ট যাচাই ও ডায়নামিক এলাকা" else "Nationwide control, payment verification & dynamic locations",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminSection.entries.forEach { tab ->
                    FilterChip(
                        selected = section == tab,
                        onClick = { section = tab },
                        label = { Text(if (isBn) tab.labelBn else tab.labelEn) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        when (section) {
            AdminSection.OVERVIEW -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = if (isBn) "মোট বুকিং" else "Total Bookings",
                            value = "${bookings.size}",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = if (isBn) "ওপেন লোড" else "Open Loads",
                            value = "$openBookingsCount",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = if (isBn) "চালক / হোস্ট" else "Providers",
                            value = "${drivers.size}",
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = if (isBn) "অযাচাইকৃত পেমেন্ট" else "Unverified",
                            value = "$unverifiedCount",
                            accentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    MetricTile(
                        label = if (isBn) "মোট লেনদেন ভলিউম" else "Total Transaction Volume",
                        value = formatBdt(totalVolume),
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Text(
                        text = if (isBn) "সর্বশেষ বুকিংসমূহ (${bookings.size})" else "Recent Nationwide Bookings (${bookings.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(bookings.take(20), key = { it.id }) { booking ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${booking.pickupDistrict.ifBlank { booking.pickupArea }} → ${booking.dropDistrict.ifBlank { booking.dropArea }}",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                BookingStatusPill(booking.statusEnum)
                            }
                            Text(
                                "${booking.serviceCategoryEnum.labelEn} · ${booking.customerName} · ${formatBdt(booking.effectiveFareBdt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            AdminSection.PAYMENTS -> {
                if (txs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            titleEn = if (isBn) "কোনো লেনদেন নেই" else "No transactions yet",
                            descriptionBn = if (isBn) "বুকিংয়ে পেমেন্ট তৈরি হলে এখানে যাচাই করা যাবে।" else "Transactions created by bookings will appear here for verification.",
                        )
                    }
                } else {
                    items(txs, key = { it.id }) { tx ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.routeSummary, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${tx.paymentStageEnum.let { if (isBn) it.labelBn else it.labelEn }} · ${tx.paymentMethodEnum.let { if (isBn) it.labelBn else it.labelEn }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        formatBdt(tx.amountBdt),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (tx.referenceCode.isNotBlank()) {
                                    Text("TrxID / Ref: ${tx.referenceCode}", style = MaterialTheme.typography.labelSmall)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TransactionStatusPill(tx.statusEnum)
                                        if (tx.verified) {
                                            StatusPill(
                                                text = if (isBn) "যাচাইকৃত" else "Verified",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        }
                                    }
                                    if (!tx.verified) {
                                        Button(
                                            onClick = { onVerifyTransaction(tx.id, true, "Verified by Admin") },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("admin_verify_tx_${tx.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isBn) "যাচাই" else "Verify")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onVerifyTransaction(tx.id, false, "Revoked by Admin") },
                                            enabled = !isBusy,
                                        ) {
                                            Text(if (isBn) "বাতিল" else "Revoke")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminSection.LOCATIONS -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = if (isBn) "ডায়নামিক লোকেশন ডাটাবেস (${locations.size})" else "Dynamic Location Database (${locations.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = if (isBn) "কোড পরিবর্তন ছাড়াই নতুন বিভাগ, জেলা, উপজেলা, ইউনিয়ন ও এলাকা যোগ করুন।" else "Add new divisions, districts, upazilas, unions, and areas live without app code changes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = onSeedGeography,
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("seed_bd_locations_button"),
                            ) {
                                Icon(Icons.Outlined.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "৮ বিভাগ ও ৬৪ জেলা সিড করুন" else "Seed 8 Divisions & 64 Districts")
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (isBn) "নতুন এলাকা যোগ করুন" else "Add New Location", style = MaterialTheme.typography.titleSmall)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LocationLevel.entries.forEach { lvl ->
                                    FilterChip(
                                        selected = newLevel == lvl,
                                        onClick = { newLevel = lvl },
                                        label = { Text(if (isBn) lvl.labelBn else lvl.labelEn) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = newDivName,
                                onValueChange = { newDivName = it.take(80) },
                                label = { Text(if (isBn) "বিভাগের নাম (English)" else "Division Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = newDistName,
                                onValueChange = { newDistName = it.take(80) },
                                label = { Text(if (isBn) "জেলার নাম (English)" else "District Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = newNameEn,
                                    onValueChange = { newNameEn = it.take(80) },
                                    label = { Text("Name (EN) *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = newNameBn,
                                    onValueChange = { newNameBn = it.take(80) },
                                    label = { Text("নাম (বাংলা) *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            locError?.let { InlineBanglaError(it) }
                            Button(
                                onClick = {
                                    if (newNameEn.isBlank() || newNameBn.isBlank() || newDivName.isBlank()) {
                                        locError = "বিভাগ, ইংরেজি ও বাংলা নাম আবশ্যক।"
                                    } else {
                                        locError = null
                                        val parentId = BangladeshGeography.findDistrict(newDistName)?.id.orEmpty()
                                        onAddLocation(
                                            CreateLocationInput(
                                                level = newLevel,
                                                nameEn = newNameEn,
                                                nameBn = newNameBn,
                                                parentId = parentId,
                                                divisionName = newDivName,
                                                districtName = newDistName,
                                            )
                                        ) { ok ->
                                            if (ok) {
                                                newNameEn = ""
                                                newNameBn = ""
                                            }
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("admin_add_location_button"),
                            ) {
                                Text(if (isBn) "এলাকা সংরক্ষণ করুন" else "Save Location")
                            }
                        }
                    }
                }

                items(locations, key = { it.id }) { loc ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${loc.nameEn} · ${loc.nameBn}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${loc.levelEnum.labelEn} · ${loc.divisionName}${if (loc.districtName.isNotBlank()) " / ${loc.districtName}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteLocation(loc.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete location", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
