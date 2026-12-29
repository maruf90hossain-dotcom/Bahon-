package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BangladeshGeography
import com.example.data.Booking
import com.example.data.CreateBookingInput
import com.example.data.LocationNode
import com.example.data.RoomType
import com.example.data.ServiceCategory
import com.example.data.SubmitOfferInput
import com.example.data.VehicleType
import com.example.ui.components.BangladeshLocationCascade
import com.example.ui.components.InlineBanglaError
import com.example.ui.components.SelectedLocation
import com.example.ui.components.formatBdt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBookingSheet(
    language: AppLanguage,
    initialServiceCategory: ServiceCategory,
    initialVehicle: VehicleType,
    initialPickupHub: String,
    dynamicLocations: List<LocationNode>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (CreateBookingInput) -> Unit,
) {
    val isBn = language == AppLanguage.BN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialDiv = remember(initialPickupHub) { BangladeshGeography.divisionForDistrict(initialPickupHub).nameEn }

    var serviceCategory by remember { mutableStateOf(initialServiceCategory) }
    var pickupLoc by remember {
        mutableStateOf(
            SelectedLocation(
                division = initialDiv,
                district = BangladeshGeography.findDistrict(initialPickupHub)?.nameEn ?: "Dhaka",
                upazila = "",
                union = "",
                area = initialPickupHub,
            )
        )
    }
    var pickupDetail by remember { mutableStateOf("") }
    var dropLoc by remember {
        mutableStateOf(
            SelectedLocation(
                division = if (initialDiv == "Dhaka") "Chattogram" else "Dhaka",
                district = if (initialDiv == "Dhaka") "Chattogram" else "Dhaka",
                upazila = "",
                union = "",
                area = if (initialDiv == "Dhaka") "Chattogram" else "Dhaka",
            )
        )
    }
    var dropDetail by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf(initialVehicle) }
    var roomType by remember { mutableStateOf(RoomType.FAMILY_FLAT) }
    var guestCountText by remember { mutableStateOf("2") }
    var nightsCountText by remember { mutableStateOf("1") }
    var cargoDescription by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("800") }
    var budgetText by remember {
        mutableStateOf(
            if (initialServiceCategory == ServiceCategory.ROOM) RoomType.FAMILY_FLAT.typicalFareBdt.toString()
            else initialVehicle.typicalFareBdt.toString()
        )
    }
    var scheduledNote by remember { mutableStateOf(if (isBn) "আজকের মধ্যে" else "Today") }
    var validationErrorBn by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isBn) "সারা বাংলাদেশে বুকিং করুন" else "Nationwide Booking",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        if (isBn) "৮ বিভাগ ও ৬৪ জেলার যেকোনো জায়গা থেকে গাড়ি বা রুম বুক করুন।" else "Book vehicles or rooms across all 8 divisions & 64 districts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
                }
            }

            // Service Category Toggle (Vehicle vs Room)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ServiceCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = serviceCategory == cat,
                        onClick = {
                            serviceCategory = cat
                            budgetText = if (cat == ServiceCategory.ROOM) roomType.typicalFareBdt.toString() else vehicleType.typicalFareBdt.toString()
                        },
                        label = { Text(if (isBn) cat.labelBn else cat.labelEn) },
                        modifier = Modifier.weight(1f).testTag("booking_cat_${cat.wireValue}"),
                    )
                }
            }

            BangladeshLocationCascade(
                labelPrefix = if (serviceCategory == ServiceCategory.ROOM) {
                    if (isBn) "রুমের অবস্থান · Room Location" else "Room Location"
                } else {
                    if (isBn) "পিকআপ অবস্থান · Pickup Location" else "Pickup Location"
                },
                language = language,
                dynamicLocations = dynamicLocations,
                value = pickupLoc,
                onChange = { pickupLoc = it },
            )
            OutlinedTextField(
                value = pickupDetail,
                onValueChange = { pickupDetail = it.take(160) },
                label = { Text(if (isBn) "বিস্তারিত ঠিকানা / ল্যান্ডমার্ক" else "Street / Landmark") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("booking_pickup_detail_input"),
            )

            if (serviceCategory == ServiceCategory.VEHICLE) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clickable {
                                val temp = pickupLoc
                                pickupLoc = dropLoc
                                dropLoc = temp
                            }
                            .testTag("booking_swap_route_button"),
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.SwapVert, contentDescription = stringResource(R.string.cd_swap_route), modifier = Modifier.size(18.dp))
                            Text(if (isBn) "রুট অদলবদল" else "Swap route", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                BangladeshLocationCascade(
                    labelPrefix = if (isBn) "গন্তব্য অবস্থান · Drop-off Location" else "Drop-off Location",
                    language = language,
                    dynamicLocations = dynamicLocations,
                    value = dropLoc,
                    onChange = { dropLoc = it },
                )
                OutlinedTextField(
                    value = dropDetail,
                    onValueChange = { dropDetail = it.take(160) },
                    label = { Text(if (isBn) "গন্তব্য ঠিকানা / মার্কেট" else "Drop-off address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("booking_drop_detail_input"),
                )

                Text(if (isBn) "গাড়ির ধরন" else "Vehicle Type", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VehicleType.entries.forEach { type ->
                        FilterChip(
                            selected = vehicleType == type,
                            onClick = {
                                vehicleType = type
                                budgetText = type.typicalFareBdt.toString()
                            },
                            label = { Text(if (isBn) type.labelBn else type.labelEn, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Text(if (isBn) "রুমের ধরন" else "Room Type", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoomType.entries.forEach { type ->
                        FilterChip(
                            selected = roomType == type,
                            onClick = {
                                roomType = type
                                budgetText = type.typicalFareBdt.toString()
                            },
                            label = { Text(if (isBn) type.labelBn else type.labelEn) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = guestCountText,
                        onValueChange = { guestCountText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text(if (isBn) "অতিথি সংখ্যা" else "Guests") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = nightsCountText,
                        onValueChange = { nightsCountText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text(if (isBn) "রাত / দিন সংখ্যা" else "Nights") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            OutlinedTextField(
                value = cargoDescription,
                onValueChange = { cargoDescription = it.take(200) },
                label = {
                    Text(
                        if (serviceCategory == ServiceCategory.ROOM) {
                            if (isBn) "রুমের চাহিদা / বিবরণ *" else "Room requirements *"
                        } else {
                            if (isBn) "মালের বিবরণ *" else "Cargo description *"
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("booking_cargo_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (serviceCategory == ServiceCategory.VEHICLE) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text(if (isBn) "ওজন (kg) *" else "Weight (kg) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("booking_weight_input"),
                    )
                }
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text(if (isBn) "বাজেট ভাড়া (৳) *" else "Budget (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("booking_budget_input"),
                )
            }

            OutlinedTextField(
                value = scheduledNote,
                onValueChange = { scheduledNote = it.take(100) },
                label = { Text(if (isBn) "সময় / চেক-ইন নোট" else "Schedule / Check-in note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            validationErrorBn?.let { InlineBanglaError(it) }

            Button(
                onClick = {
                    val weight = if (serviceCategory == ServiceCategory.ROOM) 1L else weightText.toLongOrNull()
                    val budget = budgetText.toLongOrNull()
                    val guests = guestCountText.toLongOrNull()?.coerceIn(1L, 50L) ?: 1L
                    val nights = nightsCountText.toLongOrNull()?.coerceIn(1L, 365L) ?: 1L
                    when {
                        pickupLoc.district.isBlank() ->
                            validationErrorBn = if (isBn) "জেলা নির্বাচন করুন।" else "Please select a district."
                        cargoDescription.trim().isEmpty() ->
                            validationErrorBn = if (isBn) "অনুগ্রহ করে বিবরণ লিখুন।" else "Please enter a description."
                        weight == null || weight !in 1L..15000L ->
                            validationErrorBn = if (isBn) "ওজন ১ থেকে ১৫,০০০ কেজির মধ্যে লিখুন।" else "Weight must be 1–15,000 kg."
                        budget == null || budget !in 100L..500000L ->
                            validationErrorBn = if (isBn) "বাজেট ভাড়া ১০০ থেকে ৫,০০,০০০ টাকার মধ্যে লিখুন।" else "Budget must be ৳100–৳500,000."
                        else -> {
                            validationErrorBn = null
                            val finalDrop = if (serviceCategory == ServiceCategory.ROOM) pickupLoc else dropLoc
                            onSubmit(
                                CreateBookingInput(
                                    serviceCategory = serviceCategory,
                                    pickupDivision = pickupLoc.division,
                                    pickupDistrict = pickupLoc.district,
                                    pickupUpazila = pickupLoc.upazila,
                                    pickupUnion = pickupLoc.union,
                                    pickupArea = pickupLoc.area.ifBlank { pickupLoc.district },
                                    pickupDetail = pickupDetail,
                                    dropDivision = finalDrop.division,
                                    dropDistrict = finalDrop.district,
                                    dropUpazila = finalDrop.upazila,
                                    dropUnion = finalDrop.union,
                                    dropArea = finalDrop.area.ifBlank { finalDrop.district },
                                    dropDetail = if (serviceCategory == ServiceCategory.ROOM) scheduledNote else dropDetail,
                                    vehicleType = vehicleType,
                                    roomType = roomType,
                                    guestCount = guests,
                                    nightsCount = nights,
                                    cargoDescription = cargoDescription,
                                    weightKg = weight,
                                    budgetBdt = budget,
                                    scheduledNote = scheduledNote,
                                )
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_booking_button"),
            ) {
                Text(
                    if (isBusy) {
                        if (isBn) "প্রকাশ হচ্ছে…" else "Posting…"
                    } else {
                        if (isBn) "বুকিং প্রকাশ করুন ও চালকদের জানান" else "Post Booking & Notify Providers"
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitOfferSheet(
    language: AppLanguage,
    booking: Booking,
    defaultDriverName: String,
    defaultVehicleLabel: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (SubmitOfferInput) -> Unit,
) {
    val isBn = language == AppLanguage.BN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var driverName by remember { mutableStateOf(defaultDriverName) }
    var vehicleLabel by remember {
        mutableStateOf(
            defaultVehicleLabel.ifBlank {
                if (booking.serviceCategoryEnum == ServiceCategory.ROOM) booking.roomTypeEnum.labelEn
                else booking.vehicleTypeEnum.labelEn
            }
        )
    }
    var amountText by remember { mutableStateOf(booking.budgetBdt.toString()) }
    var etaText by remember { mutableStateOf("25") }
    var note by remember { mutableStateOf("") }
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
            Text(if (isBn) "ভাড়া প্রস্তাব দিন" else "Submit Offer", style = MaterialTheme.typography.titleLarge)
            Text(
                "${booking.pickupDistrict.ifBlank { booking.pickupArea }} → ${booking.dropDistrict.ifBlank { booking.dropArea }} · ${formatBdt(booking.budgetBdt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            OutlinedTextField(
                value = driverName,
                onValueChange = { driverName = it.take(80) },
                label = { Text(if (isBn) "চালক / হোস্টের নাম *" else "Provider Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("offer_driver_name_input"),
            )
            OutlinedTextField(
                value = vehicleLabel,
                onValueChange = { vehicleLabel = it.take(80) },
                label = { Text(if (isBn) "গাড়ি বা রুমের বিবরণ *" else "Vehicle / Room Label *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("offer_vehicle_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text(if (isBn) "প্রস্তাবিত ভাড়া (৳) *" else "Offer Fare (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("offer_amount_input"),
                )
                OutlinedTextField(
                    value = etaText,
                    onValueChange = { etaText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text(if (isBn) "সময় (মিনিট) *" else "ETA (min) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("offer_eta_input"),
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text(if (isBn) "সংক্ষিপ্ত বার্তা (ঐচ্ছিক)" else "Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
            )

            errorBn?.let { InlineBanglaError(it) }

            Button(
                onClick = {
                    val amount = amountText.toLongOrNull()
                    val eta = etaText.toLongOrNull()
                    when {
                        driverName.trim().isEmpty() -> errorBn = if (isBn) "নাম লিখুন।" else "Enter provider name."
                        vehicleLabel.trim().isEmpty() -> errorBn = if (isBn) "বিবরণ লিখুন।" else "Enter label."
                        amount == null || amount !in 100L..500000L -> errorBn = if (isBn) "ভাড়া ১০০–৫,০০,০০০ টাকা।" else "Fare must be ৳100–৳500,000."
                        eta == null || eta !in 5L..1440L -> errorBn = if (isBn) "সময় ৫–১৪৪০ মিনিট।" else "ETA must be 5–1440 min."
                        else -> {
                            errorBn = null
                            onSubmit(
                                SubmitOfferInput(
                                    bookingId = booking.id,
                                    customerId = booking.customerId,
                                    driverName = driverName,
                                    vehicleLabel = vehicleLabel,
                                    offerAmountBdt = amount,
                                    etaMinutes = eta,
                                    note = note,
                                )
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_submit_offer_button"),
            ) {
                Text(if (isBusy) (if (isBn) "পাঠানো হচ্ছে…" else "Sending…") else (if (isBn) "প্রস্তাব পাঠান" else "Send Offer"))
            }
        }
    }
}
