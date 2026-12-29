package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val OWNER_ADMIN_EMAIL = "maruf90hossain@gmail.com"

class LoadBdRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("অনুগ্রহ করে প্রথমে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।")

    private fun <T> Flow<T>.logAndRethrow(
        uid: String,
        operationType: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun checkIsAdmin(uid: String, email: String, isEmailVerified: Boolean): Boolean {
        if (email.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified) return true
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    // region Profiles
    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "profiles/$userId"
        emitAll(
            db.collection("profiles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    suspend fun upsertProfile(
        displayName: String,
        phone: String,
        role: UserRole,
        defaultArea: String,
        homeDivision: String,
        homeDistrict: String,
        email: String,
        existingProfile: UserProfile?,
    ): Result<Unit> {
        var docPath = "profiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "অনুগ্রহ করে আপনার নাম লিখুন।" }
            val cleanPhone = phone.trim().take(24)
            val cleanArea = defaultArea.trim().take(80).ifEmpty { "Dhaka" }
            val cleanDiv = homeDivision.trim().take(80).ifEmpty { "Dhaka" }
            val cleanDist = homeDistrict.trim().take(80).ifEmpty { "Dhaka" }
            val cleanEmail = email.trim().take(120)

            val docRef = db.collection("profiles").document(uid)
            docPath = docRef.path

            if (existingProfile == null) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    put("role", role.wireValue)
                    put("defaultArea", cleanArea)
                    put("homeDivision", cleanDiv)
                    put("homeDistrict", cleanDist)
                    if (cleanPhone.isNotEmpty()) put("phone", cleanPhone)
                    if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", cleanName)
                    put("role", role.wireValue)
                    put("defaultArea", cleanArea)
                    put("homeDivision", cleanDiv)
                    put("homeDistrict", cleanDist)
                    put("phone", cleanPhone)
                    if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
    // endregion

    // region Dynamic Nationwide Locations
    fun observeLocations(userId: String): Flow<List<LocationNode>> = flow {
        val path = "locations"
        emitAll(
            db.collection("locations")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LocationNode::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.nameEn }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun addLocationNode(input: CreateLocationInput): Result<Unit> {
        var docPath = "locations"
        return try {
            requireUserId()
            val nameEn = input.nameEn.trim().take(80)
            val nameBn = input.nameBn.trim().take(80)
            val divName = input.divisionName.trim().take(80)
            val distName = input.districtName.trim().take(80)
            require(nameEn.isNotEmpty() && nameBn.isNotEmpty()) { "ইংরেজি ও বাংলা উভয় নাম লিখুন।" }
            require(divName.isNotEmpty()) { "বিভাগ নির্বাচন করুন।" }

            val docRef = db.collection("locations").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("level", input.level.wireValue)
                put("nameEn", nameEn)
                put("nameBn", nameBn)
                if (input.parentId.isNotBlank()) put("parentId", input.parentId.trim().take(128))
                put("divisionName", divName)
                put("districtName", distName)
                put("active", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLocationNode(locationId: String): Result<Unit> {
        val docPath = "locations/$locationId"
        return try {
            requireUserId()
            db.collection("locations").document(locationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedBangladeshGeography(): Result<Int> {
        return try {
            requireUserId()
            val writes = mutableListOf<Pair<String, Map<String, Any>>>()
            BangladeshGeography.divisions.forEach { div ->
                writes.add(
                    div.id to mapOf(
                        "level" to LocationLevel.DIVISION.wireValue,
                        "nameEn" to div.nameEn,
                        "nameBn" to div.nameBn,
                        "divisionName" to div.nameEn,
                        "districtName" to "",
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                div.districts.forEach { dist ->
                    writes.add(
                        dist.id to mapOf(
                            "level" to LocationLevel.DISTRICT.wireValue,
                            "nameEn" to dist.nameEn,
                            "nameBn" to dist.nameBn,
                            "parentId" to div.id,
                            "divisionName" to div.nameEn,
                            "districtName" to dist.nameEn,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (id, payload) ->
                    batch.set(db.collection("locations").document(id), payload)
                }
                batch.commit().await()
            }
            Result.success(writes.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "locations")
            Result.failure(e)
        }
    }
    // endregion

    // region Drivers / Providers
    fun observeAvailableDrivers(userId: String): Flow<List<DriverListing>> = flow {
        val path = "drivers"
        emitAll(
            db.collection("drivers")
                .whereEqualTo("available", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DriverListing::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rating }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeMyDriverListing(userId: String): Flow<DriverListing?> = flow {
        val path = "drivers/$userId"
        emitAll(
            db.collection("drivers")
                .whereEqualTo("driverId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.firstOrNull()
                        ?.toObject(DriverListing::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAllDriversForAdmin(userId: String): Flow<List<DriverListing>> = flow {
        val path = "drivers"
        emitAll(
            db.collection("drivers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DriverListing::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.completedTrips }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveDriverListing(
        input: SaveDriverInput,
        existingListing: DriverListing?,
    ): Result<Unit> {
        var docPath = "drivers/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = input.displayName.trim().take(80)
            val cleanLabel = input.vehicleLabel.trim().take(80)
            val cleanTruck = input.truckNumber.trim().take(40)
            require(cleanName.isNotEmpty()) { "চালকের / হোস্টের নাম আবশ্যক।" }
            require(cleanLabel.isNotEmpty()) { "গাড়ি বা রুমের বিবরণ লিখুন।" }
            require(cleanTruck.length >= 3) { "সঠিক নম্বর প্লেট বা ইউনিট কোড লিখুন।" }
            require(input.capacityKg in 100L..15000L) { "ধারণক্ষমতা ১০০ থেকে ১৫,০০০ কেজির মধ্যে হতে হবে।" }
            require(input.baseFareBdt in 100L..100000L) { "শুরুর ভাড়া ১০০ থেকে ১,০০,০০০ টাকার মধ্যে হতে হবে।" }

            val cleanAreas = input.serviceAreas.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(20)
            val docRef = db.collection("drivers").document(uid)
            docPath = docRef.path

            if (existingListing == null) {
                val payload = mapOf(
                    "driverId" to uid,
                    "displayName" to cleanName,
                    "vehicleLabel" to cleanLabel,
                    "truckNumber" to cleanTruck,
                    "vehicleType" to input.vehicleType.wireValue,
                    "serviceCategory" to input.serviceCategory.wireValue,
                    "baseArea" to input.baseArea.trim().take(80).ifEmpty { input.serviceDistrict },
                    "serviceDivision" to input.serviceDivision.trim().take(80).ifEmpty { "Dhaka" },
                    "serviceDistrict" to input.serviceDistrict.trim().take(80).ifEmpty { "Dhaka" },
                    "serviceAreas" to cleanAreas,
                    "nationwideService" to input.nationwideService,
                    "capacityKg" to input.capacityKg,
                    "rating" to 5.0,
                    "completedTrips" to 0L,
                    "available" to input.available,
                    "baseFareBdt" to input.baseFareBdt,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to cleanName,
                    "vehicleLabel" to cleanLabel,
                    "truckNumber" to cleanTruck,
                    "vehicleType" to input.vehicleType.wireValue,
                    "serviceCategory" to input.serviceCategory.wireValue,
                    "baseArea" to input.baseArea.trim().take(80).ifEmpty { input.serviceDistrict },
                    "serviceDivision" to input.serviceDivision.trim().take(80).ifEmpty { "Dhaka" },
                    "serviceDistrict" to input.serviceDistrict.trim().take(80).ifEmpty { "Dhaka" },
                    "serviceAreas" to cleanAreas,
                    "nationwideService" to input.nationwideService,
                    "capacityKg" to input.capacityKg,
                    "available" to input.available,
                    "baseFareBdt" to input.baseFareBdt,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleDriverAvailability(available: Boolean): Result<Unit> {
        var docPath = "drivers/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("drivers").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
    // endregion

    // region Bookings
    fun observeCustomerBookings(userId: String): Flow<List<Booking>> = flow {
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("customerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Booking::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeOpenBookings(userId: String): Flow<List<Booking>> = flow {
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("status", BookingStatus.OPEN.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Booking::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeDriverAssignedBookings(userId: String): Flow<List<Booking>> = flow {
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("assignedDriverId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Booking::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAllBookingsForAdmin(userId: String): Flow<List<Booking>> = flow {
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Booking::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun createBooking(
        customerName: String,
        input: CreateBookingInput,
        availableDriversSnapshot: List<DriverListing>,
    ): Result<Int> {
        var docPath = "bookings"
        return try {
            val uid = requireUserId()
            val cleanCustomerName = customerName.trim().take(80).ifEmpty { "Bahon Customer" }
            val cleanPickupArea = input.pickupArea.trim().take(80).ifEmpty { input.pickupDistrict }
            val cleanDropArea = input.dropArea.trim().take(80).ifEmpty { input.dropDistrict }
            val cleanCargo = input.cargoDescription.trim().take(200)
            require(input.pickupDistrict.isNotBlank()) { "জেলা নির্বাচন করুন।" }
            require(cleanCargo.isNotEmpty()) { "প্রয়োজনের বিবরণ লিখুন।" }
            require(input.weightKg in 1L..15000L) { "ওজন ১ থেকে ১৫,০০০ কেজির মধ্যে হতে হবে।" }
            require(input.budgetBdt in 100L..500000L) { "বাজেট ভাড়া ১০০ থেকে ৫,০০,০০০ টাকার মধ্যে হতে হবে।" }

            val docRef = db.collection("bookings").document()
            docPath = docRef.path
            val cleanNote = input.scheduledNote.trim().take(100)
            val payload = buildMap<String, Any> {
                put("customerId", uid)
                put("customerName", cleanCustomerName)
                put("serviceCategory", input.serviceCategory.wireValue)
                put("pickupDivision", input.pickupDivision.trim().take(80))
                put("pickupDistrict", input.pickupDistrict.trim().take(80))
                if (input.pickupUpazila.isNotBlank()) put("pickupUpazila", input.pickupUpazila.trim().take(80))
                if (input.pickupUnion.isNotBlank()) put("pickupUnion", input.pickupUnion.trim().take(80))
                put("pickupArea", cleanPickupArea)
                put("pickupDetail", input.pickupDetail.trim().take(160))
                put("dropDivision", input.dropDivision.trim().take(80))
                put("dropDistrict", input.dropDistrict.trim().take(80))
                if (input.dropUpazila.isNotBlank()) put("dropUpazila", input.dropUpazila.trim().take(80))
                if (input.dropUnion.isNotBlank()) put("dropUnion", input.dropUnion.trim().take(80))
                put("dropArea", cleanDropArea)
                put("dropDetail", input.dropDetail.trim().take(160))
                put("vehicleType", input.vehicleType.wireValue)
                if (input.serviceCategory == ServiceCategory.ROOM) {
                    put("roomType", input.roomType.wireValue)
                    put("guestCount", input.guestCount.coerceIn(1L, 50L))
                    put("nightsCount", input.nightsCount.coerceIn(1L, 365L))
                }
                put("cargoDescription", cleanCargo)
                put("weightKg", input.weightKg)
                put("budgetBdt", input.budgetBdt)
                put("status", BookingStatus.OPEN.wireValue)
                if (cleanNote.isNotEmpty()) put("scheduledNote", cleanNote)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            // Match relevant available drivers/hosts by location, service category, and availability
            val matchingProviders = availableDriversSnapshot.filter { driver ->
                driver.available &&
                    driver.driverId != uid &&
                    (driver.serviceScopeEnum == ProviderServiceScope.BOTH ||
                        driver.serviceCategory == input.serviceCategory.wireValue) &&
                    (driver.nationwideService ||
                        driver.serviceDistrict.equals(input.pickupDistrict, ignoreCase = true) ||
                        driver.serviceAreas.any { area ->
                            area.equals(input.pickupDistrict, ignoreCase = true) ||
                                area.equals(input.pickupArea, ignoreCase = true)
                        } ||
                        driver.baseArea.equals(input.pickupArea, ignoreCase = true))
            }.take(25)

            val batch = db.batch()
            batch.set(docRef, payload)
            val svcEn = if (input.serviceCategory == ServiceCategory.ROOM) "room booking" else "vehicle load"
            val svcBn = if (input.serviceCategory == ServiceCategory.ROOM) "রুম বুকিং" else "গাড়ির লোড"
            val distBn = BangladeshGeography.labelForDistrict(input.pickupDistrict, true)
            matchingProviders.forEach { driver ->
                val notifRef = db.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to driver.driverId,
                        "senderId" to uid,
                        "bookingId" to docRef.id,
                        "titleEn" to "New $svcEn in ${input.pickupDistrict}",
                        "titleBn" to "$distBn-এ নতুন $svcBn",
                        "bodyEn" to "Budget ৳${input.budgetBdt} · $cleanPickupArea → $cleanDropArea",
                        "bodyBn" to "বাজেট ৳${input.budgetBdt} · $cleanPickupArea → $cleanDropArea",
                        "serviceCategory" to input.serviceCategory.wireValue,
                        "districtName" to input.pickupDistrict.take(80),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(matchingProviders.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceBookingStatus(bookingId: String, nextStatus: BookingStatus): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank()) { "বুকিং আইডি পাওয়া যায়নি।" }
            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "status" to nextStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOpenBooking(bookingId: String): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank()) { "বুকিং আইডি পাওয়া যায়নি।" }
            db.collection("bookings").document(bookingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
    // endregion

    // region Booking Offers
    fun observeCustomerOffers(userId: String): Flow<List<BookingOffer>> = flow {
        val path = "booking_offers"
        emitAll(
            db.collection("booking_offers")
                .whereEqualTo("customerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BookingOffer::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.offerAmountBdt }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeDriverOffers(userId: String): Flow<List<BookingOffer>> = flow {
        val path = "booking_offers"
        emitAll(
            db.collection("booking_offers")
                .whereEqualTo("driverId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BookingOffer::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun submitOffer(input: SubmitOfferInput): Result<Unit> {
        var docPath = "booking_offers"
        return try {
            val uid = requireUserId()
            require(input.bookingId.isNotBlank()) { "বুকিং পাওয়া যায়নি।" }
            require(input.customerId != uid) { "নিজের বুকিংয়ে অফার দেওয়া যাবে না।" }
            require(input.offerAmountBdt in 100L..500000L) { "ভাড়ার প্রস্তাব ১০০ থেকে ৫,০০,০০০ টাকার মধ্যে হতে হবে।" }
            require(input.etaMinutes in 5L..1440L) { "পৌঁছানোর সময় ৫ থেকে ১৪৪০ মিনিটের মধ্যে হতে হবে।" }

            val docRef = db.collection("booking_offers").document()
            docPath = docRef.path
            val cleanNote = input.note.trim().take(200)
            val payload = buildMap<String, Any> {
                put("bookingId", input.bookingId)
                put("customerId", input.customerId)
                put("driverId", uid)
                put("driverName", input.driverName.trim().take(80).ifEmpty { "Bahon Driver" })
                put("vehicleLabel", input.vehicleLabel.trim().take(80).ifEmpty { "Cargo Vehicle" })
                put("offerAmountBdt", input.offerAmountBdt)
                put("etaMinutes", input.etaMinutes)
                if (cleanNote.isNotEmpty()) put("note", cleanNote)
                put("status", OfferStatus.PENDING.wireValue)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOfferStatus(offerId: String, nextStatus: OfferStatus): Result<Unit> {
        val docPath = "booking_offers/$offerId"
        return try {
            requireUserId()
            require(offerId.isNotBlank()) { "অফার আইডি পাওয়া যায়নি।" }
            db.collection("booking_offers").document(offerId)
                .update(
                    mapOf(
                        "status" to nextStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acceptOfferAtomically(
        booking: Booking,
        acceptedOffer: BookingOffer,
        competingOffers: List<BookingOffer>,
    ): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            check(booking.customerId == uid) { "শুধুমাত্র বুকিংদাতা অফার গ্রহণ করতে পারবেন।" }
            require(booking.statusEnum == BookingStatus.OPEN) { "এই বুকিংটি এখন আর ওপেন নেই।" }
            require(acceptedOffer.statusEnum == OfferStatus.PENDING) { "এই অফারটি আর গ্রহণযোগ্য নয়।" }

            val batch = db.batch()
            val bookingRef = db.collection("bookings").document(booking.id)
            batch.update(
                bookingRef,
                mapOf(
                    "status" to BookingStatus.ASSIGNED.wireValue,
                    "assignedDriverId" to acceptedOffer.driverId,
                    "assignedDriverName" to acceptedOffer.driverName.take(80),
                    "agreedFareBdt" to acceptedOffer.offerAmountBdt,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("booking_offers").document(acceptedOffer.id),
                mapOf(
                    "status" to OfferStatus.ACCEPTED.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            competingOffers
                .filter { it.id != acceptedOffer.id && it.statusEnum == OfferStatus.PENDING }
                .forEach { other ->
                    batch.update(
                        db.collection("booking_offers").document(other.id),
                        mapOf(
                            "status" to OfferStatus.REJECTED.wireValue,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            val txRef = db.collection("transactions").document()
            val routeSummary = "${booking.pickupDistrict.ifBlank { booking.pickupArea }} → ${booking.dropDistrict.ifBlank { booking.dropArea }}".take(140)
            batch.set(
                txRef,
                mapOf(
                    "bookingId" to booking.id,
                    "customerId" to uid,
                    "driverId" to acceptedOffer.driverId,
                    "amountBdt" to acceptedOffer.offerAmountBdt,
                    "paymentStage" to PaymentStage.FULL.wireValue,
                    "paymentMethod" to PaymentMethod.CASH_ON_DELIVERY.wireValue,
                    "status" to TransactionStatus.PENDING.wireValue,
                    "verified" to false,
                    "routeSummary" to routeSummary,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
    // endregion

    // region Transactions & Admin Verification
    fun observeCustomerTransactions(userId: String): Flow<List<CargoTransaction>> = flow {
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("customerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CargoTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeDriverTransactions(userId: String): Flow<List<CargoTransaction>> = flow {
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("driverId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CargoTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAllTransactionsForAdmin(userId: String): Flow<List<CargoTransaction>> = flow {
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CargoTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun recordPaymentEntry(input: RecordPaymentInput): Result<Unit> {
        var docPath = "transactions"
        return try {
            val uid = requireUserId()
            val booking = input.booking
            require(booking.assignedDriverId.isNotBlank()) { "আগে একজন চালক/হোস্ট নির্ধারণ করুন।" }
            require(input.amountBdt in 100L..500000L) { "টাকার পরিমাণ ১০০ থেকে ৫,০০,০০০ হতে হবে।" }

            val txRef = db.collection("transactions").document()
            docPath = txRef.path
            val routeSummary = "${booking.pickupDistrict.ifBlank { booking.pickupArea }} → ${booking.dropDistrict.ifBlank { booking.dropArea }}".take(140)
            val cleanRef = input.referenceCode.trim().take(64)
            val cleanNotes = input.notes.trim().take(200)
            val payload = buildMap<String, Any> {
                put("bookingId", booking.id)
                put("customerId", booking.customerId)
                put("driverId", booking.assignedDriverId)
                put("amountBdt", input.amountBdt)
                put("paymentStage", input.paymentStage.wireValue)
                put("paymentMethod", input.paymentMethod.wireValue)
                if (cleanRef.isNotEmpty()) put("referenceCode", cleanRef)
                put("status", if (input.markPaid) TransactionStatus.PAID.wireValue else TransactionStatus.PENDING.wireValue)
                put("verified", false)
                put("routeSummary", routeSummary)
                if (cleanNotes.isNotEmpty()) put("notes", cleanNotes)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.set(txRef, payload)
            val bookingRef = db.collection("bookings").document(booking.id)
            if (input.markPaid && (input.paymentStage == PaymentStage.ADVANCE || input.paymentStage == PaymentStage.FULL || input.paymentStage == PaymentStage.REMAINING)) {
                val updatedAdvance = (booking.advancePaidBdt + input.amountBdt).coerceAtMost(booking.effectiveFareBdt)
                batch.update(
                    bookingRef,
                    mapOf(
                        "advancePaidBdt" to updatedAdvance,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else if (input.paymentStage == PaymentStage.DRIVER_PAYOUT && input.markPaid) {
                val updatedPayout = (booking.driverPayoutBdt + input.amountBdt).coerceAtMost(500000L)
                batch.update(
                    bookingRef,
                    mapOf(
                        "driverPayoutBdt" to updatedPayout,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            // Keep unused variable check happy
            check(uid.isNotBlank())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun settleTransaction(
        txId: String,
        paymentMethod: PaymentMethod,
        paymentStage: PaymentStage,
        referenceCode: String,
        markPaid: Boolean,
        notes: String = "",
    ): Result<Unit> {
        val path = "transactions/$txId"
        return try {
            requireUserId()
            require(txId.isNotBlank()) { "লেনদেন আইডি পাওয়া যায়নি।" }
            val cleanRef = referenceCode.trim().take(64)
            val cleanNotes = notes.trim().take(200)
            val payload = buildMap<String, Any> {
                put("paymentMethod", paymentMethod.wireValue)
                put("paymentStage", paymentStage.wireValue)
                put("status", if (markPaid) TransactionStatus.PAID.wireValue else TransactionStatus.PENDING.wireValue)
                if (cleanRef.isNotEmpty()) put("referenceCode", cleanRef)
                if (cleanNotes.isNotEmpty()) put("notes", cleanNotes)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("transactions").document(txId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyTransactionAsAdmin(
        txId: String,
        verified: Boolean,
        notes: String = "",
    ): Result<Unit> {
        val path = "transactions/$txId"
        return try {
            val adminUid = requireUserId()
            val payload = buildMap<String, Any> {
                put("verified", verified)
                put("verifiedBy", adminUid)
                put("verifiedAt", FieldValue.serverTimestamp())
                if (notes.isNotBlank()) put("notes", notes.trim().take(200))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("transactions").document(txId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
    // endregion

    // region Notifications
    fun observeNotifications(userId: String): Flow<List<BookingNotification>> = flow {
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BookingNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
    // endregion
}
