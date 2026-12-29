package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val label: String) {
    BN("bn", "বাংলা"),
    EN("en", "EN"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val messageBn: String, val detail: String = "") : UiState<Nothing>
}

data class CorridorHub(
    val id: String,
    val labelEn: String,
    val labelBn: String,
)

// Quick-access highlight hubs (not a geographic restriction — all 8 divisions & 64 districts are enabled)
val BangladeshCorridorHubs: List<CorridorHub> = listOf(
    CorridorHub("Dhaka", "Dhaka", "ঢাকা"),
    CorridorHub("Narayanganj", "Narayanganj", "নারায়ণগঞ্জ"),
    CorridorHub("Chattogram", "Chattogram", "চট্টগ্রাম"),
    CorridorHub("Sylhet", "Sylhet", "সিলেট"),
    CorridorHub("Rajshahi", "Rajshahi", "রাজশাহী"),
    CorridorHub("Khulna", "Khulna", "খুলনা"),
    CorridorHub("Barishal", "Barishal", "বরিশাল"),
    CorridorHub("Rangpur", "Rangpur", "রংপুর"),
    CorridorHub("Mymensingh", "Mymensingh", "ময়মনসিংহ"),
)

enum class UserRole(val wireValue: String, val labelEn: String, val labelBn: String) {
    CUSTOMER("customer", "Customer", "গ্রাহক"),
    DRIVER("driver", "Driver / Host", "চালক / হোস্ট");

    companion object {
        fun fromWire(raw: String?): UserRole =
            entries.firstOrNull { it.wireValue == raw } ?: CUSTOMER
    }
}

enum class ServiceCategory(val wireValue: String, val labelEn: String, val labelBn: String) {
    VEHICLE("vehicle", "Vehicle Rental", "গাড়ি ভাড়া"),
    ROOM("room", "Room Rental", "রুম ভাড়া");

    companion object {
        fun fromWire(raw: String?): ServiceCategory =
            entries.firstOrNull { it.wireValue == raw } ?: VEHICLE
    }
}

enum class ProviderServiceScope(val wireValue: String, val labelEn: String, val labelBn: String) {
    VEHICLE("vehicle", "Vehicle Only", "শুধু গাড়ি"),
    ROOM("room", "Room Only", "শুধু রুম"),
    BOTH("both", "Vehicle & Room", "গাড়ি ও রুম");

    companion object {
        fun fromWire(raw: String?): ProviderServiceScope =
            entries.firstOrNull { it.wireValue == raw } ?: VEHICLE
    }
}

enum class VehicleType(
    val wireValue: String,
    val labelEn: String,
    val labelBn: String,
    val capacityRange: String,
    val typicalFareBdt: Int,
) {
    VAN("van", "Cargo Van", "কার্গো ভ্যান", "300–800 kg", 900),
    PICKUP("pickup", "Pickup", "পিকআপ", "1–1.5 ton", 1500),
    MINI_TRUCK("mini_truck", "Mini-Truck", "মিনি ট্রাক", "2–3 ton", 2400);

    companion object {
        fun fromWire(raw: String?): VehicleType =
            entries.firstOrNull { it.wireValue == raw } ?: PICKUP
    }
}

enum class RoomType(
    val wireValue: String,
    val labelEn: String,
    val labelBn: String,
    val typicalFareBdt: Int,
) {
    SINGLE_ROOM("single_room", "Single Room", "সিঙ্গেল রুম", 1200),
    FAMILY_FLAT("family_flat", "Family Flat", "ফ্যামিলি ফ্ল্যাট", 3200),
    HOTEL_ROOM("hotel_room", "Hotel Room", "হোটেল রুম", 2200),
    MESS_SEAT("mess_seat", "Mess / Shared", "মেস / শেয়ার্ড", 700),
    GUEST_HOUSE("guest_house", "Guest House", "গেস্ট হাউস", 2800);

    companion object {
        fun fromWire(raw: String?): RoomType =
            entries.firstOrNull { it.wireValue == raw } ?: FAMILY_FLAT
    }
}

enum class BookingStatus(val wireValue: String, val labelEn: String, val labelBn: String) {
    OPEN("open", "Open", "ওপেন"),
    ASSIGNED("assigned", "Assigned", "নির্ধারিত"),
    IN_TRANSIT("in_transit", "Active / Transit", "চলমান / যাত্রাপথে"),
    COMPLETED("completed", "Completed", "সম্পন্ন"),
    CANCELLED("cancelled", "Cancelled", "বাতিল");

    companion object {
        fun fromWire(raw: String?): BookingStatus =
            entries.firstOrNull { it.wireValue == raw } ?: OPEN
    }
}

enum class OfferStatus(val wireValue: String, val labelEn: String, val labelBn: String) {
    PENDING("pending", "Pending", "অপেক্ষমান"),
    ACCEPTED("accepted", "Accepted", "গৃহীত"),
    REJECTED("rejected", "Rejected", "প্রত্যাখ্যাত"),
    WITHDRAWN("withdrawn", "Withdrawn", "প্রত্যাহৃত");

    companion object {
        fun fromWire(raw: String?): OfferStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class PaymentMethod(val wireValue: String, val labelEn: String, val labelBn: String) {
    CASH_ON_DELIVERY("cash_on_delivery", "Cash", "নগদ / ক্যাশ"),
    BKASH_REFERENCE("bkash_reference", "bKash Ref", "বিকাশ রেফারেন্স"),
    NAGAD_REFERENCE("nagad_reference", "Nagad Ref", "নগদ রেফারেন্স");

    companion object {
        fun fromWire(raw: String?): PaymentMethod =
            entries.firstOrNull { it.wireValue == raw } ?: CASH_ON_DELIVERY
    }
}

enum class PaymentStage(val wireValue: String, val labelEn: String, val labelBn: String) {
    ADVANCE("advance", "Advance", "অগ্রিম পেমেন্ট"),
    REMAINING("remaining", "Remaining Balance", "বাকি টাকা"),
    FULL("full", "Full Fare", "সম্পূর্ণ ভাড়া"),
    DRIVER_PAYOUT("driver_payout", "Driver Payout", "চালকের পেমেন্ট");

    companion object {
        fun fromWire(raw: String?): PaymentStage =
            entries.firstOrNull { it.wireValue == raw } ?: FULL
    }
}

enum class TransactionStatus(val wireValue: String, val labelEn: String, val labelBn: String) {
    PENDING("pending", "Pending", "বকেয়া"),
    PAID("paid", "Paid", "পরিশোধিত");

    companion object {
        fun fromWire(raw: String?): TransactionStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val phone: String = "",
    val role: String = UserRole.CUSTOMER.wireValue,
    val defaultArea: String = "Dhaka",
    val homeDivision: String = "Dhaka",
    val homeDistrict: String = "Dhaka",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: UserRole get() = UserRole.fromWire(role)
}

@Keep
@IgnoreExtraProperties
data class DriverListing(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val displayName: String = "",
    val vehicleLabel: String = "",
    val truckNumber: String = "",
    val vehicleType: String = VehicleType.PICKUP.wireValue,
    val serviceCategory: String = ProviderServiceScope.VEHICLE.wireValue,
    val baseArea: String = "Dhaka",
    val serviceDivision: String = "Dhaka",
    val serviceDistrict: String = "Dhaka",
    val serviceAreas: List<String> = emptyList(),
    val nationwideService: Boolean = false,
    val capacityKg: Long = 1000L,
    val rating: Double = 5.0,
    val completedTrips: Long = 0L,
    val available: Boolean = true,
    val baseFareBdt: Long = 1500L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val vehicleTypeEnum: VehicleType get() = VehicleType.fromWire(vehicleType)
    val serviceScopeEnum: ProviderServiceScope get() = ProviderServiceScope.fromWire(serviceCategory)
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val assignedDriverId: String = "",
    val assignedDriverName: String = "",
    val serviceCategory: String = ServiceCategory.VEHICLE.wireValue,
    val pickupDivision: String = "Dhaka",
    val pickupDistrict: String = "Dhaka",
    val pickupUpazila: String = "",
    val pickupUnion: String = "",
    val pickupArea: String = "Dhaka",
    val pickupDetail: String = "",
    val dropDivision: String = "Dhaka",
    val dropDistrict: String = "Dhaka",
    val dropUpazila: String = "",
    val dropUnion: String = "",
    val dropArea: String = "Dhaka",
    val dropDetail: String = "",
    val vehicleType: String = VehicleType.PICKUP.wireValue,
    val roomType: String = RoomType.FAMILY_FLAT.wireValue,
    val guestCount: Long = 2L,
    val nightsCount: Long = 1L,
    val cargoDescription: String = "",
    val weightKg: Long = 500L,
    val budgetBdt: Long = 1500L,
    val agreedFareBdt: Long = 0L,
    val advancePaidBdt: Long = 0L,
    val driverPayoutBdt: Long = 0L,
    val status: String = BookingStatus.OPEN.wireValue,
    val scheduledNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val serviceCategoryEnum: ServiceCategory get() = ServiceCategory.fromWire(serviceCategory)
    val vehicleTypeEnum: VehicleType get() = VehicleType.fromWire(vehicleType)
    val roomTypeEnum: RoomType get() = RoomType.fromWire(roomType)
    val statusEnum: BookingStatus get() = BookingStatus.fromWire(status)
    val effectiveFareBdt: Long get() = if (agreedFareBdt > 0L) agreedFareBdt else budgetBdt
    val remainingBalanceBdt: Long get() = (effectiveFareBdt - advancePaidBdt).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class BookingOffer(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val vehicleLabel: String = "",
    val offerAmountBdt: Long = 1500L,
    val etaMinutes: Long = 20L,
    val note: String = "",
    val status: String = OfferStatus.PENDING.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: OfferStatus get() = OfferStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class CargoTransaction(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val driverId: String = "",
    val amountBdt: Long = 0L,
    val paymentStage: String = PaymentStage.FULL.wireValue,
    val paymentMethod: String = PaymentMethod.CASH_ON_DELIVERY.wireValue,
    val referenceCode: String = "",
    val status: String = TransactionStatus.PENDING.wireValue,
    val verified: Boolean = false,
    val verifiedBy: String = "",
    @ServerTimestamp val verifiedAt: Timestamp? = null,
    val routeSummary: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromWire(paymentMethod)
    val paymentStageEnum: PaymentStage get() = PaymentStage.fromWire(paymentStage)
    val statusEnum: TransactionStatus get() = TransactionStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class BookingNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val bookingId: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val bodyEn: String = "",
    val bodyBn: String = "",
    val serviceCategory: String = ServiceCategory.VEHICLE.wireValue,
    val districtName: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val serviceCategoryEnum: ServiceCategory get() = ServiceCategory.fromWire(serviceCategory)
}

data class CreateBookingInput(
    val serviceCategory: ServiceCategory,
    val pickupDivision: String,
    val pickupDistrict: String,
    val pickupUpazila: String,
    val pickupUnion: String,
    val pickupArea: String,
    val pickupDetail: String,
    val dropDivision: String,
    val dropDistrict: String,
    val dropUpazila: String,
    val dropUnion: String,
    val dropArea: String,
    val dropDetail: String,
    val vehicleType: VehicleType,
    val roomType: RoomType,
    val guestCount: Long,
    val nightsCount: Long,
    val cargoDescription: String,
    val weightKg: Long,
    val budgetBdt: Long,
    val scheduledNote: String,
)

data class SaveDriverInput(
    val displayName: String,
    val vehicleLabel: String,
    val truckNumber: String,
    val vehicleType: VehicleType,
    val serviceCategory: ProviderServiceScope,
    val baseArea: String,
    val serviceDivision: String,
    val serviceDistrict: String,
    val serviceAreas: List<String>,
    val nationwideService: Boolean,
    val capacityKg: Long,
    val baseFareBdt: Long,
    val available: Boolean,
)

data class SubmitOfferInput(
    val bookingId: String,
    val customerId: String,
    val driverName: String,
    val vehicleLabel: String,
    val offerAmountBdt: Long,
    val etaMinutes: Long,
    val note: String,
)

data class CreateLocationInput(
    val level: LocationLevel,
    val nameEn: String,
    val nameBn: String,
    val parentId: String,
    val divisionName: String,
    val districtName: String,
)

data class RecordPaymentInput(
    val booking: Booking,
    val amountBdt: Long,
    val paymentStage: PaymentStage,
    val paymentMethod: PaymentMethod,
    val referenceCode: String,
    val markPaid: Boolean,
    val notes: String,
)
