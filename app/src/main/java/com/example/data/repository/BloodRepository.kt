package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AvailabilityStatus
import com.example.data.model.BloodGroup
import com.example.data.model.BloodRequest
import com.example.data.model.ContactCategory
import com.example.data.model.DonorPrivateContact
import com.example.data.model.DonorProfile
import com.example.data.model.EmergencyContact
import com.example.data.model.GamificationUtils
import com.example.data.model.PhonePrivacy
import com.example.data.model.RequestStatus
import com.example.data.model.UrgencyLevel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

class BloodRepository(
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
            ?: throw IllegalStateException("ব্যবহারকারী সাইন ইন করা নেই।")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String, op: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeDonors(): Flow<List<DonorProfile>> = flow {
        val uid = requireUserId()
        val path = "donors"
        emitAll(
            db.collection(path)
                .whereEqualTo("directoryActive", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DonorProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeMyDonorProfile(userId: String): Flow<DonorProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "donors/$userId"
        emitAll(
            db.collection("donors").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            DonorProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(uid, path, OperationType.GET)
        )
    }

    fun observeMyPrivateContact(userId: String): Flow<DonorPrivateContact?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/private/contact"
        emitAll(
            db.collection("users").document(userId)
                .collection("private").document("contact")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            DonorPrivateContact::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(uid, path, OperationType.GET)
        )
    }

    fun observeActiveRequests(): Flow<List<BloodRequest>> = flow {
        val uid = requireUserId()
        val path = "blood_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", RequestStatus.ACTIVE.key)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BloodRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeMyRequests(userId: String): Flow<List<BloodRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "blood_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BloodRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeEmergencyContacts(): Flow<List<EmergencyContact>> = flow {
        val uid = requireUserId()
        val path = "emergency_contacts"
        emitAll(
            db.collection(path)
                .whereEqualTo("verified", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EmergencyContact::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun saveDonorProfile(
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
    ): Result<Unit> {
        val trimmedName = name.trim()
        val trimmedDivision = division.trim()
        val trimmedArea = area.trim()
        val trimmedPhone = phone.trim()
        val trimmedDate = lastDonationDate.trim()

        if (trimmedName.length !in 2..60) {
            return Result.failure(IllegalArgumentException("নাম ২ থেকে ৬০ অক্ষরের মধ্যে হতে হবে।"))
        }
        if (trimmedDivision.length !in 2..40) {
            return Result.failure(IllegalArgumentException("সঠিক বিভাগ নির্বাচন করুন।"))
        }
        if (trimmedArea.length !in 2..80) {
            return Result.failure(IllegalArgumentException("এলাকা/ইউনিয়ন/ওয়ার্ড ২ থেকে ৮০ অক্ষরের মধ্যে লিখুন।"))
        }
        if (trimmedPhone.length !in 6..20) {
            return Result.failure(IllegalArgumentException("সঠিক মোবাইল নম্বর (৬ থেকে ২০ অঙ্ক) দিন।"))
        }
        if (trimmedDate.length > 10) {
            return Result.failure(IllegalArgumentException("তারিখ YYYY-MM-DD ফরম্যাটে দিন।"))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val clampedDonations = totalDonations.coerceIn(0, 200)
        val clampedResponses = emergencyResponses.coerceIn(0, 200)
        val badges = GamificationUtils.computeUnlockedBadges(clampedDonations, clampedResponses)
        val publicPhone = if (privacy == PhonePrivacy.ON_REQUEST_ONLY) "" else trimmedPhone

        val donorPath = "donors/$uid"
        val privatePath = "users/$uid/private/contact"
        return try {
            val donorRef = db.collection("donors").document(uid)
            val privateRef = db.collection("users").document(uid)
                .collection("private").document("contact")

            if (existingProfile == null) {
                val donorPayload = mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "bloodGroup" to bloodGroup.code,
                    "division" to trimmedDivision,
                    "area" to trimmedArea,
                    "lastDonationDate" to trimmedDate,
                    "availabilityStatus" to availability.key,
                    "phonePrivacy" to privacy.key,
                    "phone" to publicPhone,
                    "totalDonations" to clampedDonations,
                    "emergencyResponses" to clampedResponses,
                    "badges" to badges,
                    "alertsEnabled" to alertsEnabled,
                    "directoryActive" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                donorRef.set(donorPayload).await()
            } else {
                val donorUpdates = mapOf(
                    "name" to trimmedName,
                    "bloodGroup" to bloodGroup.code,
                    "division" to trimmedDivision,
                    "area" to trimmedArea,
                    "lastDonationDate" to trimmedDate,
                    "availabilityStatus" to availability.key,
                    "phonePrivacy" to privacy.key,
                    "phone" to publicPhone,
                    "totalDonations" to clampedDonations,
                    "emergencyResponses" to clampedResponses,
                    "badges" to badges,
                    "alertsEnabled" to alertsEnabled,
                    "directoryActive" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                donorRef.update(donorUpdates).await()
            }

            // Always persist full phone in owner-only private contact doc
            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                privateRef.set(
                    mapOf(
                        "userId" to uid,
                        "phone" to trimmedPhone,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                privateRef.update(
                    mapOf(
                        "phone" to trimmedPhone,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$donorPath | $privatePath")
            Result.failure(e)
        }
    }

    suspend fun toggleAvailability(current: DonorProfile): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val nextStatus = if (current.availabilityStatus == AvailabilityStatus.AVAILABLE.key) {
            AvailabilityStatus.RESTING.key
        } else {
            AvailabilityStatus.AVAILABLE.key
        }
        val path = "donors/$uid"
        return try {
            db.collection("donors").document(uid)
                .update(
                    mapOf(
                        "availabilityStatus" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCompletedDonation(
        current: DonorProfile,
        donationDateIso: String,
        wasEmergencyResponse: Boolean,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val newTotal = (current.totalDonations.toInt() + 1).coerceAtMost(200)
        val newResponses = if (wasEmergencyResponse) {
            (current.emergencyResponses.toInt() + 1).coerceAtMost(200)
        } else {
            current.emergencyResponses.toInt()
        }
        val newBadges = GamificationUtils.computeUnlockedBadges(newTotal, newResponses)
        val path = "donors/$uid"
        return try {
            db.collection("donors").document(uid)
                .update(
                    mapOf(
                        "lastDonationDate" to donationDateIso.trim(),
                        "availabilityStatus" to AvailabilityStatus.RESTING.key,
                        "totalDonations" to newTotal,
                        "emergencyResponses" to newResponses,
                        "badges" to newBadges,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createBloodRequest(
        requesterName: String,
        bloodGroup: BloodGroup,
        hospitalName: String,
        division: String,
        area: String,
        bagsNeeded: Int,
        urgency: UrgencyLevel,
        contactPhone: String,
        patientNote: String,
    ): Result<Unit> {
        val name = requesterName.trim()
        val hospital = hospitalName.trim()
        val div = division.trim()
        val loc = area.trim()
        val phone = contactPhone.trim()
        val note = patientNote.trim()

        if (name.length !in 2..60) {
            return Result.failure(IllegalArgumentException("আবেদনকারীর নাম ২ থেকে ৬০ অক্ষরের মধ্যে দিন।"))
        }
        if (hospital.length !in 2..100) {
            return Result.failure(IllegalArgumentException("হাসপাতালের নাম ২ থেকে ১০০ অক্ষরের মধ্যে দিন।"))
        }
        if (loc.length !in 2..80) {
            return Result.failure(IllegalArgumentException("এলাকা/ঠিকানা ২ থেকে ৮০ অক্ষরের মধ্যে দিন।"))
        }
        if (bagsNeeded !in 1..10) {
            return Result.failure(IllegalArgumentException("ব্যাগের সংখ্যা ১ থেকে ১০ এর মধ্যে হতে হবে।"))
        }
        if (phone.length !in 6..20) {
            return Result.failure(IllegalArgumentException("যোগাযোগের মোবাইল নম্বর ৬ থেকে ২০ অঙ্কের মধ্যে দিন।"))
        }
        if (note.length > 200) {
            return Result.failure(IllegalArgumentException("রোগীর বিবরণ ২০০ অক্ষরের মধ্যে সীমাবদ্ধ রাখুন।"))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("blood_requests").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "requesterName" to name,
                "bloodGroup" to bloodGroup.code,
                "hospitalName" to hospital,
                "division" to div,
                "area" to loc,
                "bagsNeeded" to bagsNeeded,
                "urgency" to urgency.key,
                "contactPhone" to phone,
                "patientNote" to note,
                "status" to RequestStatus.ACTIVE.key,
                "reportCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markRequestStatus(requestId: String, newStatus: RequestStatus): Result<Unit> {
        try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (requestId.isBlank()) {
            return Result.failure(IllegalArgumentException("অনুরোধের আইডি সঠিক নয়।"))
        }
        val docRef = db.collection("blood_requests").document(requestId)
        return try {
            docRef.update(
                mapOf(
                    "status" to newStatus.key,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reportRequest(
        requestId: String,
        currentReportCount: Int,
        reason: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val trimmedReason = reason.trim().ifBlank { "ভুয়া বা মেয়াদোত্তীর্ণ অনুরোধ" }.take(120)
        val reqRef = db.collection("blood_requests").document(requestId)
        val reportRef = reqRef.collection("reports").document(uid)
        val nextCount = currentReportCount + 1
        val nextStatus = if (nextCount >= 3) RequestStatus.HIDDEN.key else RequestStatus.ACTIVE.key

        return try {
            val batch = db.batch()
            batch.set(
                reportRef,
                mapOf(
                    "reporterId" to uid,
                    "reason" to trimmedReason,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                reqRef,
                mapOf(
                    "reportCount" to nextCount,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reqRef.path)
            Result.failure(e)
        }
    }

    suspend fun addEmergencyContact(
        name: String,
        category: ContactCategory,
        division: String,
        area: String,
        phone: String,
        open24Hours: Boolean,
    ): Result<Unit> {
        val trimmedName = name.trim()
        val trimmedDiv = division.trim()
        val trimmedArea = area.trim()
        val trimmedPhone = phone.trim()

        if (trimmedName.length !in 2..80) {
            return Result.failure(IllegalArgumentException("প্রতিষ্ঠানের নাম ২ থেকে ৮০ অক্ষরের মধ্যে দিন।"))
        }
        if (trimmedArea.length !in 2..80) {
            return Result.failure(IllegalArgumentException("এলাকার নাম ২ থেকে ৮০ অক্ষরের মধ্যে দিন।"))
        }
        if (trimmedPhone.length !in 3..20) {
            return Result.failure(IllegalArgumentException("সঠিক ফোন নম্বর ৩ থেকে ২০ অঙ্কের মধ্যে দিন।"))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("emergency_contacts").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "category" to category.key,
                    "division" to trimmedDiv,
                    "area" to trimmedArea,
                    "phone" to trimmedPhone,
                    "open24Hours" to open24Hours,
                    "verified" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
