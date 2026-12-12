package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AvailabilityStatus
import com.example.data.model.BloodGroup
import com.example.data.model.BloodRequest
import com.example.data.model.ContactCategory
import com.example.data.model.DonorProfile
import com.example.data.model.EmergencyContact
import com.example.data.model.GamificationUtils
import com.example.data.model.PhonePrivacy
import com.example.data.model.RequestStatus
import com.example.data.model.UrgencyLevel
import com.example.data.repository.BloodRepository
import com.example.data.seed.DefaultEmergencyContacts
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class BloodViewModel(
    private val repository: BloodRepository,
    val currentUserId: String,
) : ViewModel() {

    private fun <T> Flow<T>.asUiState(tagLabel: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.message ?: "তথ্য লোড করতে সমস্যা হয়েছে।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val donorsState: StateFlow<UiState<List<DonorProfile>>> =
        repository.observeDonors()
            .map { list ->
                list.sortedWith(
                    compareBy<DonorProfile> {
                        if (it.availabilityStatus == AvailabilityStatus.AVAILABLE.key) 0 else 1
                    }.thenByDescending { it.totalDonations }
                )
            }
            .asUiState("donors")

    val myProfileState: StateFlow<UiState<DonorProfile?>> =
        repository.observeMyDonorProfile(currentUserId)
            .asUiState("my_profile")

    val myPrivatePhone: StateFlow<String> =
        repository.observeMyPrivateContact(currentUserId)
            .map { it?.phone.orEmpty() }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit("")
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = ""
            )

    val activeRequestsState: StateFlow<UiState<List<BloodRequest>>> =
        repository.observeActiveRequests()
            .map { list ->
                list.sortedWith(
                    compareBy<BloodRequest> { UrgencyLevel.fromKey(it.urgency).priorityOrder }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            }
            .asUiState("active_requests")

    val myRequestsState: StateFlow<UiState<List<BloodRequest>>> =
        repository.observeMyRequests(currentUserId)
            .map { list ->
                list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .asUiState("my_requests")

    val emergencyContactsState: StateFlow<UiState<List<EmergencyContact>>> =
        repository.observeEmergencyContacts()
            .map { remote ->
                (DefaultEmergencyContacts.items + remote).distinctBy { it.phone + it.name }
            }
            .asUiState("emergency_contacts")

    // Compatible high-urgency local alerts for the signed-in donor
    val matchingUrgentAlerts: StateFlow<List<BloodRequest>> =
        combine(myProfileState, activeRequestsState) { profileState, reqState ->
            val donor = (profileState as? UiState.Success)?.data ?: return@combine emptyList()
            val requests = (reqState as? UiState.Success)?.data ?: return@combine emptyList()
            requests.filter { GamificationUtils.isHighUrgencyCompatibleAlert(donor, it) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val notifiedAlertIds = mutableSetOf<String>()

    fun consumeUnnotifiedAlerts(alerts: List<BloodRequest>): List<BloodRequest> {
        val fresh = alerts.filter { it.id.isNotBlank() && notifiedAlertIds.add(it.id) }
        return fresh
    }

    // Filters - Find Donor
    private val _selectedDonorBloodGroup = MutableStateFlow<BloodGroup?>(null)
    val selectedDonorBloodGroup = _selectedDonorBloodGroup.asStateFlow()

    private val _donorAreaQuery = MutableStateFlow("")
    val donorAreaQuery = _donorAreaQuery.asStateFlow()

    private val _onlyAvailableDonors = MutableStateFlow(false)
    val onlyAvailableDonors = _onlyAvailableDonors.asStateFlow()

    // Filters - Requests
    private val _selectedRequestBloodGroup = MutableStateFlow<BloodGroup?>(null)
    val selectedRequestBloodGroup = _selectedRequestBloodGroup.asStateFlow()

    // Filters - Contacts
    private val _selectedContactCategory = MutableStateFlow<ContactCategory?>(null)
    val selectedContactCategory = _selectedContactCategory.asStateFlow()

    private val _contactAreaQuery = MutableStateFlow("")
    val contactAreaQuery = _contactAreaQuery.asStateFlow()

    // Action Status
    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting = _isSubmitting.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage = _feedbackMessage.asStateFlow()

    fun setDonorBloodFilter(group: BloodGroup?) {
        _selectedDonorBloodGroup.value = group
    }

    fun setDonorAreaQuery(query: String) {
        _donorAreaQuery.value = query
    }

    fun setOnlyAvailableDonors(onlyAvailable: Boolean) {
        _onlyAvailableDonors.value = onlyAvailable
    }

    fun setRequestBloodFilter(group: BloodGroup?) {
        _selectedRequestBloodGroup.value = group
    }

    fun setContactCategoryFilter(category: ContactCategory?) {
        _selectedContactCategory.value = category
    }

    fun setContactAreaQuery(query: String) {
        _contactAreaQuery.value = query
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun saveDonorProfile(
        existingProfile: DonorProfile?,
        name: String,
        bloodGroup: BloodGroup,
        division: String,
        area: String,
        lastDonationDate: String,
        availability: AvailabilityStatus,
        privacy: PhonePrivacy,
        phone: String,
        totalDonations: Int,
        emergencyResponses: Int,
        alertsEnabled: Boolean,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveDonorProfile(
                existingProfile = existingProfile,
                name = name,
                bloodGroup = bloodGroup,
                division = division,
                area = area,
                lastDonationDate = lastDonationDate,
                availability = availability,
                privacy = privacy,
                phone = phone,
                totalDonations = totalDonations,
                emergencyResponses = emergencyResponses,
                alertsEnabled = alertsEnabled,
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "রক্তদাতার প্রোফাইল সফলভাবে সংরক্ষিত হয়েছে!"
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.message ?: "প্রোফাইল সংরক্ষণ করা যায়নি।"
                }
            )
        }
    }

    fun toggleAvailability(profile: DonorProfile) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.toggleAvailability(profile)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    val label = if (profile.availabilityStatus == AvailabilityStatus.AVAILABLE.key) {
                        "অবস্থা 'বিশ্রামে' পরিবর্তন করা হয়েছে"
                    } else {
                        "অবস্থা 'প্রস্তুত' হিসেবে চিহ্নিত হয়েছে"
                    }
                    _feedbackMessage.value = label
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.message ?: "অবস্থা পরিবর্তন করা যায়নি।"
                }
            )
        }
    }

    fun recordCompletedDonation(
        profile: DonorProfile,
        donationDateIso: String,
        wasEmergencyResponse: Boolean,
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.recordCompletedDonation(profile, donationDateIso, wasEmergencyResponse)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "অভিনন্দন! আপনার রক্তদান রেকর্ড ও ব্যাজ আপডেট হয়েছে।"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.message ?: "রক্তদান আপডেট করা যায়নি।"
                }
            )
        }
    }

    fun createBloodRequest(
        requesterName: String,
        bloodGroup: BloodGroup,
        hospitalName: String,
        division: String,
        area: String,
        bagsNeeded: Int,
        urgency: UrgencyLevel,
        contactPhone: String,
        patientNote: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createBloodRequest(
                requesterName = requesterName,
                bloodGroup = bloodGroup,
                hospitalName = hospitalName,
                division = division,
                area = area,
                bagsNeeded = bagsNeeded,
                urgency = urgency,
                contactPhone = contactPhone,
                patientNote = patientNote,
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "জরুরি রক্তের অনুরোধ প্রকাশিত হয়েছে!"
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.message ?: "অনুরোধ প্রকাশ করা যায়নি।"
                }
            )
        }
    }

    fun markRequestStatus(requestId: String, newStatus: RequestStatus) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.markRequestStatus(requestId, newStatus)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "অনুরোধের অবস্থা '${newStatus.labelBn}' হিসেবে আপডেট হয়েছে।"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.message ?: "অবস্থা আপডেট করা যায়নি।"
                }
            )
        }
    }

    fun reportRequest(request: BloodRequest, reason: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.reportRequest(
                requestId = request.id,
                currentReportCount = request.reportCount.toInt(),
                reason = reason,
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "ধন্যবাদ! আপনার রিপোর্টটি যাচাইয়ের জন্য জমা হয়েছে।"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.message ?: "আপনি ইতিমধ্যে রিপোর্ট করেছেন অথবা সমস্যা হয়েছে।"
                }
            )
        }
    }

    fun addEmergencyContact(
        name: String,
        category: ContactCategory,
        division: String,
        area: String,
        phone: String,
        open24Hours: Boolean,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addEmergencyContact(
                name = name,
                category = category,
                division = division,
                area = area,
                phone = phone,
                open24Hours = open24Hours,
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "জরুরি যোগাযোগটি তালিকায় যুক্ত হয়েছে!"
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.message ?: "যোগাযোগ যুক্ত করা যায়নি।"
                }
            )
        }
    }

    private companion object {
        const val TAG = "BloodVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
