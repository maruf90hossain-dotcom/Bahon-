package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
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
import com.example.data.Booking
import com.example.data.BookingOffer
import com.example.data.BookingStatus
import com.example.data.DriverListing
import com.example.data.OfferStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStage
import com.example.data.RecordPaymentInput
import com.example.data.ServiceCategory
import com.example.data.SubmitOfferInput
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.CorridorRouteBlock
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.InlineBanglaError
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.OfferStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBdt

private enum class TripsSection(val labelEn: String, val labelBn: String) {
    MY_BOOKINGS("My Bookings", "আমার বুকিং"),
    OPEN_LOADS("Open Loads", "খোলা বুকিং"),
    DRIVER_JOBS("My Jobs", "চালক/হোস্ট ট্রিপ"),
}

@Composable
fun TripsScreen(
    language: AppLanguage,
    currentUserId: String,
    profile: UserProfile?,
    authDisplayName: String,
    myDriverListing: DriverListing?,
    customerBookingsState: UiState<List<Booking>>,
    openBookingsState: UiState<List<Booking>>,
    driverAssignedBookingsState: UiState<List<Booking>>,
    customerOffersState: UiState<List<BookingOffer>>,
    driverOffersState: UiState<List<BookingOffer>>,
    isBusy: Boolean,
    onOpenBookSheet: () -> Unit,
    onSubmitOffer: (SubmitOfferInput, (Boolean) -> Unit) -> Unit,
    onAcceptOffer: (Booking, BookingOffer, List<BookingOffer>, (Boolean) -> Unit) -> Unit,
    onRejectOffer: (String) -> Unit,
    onWithdrawOffer: (String) -> Unit,
    onAdvanceBookingStatus: (String, BookingStatus, (Boolean) -> Unit) -> Unit,
    onRecordPayment: (RecordPaymentInput, (Boolean) -> Unit) -> Unit,
    onDeleteOpenBooking: (String, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = language == AppLanguage.BN
    val defaultSection = if (profile?.roleEnum == UserRole.DRIVER) TripsSection.OPEN_LOADS else TripsSection.MY_BOOKINGS
    var selectedSection by remember(profile?.role) { mutableStateOf(defaultSection) }
    var activeBookingForOffers by remember { mutableStateOf<Booking?>(null) }
    var activeBookingForBid by remember { mutableStateOf<Booking?>(null) }
    var activeBookingForPayment by remember { mutableStateOf<Booking?>(null) }

    val customerOffers = (customerOffersState as? UiState.Success)?.data.orEmpty()
    val driverOffers = (driverOffersState as? UiState.Success)?.data.orEmpty()
    val offersByBooking = remember(customerOffers) { customerOffers.groupBy { it.bookingId } }
    val driverOffersByBooking = remember(driverOffers) { driverOffers.groupBy { it.bookingId } }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "ট্রিপ ও বুকিং পরিচালনা" else "Trips & Bookings",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = if (isBn) "সারা বাংলাদেশের গাড়ি ও রুম বুকিং, প্রস্তাব ও পেমেন্ট" else "Nationwide vehicle & room requests, offers & payments",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onOpenBookSheet,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("trips_new_booking_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "নতুন" else "New")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TripsSection.entries.forEach { section ->
                FilterChip(
                    selected = selectedSection == section,
                    onClick = { selectedSection = section },
                    label = {
                        Text(
                            text = if (isBn) section.labelBn else section.labelEn,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("trips_tab_${section.name.lowercase()}"),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (selectedSection) {
            TripsSection.MY_BOOKINGS -> {
                BookingListContent(
                    isBn = isBn,
                    state = customerBookingsState,
                    emptyTitle = if (isBn) "এখনো কোনো বুকিং নেই" else "No bookings yet",
                    emptyDescBn = if (isBn) "যেকোনো জেলার গাড়ি বা রুম বুকিং পোস্ট করুন।" else "Post a vehicle or room booking in any district of Bangladesh.",
                    emptyActionLabel = if (isBn) "বুকিং করুন" else "Create Booking",
                    onEmptyAction = onOpenBookSheet,
                    itemContent = { booking ->
                        val pendingOffers = offersByBooking[booking.id].orEmpty()
                            .count { it.statusEnum == OfferStatus.PENDING }
                        BookingCard(
                            booking = booking,
                            isBn = isBn,
                            badgeText = if (pendingOffers > 0) {
                                if (isBn) "${pendingOffers}টি নতুন অফার" else "$pendingOffers new offers"
                            } else null,
                            actionLabel = if (booking.statusEnum == BookingStatus.OPEN) {
                                if (isBn) "অফার ও বিবরণ" else "Offers & Details"
                            } else {
                                if (isBn) "বিস্তারিত ও পেমেন্ট" else "Details & Payment"
                            },
                            onClick = { activeBookingForOffers = booking },
                        )
                    },
                )
            }

            TripsSection.OPEN_LOADS -> {
                BookingListContent(
                    isBn = isBn,
                    state = openBookingsState,
                    emptyTitle = if (isBn) "এই মুহূর্তে কোনো খোলা বুকিং নেই" else "No open requests right now",
                    emptyDescBn = if (isBn) "সারাদেশের নতুন বুকিং পোস্ট হলে এখানে সরাসরি দেখাবে।" else "New nationwide vehicle and room requests will appear live here.",
                    emptyActionLabel = if (isBn) "নতুন বুকিং পোস্ট" else "Post Request",
                    onEmptyAction = onOpenBookSheet,
                    itemContent = { booking ->
                        val isMine = booking.customerId == currentUserId
                        val myBid = driverOffersByBooking[booking.id].orEmpty()
                            .firstOrNull { it.statusEnum == OfferStatus.PENDING }
                        BookingCard(
                            booking = booking,
                            isBn = isBn,
                            badgeText = when {
                                isMine -> if (isBn) "আপনার পোস্ট" else "Your Post"
                                myBid != null -> "${if (isBn) "প্রস্তাব" else "Bid"}: ${formatBdt(myBid.offerAmountBdt)}"
                                else -> null
                            },
                            actionLabel = when {
                                isMine -> if (isBn) "অফার দেখুন" else "View Offers"
                                myBid != null -> if (isBn) "প্রত্যাহার" else "Withdraw"
                                else -> if (isBn) "প্রস্তাব দিন" else "Submit Offer"
                            },
                            onClick = {
                                when {
                                    isMine -> activeBookingForOffers = booking
                                    myBid != null -> onWithdrawOffer(myBid.id)
                                    else -> activeBookingForBid = booking
                                }
                            },
                        )
                    },
                )
            }

            TripsSection.DRIVER_JOBS -> {
                BookingListContent(
                    isBn = isBn,
                    state = driverAssignedBookingsState,
                    emptyTitle = if (isBn) "নির্ধারিত কোনো কাজ নেই" else "No assigned jobs yet",
                    emptyDescBn = if (isBn) "খোলা বুকিংয়ে প্রস্তাব দিন; গ্রাহক গ্রহণ করলে এখানে দেখাবে।" else "Submit offers on open bookings; accepted trips appear here.",
                    emptyActionLabel = if (isBn) "খোলা বুকিং দেখুন" else "Browse Open",
                    onEmptyAction = { selectedSection = TripsSection.OPEN_LOADS },
                    itemContent = { booking ->
                        val actionLabel = when (booking.statusEnum) {
                            BookingStatus.ASSIGNED -> if (isBn) "শুরু করুন" else "Start"
                            BookingStatus.IN_TRANSIT -> if (isBn) "সম্পন্ন করুন" else "Complete"
                            else -> if (isBn) "বিস্তারিত" else "Details"
                        }
                        BookingCard(
                            booking = booking,
                            isBn = isBn,
                            badgeText = "${if (isBn) "নির্ধারিত" else "Fare"}: ${formatBdt(booking.effectiveFareBdt)}",
                            actionLabel = actionLabel,
                            onClick = { activeBookingForOffers = booking },
                        )
                    },
                )
            }
        }
    }

    activeBookingForOffers?.let { selected ->
        val freshBooking = when (selectedSection) {
            TripsSection.MY_BOOKINGS -> (customerBookingsState as? UiState.Success)?.data?.firstOrNull { it.id == selected.id } ?: selected
            TripsSection.OPEN_LOADS -> (openBookingsState as? UiState.Success)?.data?.firstOrNull { it.id == selected.id } ?: selected
            TripsSection.DRIVER_JOBS -> (driverAssignedBookingsState as? UiState.Success)?.data?.firstOrNull { it.id == selected.id } ?: selected
        }
        val offersForBooking = offersByBooking[freshBooking.id].orEmpty()
        BookingDetailSheet(
            booking = freshBooking,
            isBn = isBn,
            currentUserId = currentUserId,
            offers = offersForBooking,
            isBusy = isBusy,
            onDismiss = { activeBookingForOffers = null },
            onAcceptOffer = { offer ->
                onAcceptOffer(freshBooking, offer, offersForBooking) { ok ->
                    if (ok) activeBookingForOffers = null
                }
            },
            onRejectOffer = onRejectOffer,
            onAdvanceStatus = { next ->
                onAdvanceBookingStatus(freshBooking.id, next) { ok ->
                    if (ok) activeBookingForOffers = null
                }
            },
            onOpenRecordPayment = {
                activeBookingForPayment = freshBooking
            },
            onDeleteOpenBooking = {
                onDeleteOpenBooking(freshBooking.id) { ok ->
                    if (ok) activeBookingForOffers = null
                }
            },
        )
    }

    activeBookingForPayment?.let { target ->
        RecordPaymentSheet(
            booking = target,
            isBn = isBn,
            isBusy = isBusy,
            onDismiss = { activeBookingForPayment = null },
            onSubmit = { input ->
                onRecordPayment(input) { ok ->
                    if (ok) activeBookingForPayment = null
                }
            },
        )
    }

    activeBookingForBid?.let { target ->
        SubmitOfferSheet(
            language = language,
            booking = target,
            defaultDriverName = myDriverListing?.displayName
                ?: profile?.displayName?.ifBlank { authDisplayName }
                ?: authDisplayName,
            defaultVehicleLabel = myDriverListing?.vehicleLabel.orEmpty(),
            isBusy = isBusy,
            onDismiss = { activeBookingForBid = null },
            onSubmit = { input ->
                onSubmitOffer(input) { ok ->
                    if (ok) activeBookingForBid = null
                }
            },
        )
    }
}

@Composable
private fun BookingListContent(
    isBn: Boolean,
    state: UiState<List<Booking>>,
    emptyTitle: String,
    emptyDescBn: String,
    emptyActionLabel: String,
    onEmptyAction: () -> Unit,
    itemContent: @Composable (Booking) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (state) {
            UiState.Loading -> item { LoadingStateCard(if (isBn) "বুকিং তালিকা লোড হচ্ছে…" else "Loading bookings…") }
            is UiState.Error -> item { ErrorStateCard(state.messageBn) }
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            titleEn = emptyTitle,
                            descriptionBn = emptyDescBn,
                            icon = Icons.Outlined.LocalShipping,
                            actionLabel = emptyActionLabel,
                            onAction = onEmptyAction,
                        )
                    }
                } else {
                    items(state.data, key = { it.id }) { booking ->
                        itemContent(booking)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

private fun formatLocationLabel(division: String, district: String, upazila: String, area: String): String {
    val parts = listOf(area, upazila, district, division)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
    return parts.joinToString(", ").ifBlank { "Bangladesh" }
}

@Composable
private fun BookingCard(
    booking: Booking,
    isBn: Boolean,
    badgeText: String?,
    actionLabel: String,
    onClick: () -> Unit,
) {
    val isRoom = booking.serviceCategoryEnum == ServiceCategory.ROOM
    val pickupTitle = booking.pickupDistrict.ifBlank { booking.pickupArea }
    val dropTitle = booking.dropDistrict.ifBlank { booking.dropArea }
    val pickupSub = formatLocationLabel(booking.pickupDivision, booking.pickupDistrict, booking.pickupUpazila, booking.pickupArea)
    val dropSub = formatLocationLabel(booking.dropDivision, booking.dropDistrict, booking.dropUpazila, booking.dropArea)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("booking_card_${booking.id}"),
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BookingStatusPill(booking.statusEnum)
                    StatusPill(
                        text = if (isBn) booking.serviceCategoryEnum.labelBn else booking.serviceCategoryEnum.labelEn,
                        containerColor = if (isRoom) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (isRoom) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (badgeText != null) {
                    StatusPill(
                        text = badgeText,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            if (isRoom) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Hotel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "${booking.roomTypeEnum.let { if (isBn) it.labelBn else it.labelEn }} · $pickupTitle",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = pickupSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                CorridorRouteBlock(
                    pickupArea = pickupTitle,
                    pickupDetail = booking.pickupDetail.ifBlank { pickupSub },
                    dropArea = dropTitle,
                    dropDetail = booking.dropDetail.ifBlank { dropSub },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRoom) {
                            "${booking.guestCount} ${if (isBn) "অতিথি" else "guests"} · ${booking.nightsCount} ${if (isBn) "রাত" else "nights"}"
                        } else {
                            "${booking.vehicleTypeEnum.let { if (isBn) it.labelBn else it.labelEn }} · ${booking.weightKg} kg"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = booking.cargoDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatBdt(booking.effectiveFareBdt),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (booking.advancePaidBdt > 0L || booking.driverPayoutBdt > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${if (isBn) "অগ্রিম" else "Advance"}: ${formatBdt(booking.advancePaidBdt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${if (isBn) "বাকি" else "Due"}: ${formatBdt(booking.remainingBalanceBdt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (booking.assignedDriverName.isNotBlank()) {
                    Text(
                        text = "${if (isBn) "নির্ধারিত" else "Provider"}: ${booking.assignedDriverName}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else if (booking.scheduledNote.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = booking.scheduledNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingDetailSheet(
    booking: Booking,
    isBn: Boolean,
    currentUserId: String,
    offers: List<BookingOffer>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAcceptOffer: (BookingOffer) -> Unit,
    onRejectOffer: (String) -> Unit,
    onAdvanceStatus: (BookingStatus) -> Unit,
    onOpenRecordPayment: () -> Unit,
    onDeleteOpenBooking: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isCustomer = booking.customerId == currentUserId
    val isAssignedDriver = booking.assignedDriverId == currentUserId
    val isRoom = booking.serviceCategoryEnum == ServiceCategory.ROOM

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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BookingStatusPill(booking.statusEnum)
                    StatusPill(
                        text = if (isBn) booking.serviceCategoryEnum.labelBn else booking.serviceCategoryEnum.labelEn,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
                }
            }

            CorridorRouteBlock(
                pickupArea = booking.pickupDistrict.ifBlank { booking.pickupArea },
                pickupDetail = formatLocationLabel(booking.pickupDivision, booking.pickupDistrict, booking.pickupUpazila, booking.pickupArea),
                dropArea = booking.dropDistrict.ifBlank { booking.dropArea },
                dropDetail = formatLocationLabel(booking.dropDivision, booking.dropDistrict, booking.dropUpazila, booking.dropArea),
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isRoom) {
                            "${booking.roomTypeEnum.let { if (isBn) it.labelBn else it.labelEn }} · ${booking.guestCount} ${if (isBn) "অতিথি" else "guests"} · ${booking.nightsCount} ${if (isBn) "রাত" else "nights"}"
                        } else {
                            "${booking.vehicleTypeEnum.let { if (isBn) it.labelBn else it.labelEn }} · ${booking.weightKg} kg"
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(booking.cargoDescription, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${if (isBn) "মোট ভাড়া" else "Total Fare"}: ${formatBdt(booking.effectiveFareBdt)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (booking.assignedDriverId.isNotBlank()) {
                        Text(
                            text = "${if (isBn) "অগ্রিম পরিশোধিত" else "Advance Paid"}: ${formatBdt(booking.advancePaidBdt)} · ${if (isBn) "বাকি" else "Remaining"}: ${formatBdt(booking.remainingBalanceBdt)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "${if (isBn) "চালক/হোস্ট পেমেন্ট" else "Provider Payout"}: ${formatBdt(booking.driverPayoutBdt)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "${if (isBn) "নির্ধারিত" else "Assigned"}: ${booking.assignedDriverName}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            // Record advance / remaining / driver payout button for participants of assigned+ bookings
            if ((isCustomer || isAssignedDriver) && booking.assignedDriverId.isNotBlank() && booking.statusEnum != BookingStatus.CANCELLED) {
                OutlinedButton(
                    onClick = onOpenRecordPayment,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("record_payment_button"),
                ) {
                    Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "অগ্রিম / বাকি / চালক পেমেন্ট রেকর্ড করুন" else "Record Advance / Balance / Payout")
                }
            }

            if (isAssignedDriver && booking.statusEnum == BookingStatus.ASSIGNED) {
                Button(
                    onClick = { onAdvanceStatus(BookingStatus.IN_TRANSIT) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("start_transit_button"),
                ) {
                    Text(if (isBn) "যাত্রা / সেবা শুরু করুন" else "Start Trip / Check-in")
                }
            }
            if ((isAssignedDriver || isCustomer) && booking.statusEnum == BookingStatus.IN_TRANSIT) {
                Button(
                    onClick = { onAdvanceStatus(BookingStatus.COMPLETED) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("complete_trip_button"),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "সম্পন্ন হয়েছে চিহ্নিত করুন" else "Mark Completed")
                }
            }

            if (isCustomer) {
                Text(
                    text = if (isBn) "প্রাপ্ত ভাড়া প্রস্তাব (${offers.size})" else "Received Offers (${offers.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (offers.isEmpty()) {
                    Text(
                        text = if (isBn) "এখনো কোনো প্রস্তাব আসেনি। সংশ্লিষ্ট এলাকার চালক/হোস্টকে নোটিফিকেশন পাঠানো হয়েছে।" else "No offers yet. Matching available providers have been notified.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    offers.forEach { offer ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(offer.driverName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${offer.vehicleLabel} · ${offer.etaMinutes} ${if (isBn) "মিনিটে পৌঁছাবে" else "min ETA"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        formatBdt(offer.offerAmountBdt),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (offer.note.isNotBlank()) {
                                    Text(offer.note, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OfferStatusPill(offer.statusEnum)
                                    if (booking.statusEnum == BookingStatus.OPEN && offer.statusEnum == OfferStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onRejectOffer(offer.id) },
                                                enabled = !isBusy,
                                            ) {
                                                Text(if (isBn) "বাতিল" else "Reject")
                                            }
                                            Button(
                                                onClick = { onAcceptOffer(offer) },
                                                enabled = !isBusy,
                                                modifier = Modifier.testTag("accept_offer_${offer.id}"),
                                            ) {
                                                Text(if (isBn) "গ্রহণ" else "Accept")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (booking.statusEnum in listOf(BookingStatus.OPEN, BookingStatus.ASSIGNED)) {
                    OutlinedButton(
                        onClick = { onAdvanceStatus(BookingStatus.CANCELLED) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(if (isBn) "বুকিং বাতিল করুন" else "Cancel Booking")
                    }
                }
                if (booking.statusEnum in listOf(BookingStatus.OPEN, BookingStatus.CANCELLED)) {
                    OutlinedButton(
                        onClick = onDeleteOpenBooking,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "মুছে ফেলুন" else "Delete")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentSheet(
    booking: Booking,
    isBn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (RecordPaymentInput) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stage by remember { mutableStateOf(if (booking.advancePaidBdt == 0L) PaymentStage.ADVANCE else PaymentStage.REMAINING) }
    var method by remember { mutableStateOf(PaymentMethod.BKASH_REFERENCE) }
    var amountText by remember {
        val suggested = if (booking.advancePaidBdt == 0L) {
            (booking.effectiveFareBdt / 3).coerceAtLeast(100L)
        } else {
            booking.remainingBalanceBdt.coerceAtLeast(100L)
        }
        mutableStateOf(suggested.toString())
    }
    var refCode by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var markPaid by remember { mutableStateOf(true) }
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
            Text(
                text = if (isBn) "পেমেন্ট রেকর্ড করুন" else "Record Payment Entry",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "${if (isBn) "মোট" else "Total"}: ${formatBdt(booking.effectiveFareBdt)} · ${if (isBn) "বাকি" else "Due"}: ${formatBdt(booking.remainingBalanceBdt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )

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

            Text(if (isBn) "মাধ্যম" else "Payment Method", style = MaterialTheme.typography.labelLarge)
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
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(7) },
                label = { Text(if (isBn) "পরিমাণ (৳) *" else "Amount (৳) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("record_payment_amount_input"),
            )
            OutlinedTextField(
                value = refCode,
                onValueChange = { refCode = it.take(64) },
                label = { Text(if (isBn) "TrxID / রেফারেন্স নম্বর" else "TrxID / Reference") },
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isBn) "পরিশোধিত হিসেবে চিহ্নিত করুন" else "Mark as Paid", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = markPaid, onCheckedChange = { markPaid = it })
            }

            errorBn?.let { InlineBanglaError(it) }

            Button(
                onClick = {
                    val amt = amountText.toLongOrNull()
                    if (amt == null || amt !in 1L..500000L) {
                        errorBn = if (isBn) "সঠিক পরিমাণ লিখুন (৳১ – ৳৫,০০,০০০)।" else "Enter a valid amount (৳1–৳500,000)."
                    } else {
                        errorBn = null
                        onSubmit(
                            RecordPaymentInput(
                                booking = booking,
                                amountBdt = amt,
                                paymentStage = stage,
                                paymentMethod = method,
                                referenceCode = refCode,
                                markPaid = markPaid,
                                notes = notes,
                            )
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_record_payment_button"),
            ) {
                Text(if (isBusy) (if (isBn) "সংরক্ষণ হচ্ছে…" else "Saving…") else (if (isBn) "পেমেন্ট সংরক্ষণ করুন" else "Save Payment"))
            }
        }
    }
}
