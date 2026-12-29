package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BangladeshGeography
import com.example.data.DriverListing
import com.example.data.LocationNode
import com.example.data.ProviderServiceScope
import com.example.data.SaveDriverInput
import com.example.data.ServiceCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VehicleType
import com.example.ui.components.BangladeshLocationCascade
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.InlineBanglaError
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.SelectedLocation
import com.example.ui.components.StatusPill
import com.example.ui.components.VehicleArtwork
import com.example.ui.components.formatBdt

@Composable
fun DriversScreen(
    language: AppLanguage,
    profile: UserProfile?,
    authDisplayName: String,
    dynamicLocations: List<LocationNode>,
    availableDriversState: UiState<List<DriverListing>>,
    myDriverListingState: UiState<DriverListing?>,
    isBusy: Boolean,
    onSaveDriverListing: (SaveDriverInput, DriverListing?, (Boolean) -> Unit) -> Unit,
    onToggleAvailability: (Boolean) -> Unit,
    onBookService: (ServiceCategory, VehicleType, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = language == AppLanguage.BN
    var vehicleFilter by remember { mutableStateOf<VehicleType?>(null) }
    var nationwideOnly by remember { mutableStateOf(false) }
    var showDriverSheet by remember { mutableStateOf(false) }
    val myListing = (myDriverListingState as? UiState.Success)?.data

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = if (isBn) "চালক ও রুম হোস্ট ডিরেক্টরি" else "Drivers & Room Hosts",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = if (isBn) {
                        "সারা বাংলাদেশের উপলব্ধ গাড়ি চালক ও রুম হোস্ট"
                    } else {
                        "Nationwide verified vehicles, pickups & room rental hosts"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // My Driver / Host Listing Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (myListing != null) {
                                    if (isBn) "আমার সেবা · ${myListing.vehicleLabel}" else "My Listing · ${myListing.vehicleLabel}"
                                } else {
                                    if (isBn) "চালক বা রুম হোস্ট হিসেবে যুক্ত হোন" else "Register as Driver or Host"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (myListing != null) {
                                    val coverage = if (myListing.nationwideService) {
                                        if (isBn) "সারাদেশে সেবা চালু" else "Nationwide service active"
                                    } else {
                                        "${myListing.serviceDistrict.ifBlank { myListing.baseArea }} · ${myListing.serviceDivision}"
                                    }
                                    "${myListing.truckNumber} · $coverage"
                                } else {
                                    if (isBn) {
                                        "আপনার সেবা এলাকা নির্বাচন করুন অথবা সারাদেশে সেবা চালু করে সরাসরি বুকিং পান।"
                                    } else {
                                        "Select your service districts or enable nationwide coverage to receive alerts."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (myListing != null) {
                            Switch(
                                checked = myListing.available,
                                onCheckedChange = onToggleAvailability,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("driver_availability_switch"),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { showDriverSheet = true },
                            modifier = Modifier.testTag("manage_driver_listing_button"),
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (myListing != null) {
                                    if (isBn) "তথ্য ও এলাকা আপডেট" else "Edit Listing & Area"
                                } else {
                                    if (isBn) "নিবন্ধন করুন" else "Register Service"
                                }
                            )
                        }
                        if (myListing != null) {
                            StatusPill(
                                text = if (myListing.available) {
                                    if (isBn) "ONLINE · প্রস্তুত" else "ONLINE"
                                } else {
                                    if (isBn) "OFFLINE · বন্ধ" else "OFFLINE"
                                },
                                containerColor = if (myListing.available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (myListing.available) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = nationwideOnly,
                    onClick = { nationwideOnly = !nationwideOnly },
                    label = { Text(if (isBn) "সারাদেশে সেবা" else "Nationwide") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("filter_nationwide_chip"),
                )
                FilterChip(
                    selected = vehicleFilter == null,
                    onClick = { vehicleFilter = null },
                    label = { Text(if (isBn) "সব" else "All") },
                )
                VehicleType.entries.forEach { type ->
                    FilterChip(
                        selected = vehicleFilter == type,
                        onClick = { vehicleFilter = type },
                        label = { Text(if (isBn) type.labelBn else type.labelEn) },
                    )
                }
            }
        }

        when (availableDriversState) {
            UiState.Loading -> item { LoadingStateCard(if (isBn) "চালক ও হোস্টদের তথ্য লোড হচ্ছে…" else "Loading providers…") }
            is UiState.Error -> item { ErrorStateCard(availableDriversState.messageBn) }
            is UiState.Success -> {
                val filtered = availableDriversState.data.filter { d ->
                    (vehicleFilter == null || d.vehicleTypeEnum == vehicleFilter) &&
                        (!nationwideOnly || d.nationwideService)
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            titleEn = if (isBn) "কোনো মিল থাকা চালক বা হোস্ট নেই" else "No matching providers online",
                            descriptionBn = if (isBn) "ফিল্টার পরিবর্তন করুন অথবা নিজেই নিবন্ধন করুন।" else "Reset filters or register your own listing.",
                            icon = Icons.Outlined.LocalShipping,
                            actionLabel = if (isBn) "ফিল্টার রিসেট" else "Reset Filters",
                            onAction = {
                                vehicleFilter = null
                                nationwideOnly = false
                            },
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { driver ->
                        DriverDirectoryCard(
                            driver = driver,
                            isBn = isBn,
                            onRequestClick = {
                                val cat = if (driver.serviceScopeEnum == ProviderServiceScope.ROOM) {
                                    ServiceCategory.ROOM
                                } else {
                                    ServiceCategory.VEHICLE
                                }
                                onBookService(cat, driver.vehicleTypeEnum, driver.serviceDistrict.ifBlank { driver.baseArea })
                            },
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showDriverSheet) {
        EditDriverListingSheet(
            language = language,
            existing = myListing,
            defaultName = profile?.displayName?.ifBlank { authDisplayName } ?: authDisplayName,
            defaultDivision = profile?.homeDivision?.ifBlank { "Dhaka" } ?: "Dhaka",
            defaultDistrict = profile?.homeDistrict?.ifBlank { profile.defaultArea.ifBlank { "Dhaka" } } ?: "Dhaka",
            dynamicLocations = dynamicLocations,
            isBusy = isBusy,
            onDismiss = { showDriverSheet = false },
            onSave = { input ->
                onSaveDriverListing(input, myListing) { ok ->
                    if (ok) showDriverSheet = false
                }
            },
        )
    }
}

@Composable
private fun DriverDirectoryCard(
    driver: DriverListing,
    isBn: Boolean,
    onRequestClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VehicleArtwork(
                    vehicleType = driver.vehicleTypeEnum,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = driver.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Text(
                        text = driver.vehicleLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${driver.truckNumber} · ${driver.serviceDistrict.ifBlank { driver.baseArea }}, ${driver.serviceDivision}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (driver.nationwideService) {
                            StatusPill(
                                text = if (isBn) "সারাদেশে" else "Nationwide",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        StatusPill(
                            text = if (isBn) driver.serviceScopeEnum.labelBn else driver.serviceScopeEnum.labelEn,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text("%.1f".format(driver.rating), style = MaterialTheme.typography.labelSmall)
                        }
                        Text("${driver.capacityKg} kg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${driver.completedTrips} trips", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (driver.serviceAreas.isNotEmpty() && !driver.nationwideService) {
                Text(
                    text = (if (isBn) "সেবা এলাকা: " else "Areas: ") + driver.serviceAreas.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (isBn) "শুরুর ভাড়া" else "Starting Fare",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatBdt(driver.baseFareBdt),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedButton(
                    onClick = onRequestClick,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(if (isBn) "বুকিং পোস্ট করুন" else "Post Booking")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditDriverListingSheet(
    language: AppLanguage,
    existing: DriverListing?,
    defaultName: String,
    defaultDivision: String,
    defaultDistrict: String,
    dynamicLocations: List<LocationNode>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (SaveDriverInput) -> Unit,
) {
    val isBn = language == AppLanguage.BN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayName by remember { mutableStateOf(existing?.displayName ?: defaultName) }
    var vehicleLabel by remember { mutableStateOf(existing?.vehicleLabel.orEmpty()) }
    var truckNumber by remember { mutableStateOf(existing?.truckNumber.orEmpty()) }
    var vehicleType by remember { mutableStateOf(existing?.vehicleTypeEnum ?: VehicleType.PICKUP) }
    var serviceScope by remember { mutableStateOf(existing?.serviceScopeEnum ?: ProviderServiceScope.VEHICLE) }
    var selectedLoc by remember {
        val dist = existing?.serviceDistrict?.ifBlank { existing.baseArea } ?: defaultDistrict
        val div = existing?.serviceDivision?.ifBlank { BangladeshGeography.divisionForDistrict(dist).nameEn } ?: defaultDivision
        mutableStateOf(
            SelectedLocation(
                division = div,
                district = dist,
                upazila = "",
                union = "",
                area = existing?.baseArea ?: dist,
            )
        )
    }
    var serviceAreasText by remember { mutableStateOf(existing?.serviceAreas?.joinToString(", ").orEmpty()) }
    var nationwideService by remember { mutableStateOf(existing?.nationwideService ?: false) }
    var capacityText by remember { mutableStateOf((existing?.capacityKg ?: 1200L).toString()) }
    var baseFareText by remember { mutableStateOf((existing?.baseFareBdt ?: 1500L).toString()) }
    var available by remember { mutableStateOf(existing?.available ?: true) }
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
                Text(
                    text = if (isBn) "চালক / হোস্টের সেবার তথ্য" else "Provider Listing & Coverage",
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(80) },
                label = { Text(if (isBn) "নাম *" else "Display Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = vehicleLabel,
                onValueChange = { vehicleLabel = it.take(80) },
                label = { Text(if (isBn) "গাড়ির মডেল / রুমের বিবরণ *" else "Vehicle Model / Room Title *") },
                placeholder = { Text("Tata Ace Mini-Truck / Cox's Bazar Guest House") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = truckNumber,
                onValueChange = { truckNumber = it.take(40) },
                label = { Text(if (isBn) "নম্বর প্লেট / রেজিস্ট্রেশন আইডি *" else "Plate / Property ID *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(if (isBn) "সেবার ধরন" else "Service Scope", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProviderServiceScope.entries.forEach { scope ->
                    FilterChip(
                        selected = serviceScope == scope,
                        onClick = { serviceScope = scope },
                        label = { Text(if (isBn) scope.labelBn else scope.labelEn, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (serviceScope != ProviderServiceScope.ROOM) {
                Text(if (isBn) "গাড়ির ধরন" else "Vehicle Type", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VehicleType.entries.forEach { type ->
                        FilterChip(
                            selected = vehicleType == type,
                            onClick = { vehicleType = type },
                            label = { Text(if (isBn) type.labelBn else type.labelEn, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "সারাদেশে সেবা চালু (All Bangladesh)" else "Enable Nationwide Service",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (isBn) "চালু করলে ৬৪ জেলার বুকিং নোটিফিকেশন পাবেন।" else "Receive booking alerts from all 64 districts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = nationwideService,
                        onCheckedChange = { nationwideService = it },
                        modifier = Modifier.testTag("driver_nationwide_switch"),
                    )
                }
            }

            BangladeshLocationCascade(
                labelPrefix = if (isBn) "প্রধান অবস্থান · Base Location" else "Base Service Location",
                language = language,
                dynamicLocations = dynamicLocations,
                value = selectedLoc,
                onChange = { selectedLoc = it },
            )

            if (!nationwideService) {
                OutlinedTextField(
                    value = serviceAreasText,
                    onValueChange = { serviceAreasText = it.take(240) },
                    label = { Text(if (isBn) "অতিরিক্ত সেবা জেলা/এলাকা (কমা দিয়ে)" else "Extra Service Districts/Areas (comma-separated)") },
                    placeholder = { Text("Dhaka, Gazipur, Narayanganj") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = capacityText,
                    onValueChange = { capacityText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text(if (isBn) "ধারণক্ষমতা (kg) *" else "Capacity (kg) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = baseFareText,
                    onValueChange = { baseFareText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text(if (isBn) "শুরুর ভাড়া (৳) *" else "Base Fare (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isBn) "এখন বুকিং নেওয়ার জন্য প্রস্তুত (Online)" else "Available for new bookings (Online)",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(checked = available, onCheckedChange = { available = it })
            }

            errorBn?.let { InlineBanglaError(it) }

            Button(
                onClick = {
                    val cap = capacityText.toLongOrNull()
                    val fare = baseFareText.toLongOrNull()
                    val extraAreas = serviceAreasText
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .take(12)
                    when {
                        displayName.trim().isEmpty() -> errorBn = if (isBn) "নাম লিখুন।" else "Enter display name."
                        vehicleLabel.trim().isEmpty() -> errorBn = if (isBn) "গাড়ি বা রুমের বিবরণ লিখুন।" else "Enter vehicle or room details."
                        truckNumber.trim().length < 3 -> errorBn = if (isBn) "সঠিক নম্বর প্লেট বা আইডি লিখুন।" else "Enter a valid plate/ID."
                        cap == null || cap !in 1L..15000L -> errorBn = if (isBn) "ধারণক্ষমতা ১ থেকে ১৫,০০০ কেজির মধ্যে হতে হবে।" else "Capacity must be 1–15,000 kg."
                        fare == null || fare !in 100L..200000L -> errorBn = if (isBn) "ভাড়া ১০০ থেকে ২,০০,০০০ টাকার মধ্যে হতে হবে।" else "Base fare must be ৳100–৳200,000."
                        else -> {
                            errorBn = null
                            onSave(
                                SaveDriverInput(
                                    displayName = displayName,
                                    vehicleLabel = vehicleLabel,
                                    truckNumber = truckNumber,
                                    vehicleType = vehicleType,
                                    serviceCategory = serviceScope,
                                    baseArea = selectedLoc.area.ifBlank { selectedLoc.district },
                                    serviceDivision = selectedLoc.division,
                                    serviceDistrict = selectedLoc.district,
                                    serviceAreas = extraAreas,
                                    nationwideService = nationwideService,
                                    capacityKg = cap,
                                    baseFareBdt = fare,
                                    available = available,
                                )
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_driver_listing_button"),
            ) {
                Text(if (isBusy) (if (isBn) "সংরক্ষণ হচ্ছে…" else "Saving…") else (if (isBn) "সংরক্ষণ করুন" else "Save Listing"))
            }
        }
    }
}
