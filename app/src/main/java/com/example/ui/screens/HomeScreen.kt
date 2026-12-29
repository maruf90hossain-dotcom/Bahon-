package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BangladeshCorridorHubs
import com.example.data.Booking
import com.example.data.DriverListing
import com.example.data.ProviderServiceScope
import com.example.data.RoomType
import com.example.data.ServiceCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VehicleType
import com.example.ui.components.BrandEmblem
import com.example.ui.components.CorridorHeroImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VehicleArtwork
import com.example.ui.components.formatBdt
import com.example.ui.components.hubLabelBn

@Composable
fun HomeScreen(
    language: AppLanguage,
    profile: UserProfile?,
    authDisplayName: String,
    selectedHub: String,
    selectedServiceCategory: ServiceCategory,
    selectedVehicle: VehicleType,
    unreadNotificationCount: Int,
    availableDriversState: UiState<List<DriverListing>>,
    customerBookingsState: UiState<List<Booking>>,
    openBookingsState: UiState<List<Booking>>,
    onToggleLanguage: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSelectServiceCategory: (ServiceCategory) -> Unit,
    onSelectHub: (String) -> Unit,
    onSelectVehicle: (VehicleType) -> Unit,
    onSwitchRole: (UserRole) -> Unit,
    onOpenBookSheet: (ServiceCategory, VehicleType, String) -> Unit,
    onOpenTripsTab: () -> Unit,
    onOpenDriversTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = language == AppLanguage.BN
    val activeRole = profile?.roleEnum ?: UserRole.CUSTOMER
    val displayName = profile?.displayName?.ifBlank { authDisplayName } ?: authDisplayName.ifBlank { "Bahon User" }

    val availableDriversCount = (availableDriversState as? UiState.Success)?.data?.size ?: 0
    val openLoadsCount = (openBookingsState as? UiState.Success)?.data?.size ?: 0
    val myBookingsCount = (customerBookingsState as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Brand, Language, Notification & Role Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        BrandEmblem(size = 40.dp)
                        Column {
                            Text(
                                text = if (isBn) "Bahon · বাহন" else "Bahon",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isBn) {
                                    "স্বাগতম, ${displayName.substringBefore(' ')}"
                                } else {
                                    "Welcome, ${displayName.substringBefore(' ')}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("home_language_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = stringResource(R.string.cd_language_toggle),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge {
                                            Text(
                                                if (unreadNotificationCount > 9) "9+" else "$unreadNotificationCount"
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (isBn) "৮ বিভাগ · ৬৪ জেলা · সারা বাংলাদেশ" else "8 Divisions · 64 Districts · Nationwide",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                            .clickable {
                                val next = if (activeRole == UserRole.CUSTOMER) UserRole.DRIVER else UserRole.CUSTOMER
                                onSwitchRole(next)
                            }
                            .testTag("home_role_switch_chip"),
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = "Switch role",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isBn) activeRole.labelBn else activeRole.labelEn,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Nationwide Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp)),
                tonalElevation = 2.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                ) {
                    CorridorHeroImage(modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.1f),
                                        Color.Black.copy(alpha = 0.74f),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(
                            text = if (isBn) "সারাদেশে চালু · 8 DIVISIONS · 64 DISTRICTS" else "LIVE NATIONWIDE · ALL BANGLADESH",
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.White,
                        )
                        Text(
                            text = if (activeRole == UserRole.CUSTOMER) {
                                if (isBn) "বাংলাদেশের যেকোনো জেলায় গাড়ি ও রুম ভাড়া" else "Book vehicles & rooms in any district"
                            } else {
                                if (isBn) "সারাদেশের খোলা বুকিংয়ে প্রস্তাব দিন ও আয় করুন" else "Bid on nationwide open vehicle & room requests"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = if (isBn) "ঢাকা · চট্টগ্রাম · সিলেট · রাজশাহী · খুলনা · বরিশাল · রংপুর · ময়মনসিংহ" else "Dhaka · Chattogram · Sylhet · Rajshahi · Khulna · Barishal · Rangpur · Mymensingh",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Service Category Toggle (Vehicle vs Room Rental)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ServiceCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedServiceCategory == cat,
                        onClick = { onSelectServiceCategory(cat) },
                        label = {
                            Text(if (isBn) cat.labelBn else cat.labelEn)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (cat == ServiceCategory.VEHICLE) Icons.Outlined.LocalShipping else Icons.Outlined.Hotel,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_service_chip_${cat.wireValue}"),
                    )
                }
            }
        }

        // Live KPI Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = if (isBn) "চালক/হোস্ট" else "Providers",
                    value = "$availableDriversCount",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = if (isBn) "ওপেন রিকোয়েস্ট" else "Open Requests",
                    value = "$openLoadsCount",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = if (isBn) "আমার বুকিং" else "My Bookings",
                    value = "$myBookingsCount",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Primary CTA Button
        item {
            Button(
                onClick = {
                    if (activeRole == UserRole.CUSTOMER) {
                        onOpenBookSheet(selectedServiceCategory, selectedVehicle, selectedHub)
                    } else {
                        onOpenTripsTab()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("home_primary_cta"),
            ) {
                Icon(
                    imageVector = if (activeRole == UserRole.CUSTOMER) Icons.Default.Add else Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (activeRole == UserRole.CUSTOMER) {
                        if (selectedServiceCategory == ServiceCategory.ROOM) {
                            if (isBn) "রুম ভাড়া বুক করুন" else "Book a Room Anywhere"
                        } else {
                            if (isBn) "${selectedVehicle.labelBn} বুক করুন" else "Book ${selectedVehicle.labelEn}"
                        }
                    } else {
                        if (isBn) "খোলা বুকিং দেখুন ও প্রস্তাব দিন ($openLoadsCount)" else "Browse Open Requests ($openLoadsCount)"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        // Nationwide Division / Major Hub Quick Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isBn) "বিভাগ ও প্রধান হাব (সব ৬৪ জেলা চালু)" else "Quick Division Hubs (All 64 Districts Live)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BangladeshCorridorHubs.forEach { hub ->
                        FilterChip(
                            selected = selectedHub == hub.id,
                            onClick = { onSelectHub(hub.id) },
                            label = {
                                Text(
                                    text = if (isBn) hub.labelBn else hub.labelEn,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("hub_chip_${hub.id.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Fleet or Room Type Selector
        if (selectedServiceCategory == ServiceCategory.VEHICLE) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isBn) "গাড়ির ধরন বেছে নিন" else "Select Vehicle Type",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VehicleType.entries.forEach { vehicle ->
                            val isSelected = selectedVehicle == vehicle
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable { onSelectVehicle(vehicle) }
                                    .testTag("vehicle_card_${vehicle.wireValue}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    VehicleArtwork(
                                        vehicleType = vehicle,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 3f)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                    Text(
                                        text = if (isBn) vehicle.labelBn else vehicle.labelEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = vehicle.capacityRange,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = formatBdt(vehicle.typicalFareBdt.toLong()),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) "রুম ও থাকার ধরন" else "Room & Stay Options",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RoomType.entries.forEach { rt ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                    .clickable { onOpenBookSheet(ServiceCategory.ROOM, selectedVehicle, selectedHub) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Hotel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = if (isBn) rt.labelBn else rt.labelEn,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Text(
                                        text = "${formatBdt(rt.typicalFareBdt.toLong())} / ${if (isBn) "রাত" else "night"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Available Providers Nearby or Nationwide Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isBn) "উপলব্ধ চালক ও হোস্ট" else "Available Providers",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(
                    onClick = onOpenDriversTab,
                    modifier = Modifier.testTag("see_all_drivers_button"),
                ) {
                    Text(if (isBn) "সব দেখুন" else "See all")
                }
            }
        }

        when (availableDriversState) {
            UiState.Loading -> item {
                LoadingStateCard(if (isBn) "উপলব্ধ চালক ও হোস্টের তালিকা লোড হচ্ছে…" else "Loading available providers…")
            }
            is UiState.Error -> item { ErrorStateCard(availableDriversState.messageBn) }
            is UiState.Success -> {
                val filtered = availableDriversState.data
                    .filter {
                        it.nationwideService ||
                            it.serviceDivision.equals(selectedHub, ignoreCase = true) ||
                            it.serviceDistrict.equals(selectedHub, ignoreCase = true) ||
                            it.baseArea.equals(selectedHub, ignoreCase = true)
                    }
                    .ifEmpty { availableDriversState.data }
                    .take(4)

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            titleEn = if (isBn) "এখনো কোনো চালক বা হোস্ট অনলাইনে নেই" else "No providers online yet",
                            descriptionBn = if (isBn) {
                                "আপনি চালক/হোস্ট হিসেবে নিবন্ধন করুন অথবা সরাসরি বুকিং পোস্ট করুন।"
                            } else {
                                "Register as a driver/host or post a nationwide booking request."
                            },
                            actionLabel = if (isBn) "চালক/হোস্ট হিসেবে যুক্ত হোন" else "Join as Provider",
                            onAction = onOpenDriversTab,
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { driver ->
                        DriverPreviewCard(
                            driver = driver,
                            isBn = isBn,
                            onBookClick = {
                                val cat = if (driver.serviceScopeEnum == ProviderServiceScope.ROOM) {
                                    ServiceCategory.ROOM
                                } else {
                                    ServiceCategory.VEHICLE
                                }
                                onOpenBookSheet(cat, driver.vehicleTypeEnum, driver.serviceDistrict.ifBlank { driver.baseArea })
                            },
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun DriverPreviewCard(
    driver: DriverListing,
    isBn: Boolean,
    onBookClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onBookClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            VehicleArtwork(
                vehicleType = driver.vehicleTypeEnum,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = driver.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (driver.nationwideService) {
                        StatusPill(
                            text = if (isBn) "সারাদেশে" else "Nationwide",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                val locationText = driver.serviceDistrict.ifBlank { driver.baseArea }
                Text(
                    text = "${driver.vehicleLabel} · $locationText (${hubLabelBn(locationText)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "%.1f".format(driver.rating),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = if (isBn) driver.serviceScopeEnum.labelBn else driver.serviceScopeEnum.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatBdt(driver.baseFareBdt),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
