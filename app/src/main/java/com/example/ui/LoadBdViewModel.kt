package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.Booking
import com.example.data.BookingNotification
import com.example.data.BookingOffer
import com.example.data.BookingStatus
import com.example.data.CargoTransaction
import com.example.data.CreateBookingInput
import com.example.data.CreateLocationInput
import com.example.data.DriverListing
import com.example.data.LoadBdRepository
import com.example.data.LocationNode
import com.example.data.OfferStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStage
import com.example.data.RecordPaymentInput
import com.example.data.SaveDriverInput
import com.example.data.ServiceCategory
import com.example.data.SubmitOfferInput
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VehicleType
import com.example.data.toBanglaErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LoadBdTab { HOME, TRIPS, DRIVERS, LEDGER, ADMIN }

class LoadBdViewModel(
    private val repository: LoadBdRepository,
    val currentUserId: String,
    val authDisplayName: String,
    val authEmail: String,
    val authEmailVerified: Boolean,
) : ViewModel() {

    private val _language = MutableStateFlow(AppLanguage.BN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _selectedTab = MutableStateFlow(LoadBdTab.HOME)
    val selectedTab: StateFlow<LoadBdTab> = _selectedTab.asStateFlow()

    private val _selectedServiceCategory = MutableStateFlow(ServiceCategory.VEHICLE)
    val selectedServiceCategory: StateFlow<ServiceCategory> = _selectedServiceCategory.asStateFlow()

    private val _selectedVehicle = MutableStateFlow(VehicleType.PICKUP)
    val selectedVehicle: StateFlow<VehicleType> = _selectedVehicle.asStateFlow()

    private val _selectedHub = MutableStateFlow("Dhaka")
    val selectedHub: StateFlow<String> = _selectedHub.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessageBn: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow("observeProfile")

    val locationsState: StateFlow<UiState<List<LocationNode>>> =
        repository.observeLocations(currentUserId).toUiStateFlow("observeLocations")

    val availableDriversState: StateFlow<UiState<List<DriverListing>>> =
        repository.observeAvailableDrivers(currentUserId).toUiStateFlow("observeAvailableDrivers")

    val myDriverListingState: StateFlow<UiState<DriverListing?>> =
        repository.observeMyDriverListing(currentUserId).toUiStateFlow("observeMyDriverListing")

    val customerBookingsState: StateFlow<UiState<List<Booking>>> =
        repository.observeCustomerBookings(currentUserId).toUiStateFlow("observeCustomerBookings")

    val openBookingsState: StateFlow<UiState<List<Booking>>> =
        repository.observeOpenBookings(currentUserId).toUiStateFlow("observeOpenBookings")

    val driverAssignedBookingsState: StateFlow<UiState<List<Booking>>> =
        repository.observeDriverAssignedBookings(currentUserId).toUiStateFlow("observeDriverAssignedBookings")

    val customerOffersState: StateFlow<UiState<List<BookingOffer>>> =
        repository.observeCustomerOffers(currentUserId).toUiStateFlow("observeCustomerOffers")

    val driverOffersState: StateFlow<UiState<List<BookingOffer>>> =
        repository.observeDriverOffers(currentUserId).toUiStateFlow("observeDriverOffers")

    val customerTransactionsState: StateFlow<UiState<List<CargoTransaction>>> =
        repository.observeCustomerTransactions(currentUserId).toUiStateFlow("observeCustomerTransactions")

    val driverTransactionsState: StateFlow<UiState<List<CargoTransaction>>> =
        repository.observeDriverTransactions(currentUserId).toUiStateFlow("observeDriverTransactions")

    val notificationsState: StateFlow<UiState<List<BookingNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow("observeNotifications")

    private val _adminBookingsState = MutableStateFlow<UiState<List<Booking>>>(UiState.Loading)
    val adminBookingsState: StateFlow<UiState<List<Booking>>> = _adminBookingsState.asStateFlow()

    private val _adminDriversState = MutableStateFlow<UiState<List<DriverListing>>>(UiState.Loading)
    val adminDriversState: StateFlow<UiState<List<DriverListing>>> = _adminDriversState.asStateFlow()

    private val _adminTransactionsState = MutableStateFlow<UiState<List<CargoTransaction>>>(UiState.Loading)
    val adminTransactionsState: StateFlow<UiState<List<CargoTransaction>>> = _adminTransactionsState.asStateFlow()

    init {
        viewModelScope.launch {
            val adminFlag = repository.checkIsAdmin(currentUserId, authEmail, authEmailVerified)
            _isAdmin.value = adminFlag
            if (adminFlag) {
                launch {
                    repository.observeAllBookingsForAdmin(currentUserId).toUiStateFlow("adminBookings")
                        .collect { _adminBookingsState.value = it }
                }
                launch {
                    repository.observeAllDriversForAdmin(currentUserId).toUiStateFlow("adminDrivers")
                        .collect { _adminDriversState.value = it }
                }
                launch {
                    repository.observeAllTransactionsForAdmin(currentUserId).toUiStateFlow("adminTxs")
                        .collect { _adminTransactionsState.value = it }
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(streamName: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream failed: $streamName", rootError)
                emit(UiState.Error(rootError.toBanglaErrorMessage(), rootError.message.orEmpty()))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
    }

    fun selectTab(tab: LoadBdTab) {
        _selectedTab.value = tab
    }

    fun selectServiceCategory(category: ServiceCategory) {
        _selectedServiceCategory.value = category
    }

    fun selectVehicle(vehicle: VehicleType) {
        _selectedVehicle.value = vehicle
    }

    fun selectHub(hubId: String) {
        _selectedHub.value = hubId
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    private fun msg(bn: String, en: String): String =
        if (_language.value == AppLanguage.BN) bn else en

    fun saveProfile(
        displayName: String,
        phone: String,
        role: UserRole,
        defaultArea: String,
        homeDivision: String,
        homeDistrict: String,
        existingProfile: UserProfile?,
        onDone: (Boolean) -> Unit = {},
    ) {
        runAction(
            successMessage = msg("প্রোফাইল সফলভাবে সংরক্ষিত হয়েছে।", "Profile saved successfully."),
            onDone = onDone,
        ) {
            repository.upsertProfile(
                displayName = displayName,
                phone = phone,
                role = role,
                defaultArea = defaultArea,
                homeDivision = homeDivision,
                homeDistrict = homeDistrict,
                email = authEmail,
                existingProfile = existingProfile,
            )
        }
    }

    fun switchRoleQuickly(newRole: UserRole, existingProfile: UserProfile?) {
        val currentName = existingProfile?.displayName?.ifBlank { authDisplayName } ?: authDisplayName.ifBlank { "Bahon User" }
        saveProfile(
            displayName = currentName,
            phone = existingProfile?.phone.orEmpty(),
            role = newRole,
            defaultArea = existingProfile?.defaultArea ?: _selectedHub.value,
            homeDivision = existingProfile?.homeDivision ?: "Dhaka",
            homeDistrict = existingProfile?.homeDistrict ?: "Dhaka",
            existingProfile = existingProfile,
        )
    }

    fun createBooking(
        input: CreateBookingInput,
        customerName: String,
        onDone: (Boolean) -> Unit = {},
    ) {
        val drivers = (availableDriversState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createBooking(
                customerName = customerName,
                input = input,
                availableDriversSnapshot = drivers,
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { notifiedCount ->
                    _actionMessage.value = msg(
                        "বুকিং প্রকাশিত হয়েছে! $notifiedCount জন উপলব্ধ চালক/হোস্টকে নোটিফিকেশন পাঠানো হয়েছে।",
                        "Booking posted! Notified $notifiedCount matching available drivers/hosts."
                    )
                    _selectedTab.value = LoadBdTab.TRIPS
                    onDone(true)
                },
                onFailure = { error ->
                    _actionMessage.value = error.toBanglaErrorMessage()
                    onDone(false)
                },
            )
        }
    }

    fun saveDriverListing(
        input: SaveDriverInput,
        existingListing: DriverListing?,
        onDone: (Boolean) -> Unit = {},
    ) {
        runAction(
            successMessage = msg("সেবা ও এলাকার তথ্য সংরক্ষিত হয়েছে।", "Service & coverage details saved."),
            onDone = onDone,
        ) {
            repository.saveDriverListing(input = input, existingListing = existingListing)
        }
    }

    fun toggleDriverAvailability(available: Boolean) {
        runAction(
            successMessage = if (available) {
                msg("আপনি এখন নতুন বুকিংয়ের জন্য প্রস্তুত (Online)।", "You are now Online for bookings.")
            } else {
                msg("আপনাকে সাময়িকভাবে অফলাইন দেখানো হচ্ছে।", "You are now Offline.")
            },
        ) {
            repository.toggleDriverAvailability(available)
        }
    }

    fun submitOffer(
        input: SubmitOfferInput,
        onDone: (Boolean) -> Unit = {},
    ) {
        runAction(
            successMessage = msg("আপনার ভাড়া প্রস্তাব পাঠানো হয়েছে।", "Offer sent successfully."),
            onDone = onDone,
        ) {
            repository.submitOffer(input)
        }
    }

    fun acceptOffer(
        booking: Booking,
        acceptedOffer: BookingOffer,
        competingOffers: List<BookingOffer>,
        onDone: (Boolean) -> Unit = {},
    ) {
        runAction(
            successMessage = msg(
                "অফার গৃহীত! চালক নির্ধারিত ও লেনদেন তৈরি হয়েছে।",
                "Offer accepted! Provider assigned and ledger record created."
            ),
            onDone = onDone,
        ) {
            repository.acceptOfferAtomically(booking, acceptedOffer, competingOffers)
        }
    }

    fun rejectOffer(offerId: String) {
        runAction(msg("অফারটি প্রত্যাখ্যান করা হয়েছে।", "Offer rejected.")) {
            repository.updateOfferStatus(offerId, OfferStatus.REJECTED)
        }
    }

    fun withdrawOffer(offerId: String) {
        runAction(msg("আপনার প্রস্তাব প্রত্যাহার করা হয়েছে।", "Offer withdrawn.")) {
            repository.updateOfferStatus(offerId, OfferStatus.WITHDRAWN)
        }
    }

    fun advanceBookingStatus(bookingId: String, nextStatus: BookingStatus, onDone: (Boolean) -> Unit = {}) {
        val message = when (nextStatus) {
            BookingStatus.IN_TRANSIT -> msg("বুকিং চলমান/যাত্রাপথে হিসেবে চিহ্নিত হয়েছে।", "Marked active / in transit.")
            BookingStatus.COMPLETED -> msg("বুকিং সফলভাবে সম্পন্ন হয়েছে!", "Booking completed!")
            BookingStatus.CANCELLED -> msg("বুকিং বাতিল করা হয়েছে।", "Booking cancelled.")
            else -> msg("অবস্থা আপডেট হয়েছে।", "Status updated.")
        }
        runAction(message, onDone = onDone) {
            repository.advanceBookingStatus(bookingId, nextStatus)
        }
    }

    fun deleteOpenBooking(bookingId: String, onDone: (Boolean) -> Unit = {}) {
        runAction(msg("বুকিং মুছে ফেলা হয়েছে।", "Booking deleted."), onDone = onDone) {
            repository.deleteOpenBooking(bookingId)
        }
    }

    fun recordPaymentEntry(
        input: RecordPaymentInput,
        onDone: (Boolean) -> Unit = {},
    ) {
        runAction(
            successMessage = msg("পেমেন্ট রেকর্ড সংরক্ষিত হয়েছে।", "Payment record saved."),
            onDone = onDone,
        ) {
            repository.recordPaymentEntry(input)
        }
    }

    fun settleTransaction(
        txId: String,
        paymentMethod: PaymentMethod,
        paymentStage: PaymentStage,
        referenceCode: String,
        markPaid: Boolean,
        notes: String = "",
        onDone: (Boolean) -> Unit = {},
    ) {
        val message = if (markPaid) {
            msg("পেমেন্ট পরিশোধিত হিসেবে সংরক্ষিত হয়েছে!", "Marked as paid!")
        } else {
            msg("পেমেন্ট তথ্য আপডেট হয়েছে।", "Payment details updated.")
        }
        runAction(message, onDone = onDone) {
            repository.settleTransaction(txId, paymentMethod, paymentStage, referenceCode, markPaid, notes)
        }
    }

    fun verifyTransactionAsAdmin(txId: String, verified: Boolean, notes: String = "") {
        runAction(
            if (verified) {
                msg("পেমেন্ট অ্যাডমিন কর্তৃক যাচাইকৃত হয়েছে।", "Payment verified by Admin.")
            } else {
                msg("পেমেন্ট যাচাই বাতিল করা হয়েছে।", "Payment verification revoked.")
            }
        ) {
            repository.verifyTransactionAsAdmin(txId, verified, notes)
        }
    }

    fun addDynamicLocation(input: CreateLocationInput, onDone: (Boolean) -> Unit = {}) {
        runAction(
            successMessage = msg("নতুন এলাকা সফলভাবে যোগ হয়েছে!", "New location added dynamically!"),
            onDone = onDone,
        ) {
            repository.addLocationNode(input)
        }
    }

    fun deleteDynamicLocation(locationId: String) {
        runAction(msg("এলাকাটি মুছে ফেলা হয়েছে।", "Location removed.")) {
            repository.deleteLocationNode(locationId)
        }
    }

    fun seedBangladeshGeography() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedBangladeshGeography()
            _isBusy.value = false
            result.fold(
                onSuccess = { count ->
                    _actionMessage.value = msg(
                        "৮ বিভাগ ও ৬৪ জেলা ($count টি রেকর্ড) ডাটাবেসে সংরক্ষিত হয়েছে!",
                        "Seeded 8 divisions & 64 districts ($count location records)!"
                    )
                },
                onFailure = { error ->
                    _actionMessage.value = error.toBanglaErrorMessage()
                },
            )
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    private fun runAction(
        successMessage: String,
        onDone: (Boolean) -> Unit = {},
        block: suspend () -> Result<Unit>,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = successMessage
                    onDone(true)
                },
                onFailure = { error ->
                    _actionMessage.value = error.toBanglaErrorMessage()
                    onDone(false)
                },
            )
        }
    }

    private companion object {
        const val TAG = "BahonViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
