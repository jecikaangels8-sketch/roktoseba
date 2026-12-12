package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class BloodGroup(val code: String) {
    A_POS("A+"),
    A_NEG("A-"),
    B_POS("B+"),
    B_NEG("B-"),
    O_POS("O+"),
    O_NEG("O-"),
    AB_POS("AB+"),
    AB_NEG("AB-");

    /**
     * Standard RBC transfusion compatibility: returns true if a donor with [this] blood group
     * can safely donate red blood cells to a recipient with [recipient].
     */
    fun canDonateTo(recipient: BloodGroup): Boolean = when (this) {
        O_NEG -> true
        O_POS -> recipient in setOf(O_POS, A_POS, B_POS, AB_POS)
        A_NEG -> recipient in setOf(A_NEG, A_POS, AB_NEG, AB_POS)
        A_POS -> recipient in setOf(A_POS, AB_POS)
        B_NEG -> recipient in setOf(B_NEG, B_POS, AB_NEG, AB_POS)
        B_POS -> recipient in setOf(B_POS, AB_POS)
        AB_NEG -> recipient in setOf(AB_NEG, AB_POS)
        AB_POS -> recipient == AB_POS
    }

    companion object {
        fun fromCode(code: String): BloodGroup? = entries.firstOrNull { it.code == code }
    }
}

enum class AvailabilityStatus(val key: String, val labelBn: String) {
    AVAILABLE("AVAILABLE", "প্রস্তুত"),
    RESTING("RESTING", "বিশ্রামে");

    companion object {
        fun fromKey(raw: String): AvailabilityStatus =
            entries.firstOrNull { it.key == raw } ?: AVAILABLE
    }
}

enum class PhonePrivacy(val key: String, val labelBn: String, val descBn: String) {
    PUBLIC_TO_VERIFIED(
        key = "PUBLIC_TO_VERIFIED",
        labelBn = "সদস্যদের জন্য উন্মুক্ত",
        descBn = "লগইন করা ব্যবহারকারীরা সরাসরি কল ও মেসেজ করতে পারবেন"
    ),
    ON_REQUEST_ONLY(
        key = "ON_REQUEST_ONLY",
        labelBn = "নম্বর গোপন রাখুন",
        descBn = "তালিকায় নম্বর লুকানো থাকবে, স্প্যাম থেকে সুরক্ষিত"
    );

    companion object {
        fun fromKey(raw: String): PhonePrivacy =
            entries.firstOrNull { it.key == raw } ?: PUBLIC_TO_VERIFIED
    }
}

enum class UrgencyLevel(val key: String, val labelBn: String, val priorityOrder: Int) {
    CRITICAL("CRITICAL", "অতি জরুরি", 0),
    HIGH("HIGH", "জরুরি", 1),
    NORMAL("NORMAL", "সাধারণ", 2);

    companion object {
        fun fromKey(raw: String): UrgencyLevel =
            entries.firstOrNull { it.key == raw } ?: HIGH
    }
}

enum class RequestStatus(val key: String, val labelBn: String) {
    ACTIVE("ACTIVE", "সক্রিয়"),
    FULFILLED("FULFILLED", "রক্ত সংগৃহীত"),
    EXPIRED("EXPIRED", "মেয়াদোত্তীর্ণ"),
    HIDDEN("HIDDEN", "পর্যালোচনাধীন");

    companion object {
        fun fromKey(raw: String): RequestStatus =
            entries.firstOrNull { it.key == raw } ?: ACTIVE
    }
}

enum class ContactCategory(val key: String, val labelBn: String) {
    HOSPITAL("HOSPITAL", "হাসপাতাল"),
    BLOOD_BANK("BLOOD_BANK", "ব্লাড ব্যাংক"),
    AMBULANCE("AMBULANCE", "অ্যাম্বুলেন্স"),
    HELPLINE("HELPLINE", "জরুরি হেল্পলাইন");

    companion object {
        fun fromKey(raw: String): ContactCategory =
            entries.firstOrNull { it.key == raw } ?: HOSPITAL
    }
}

enum class AltruismBadge(
    val id: String,
    val titleBn: String,
    val requirementBn: String,
) {
    FIRST_DROP("FIRST_DROP", "প্রথম রক্তের ফোঁটা", "১+ বার রক্তদান সম্পন্ন"),
    LIFE_SAVER("LIFE_SAVER", "জীবন রক্ষাকারী", "৩+ বার রক্তদান সম্পন্ন"),
    BLOOD_AMBASSADOR("BLOOD_AMBASSADOR", "রক্তের দূত", "৫+ বার রক্তদান সম্পন্ন"),
    NOBLE_DONOR("NOBLE_DONOR", "মহান দাতা", "১০+ বার রক্তদান সম্পন্ন"),
    RAPID_RESPONDER("RAPID_RESPONDER", "জরুরি সাড়াদানকারী", "১+ বার জরুরি আহ্বানে সাড়া");

    companion object {
        fun fromId(id: String): AltruismBadge? = entries.firstOrNull { it.id == id }
    }
}

const val DEFAULT_UPAZILA_LABEL = "মধুপুর উপজেলা"

val MADHUPUR_UNIONS_AND_AREAS = listOf(
    "মধুপুর পৌরসভা",
    "আলোকদিয়া ইউনিয়ন",
    "অরণখোলা ইউনিয়ন",
    "আউশনারা ইউনিয়ন",
    "বেরীবাইদ ইউনিয়ন",
    "ফুলবাগচালা ইউনিয়ন",
    "গোলাবাড়ি ইউনিয়ন",
    "কুড়াগাছা ইউনিয়ন",
    "কুড়ালিয়া ইউনিয়ন",
    "মহিষমারা ইউনিয়ন",
    "মির্জাবাড়ী ইউনিয়ন",
    "শোলাকুড়ি ইউনিয়ন",
    "মধুপুর বাসস্ট্যান্ড / সদর",
    "মধুপুর স্বাস্থ্য কমপ্লেক্স এলাকা",
    "পীরগাছা / রসুলপুর",
    "গারো বাজার / মোটের বাজার",
)

@Keep
@IgnoreExtraProperties
data class DonorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val bloodGroup: String = BloodGroup.O_POS.code,
    val division: String = DEFAULT_UPAZILA_LABEL,
    val area: String = "",
    val lastDonationDate: String = "",
    val availabilityStatus: String = AvailabilityStatus.AVAILABLE.key,
    val phonePrivacy: String = PhonePrivacy.PUBLIC_TO_VERIFIED.key,
    val phone: String = "",
    val totalDonations: Long = 0L,
    val emergencyResponses: Long = 0L,
    val badges: List<String> = emptyList(),
    val alertsEnabled: Boolean = true,
    val directoryActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DonorPrivateContact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phone: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BloodRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val requesterName: String = "",
    val bloodGroup: String = BloodGroup.O_POS.code,
    val hospitalName: String = "",
    val division: String = DEFAULT_UPAZILA_LABEL,
    val area: String = "",
    val bagsNeeded: Long = 1L,
    val urgency: String = UrgencyLevel.HIGH.key,
    val contactPhone: String = "",
    val patientNote: String = "",
    val status: String = RequestStatus.ACTIVE.key,
    val reportCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EmergencyContact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = ContactCategory.HOSPITAL.key,
    val division: String = DEFAULT_UPAZILA_LABEL,
    val area: String = "",
    val phone: String = "",
    val open24Hours: Boolean = true,
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object GamificationUtils {
    private const val RECOVERY_DAYS = 90
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }

    fun todayIso(): String = isoFormat.format(Date())

    fun parseIsoDate(raw: String): Date? {
        if (raw.isBlank()) return null
        return try {
            isoFormat.parse(raw.trim())
        } catch (_: Exception) {
            null
        }
    }

    fun calculateNextEligibleIso(lastDonationDate: String): String? {
        val lastDate = parseIsoDate(lastDonationDate) ?: return null
        val cal = Calendar.getInstance().apply {
            time = lastDate
            add(Calendar.DAY_OF_YEAR, RECOVERY_DAYS)
        }
        return isoFormat.format(cal.time)
    }

    fun daysRemainingUntilEligible(lastDonationDate: String): Int {
        val lastDate = parseIsoDate(lastDonationDate) ?: return 0
        val nextCal = Calendar.getInstance().apply {
            time = lastDate
            add(Calendar.DAY_OF_YEAR, RECOVERY_DAYS)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = nextCal.timeInMillis - todayCal.timeInMillis
        if (diffMs <= 0L) return 0
        return TimeUnit.MILLISECONDS.toDays(diffMs).toInt()
    }

    fun computeUnlockedBadges(totalDonations: Int, emergencyResponses: Int): List<String> {
        val unlocked = mutableListOf<String>()
        if (totalDonations >= 1) unlocked += AltruismBadge.FIRST_DROP.id
        if (totalDonations >= 3) unlocked += AltruismBadge.LIFE_SAVER.id
        if (totalDonations >= 5) unlocked += AltruismBadge.BLOOD_AMBASSADOR.id
        if (totalDonations >= 10) unlocked += AltruismBadge.NOBLE_DONOR.id
        if (emergencyResponses >= 1) unlocked += AltruismBadge.RAPID_RESPONDER.id
        return unlocked
    }

    fun toBengaliDigits(input: String): String {
        val bengali = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bengali[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatIsoDateBengali(isoDate: String): String {
        if (isoDate.isBlank()) return "তথ্য নেই"
        val parts = isoDate.split("-")
        if (parts.size != 3) return toBengaliDigits(isoDate)
        val monthNames = arrayOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val monthIdx = parts[1].toIntOrNull()?.minus(1) ?: return toBengaliDigits(isoDate)
        val monthLabel = monthNames.getOrNull(monthIdx) ?: parts[1]
        val day = toBengaliDigits(parts[2].toIntOrNull()?.toString() ?: parts[2])
        val year = toBengaliDigits(parts[0])
        return "$day $monthLabel, $year"
    }

    fun isHighUrgencyCompatibleAlert(donor: DonorProfile, request: BloodRequest): Boolean {
        if (!donor.alertsEnabled) return false
        if (request.userId == donor.userId) return false
        if (request.status != RequestStatus.ACTIVE.key) return false
        if (request.urgency != UrgencyLevel.CRITICAL.key && request.urgency != UrgencyLevel.HIGH.key) {
            return false
        }
        val donorGroup = BloodGroup.fromCode(donor.bloodGroup) ?: return false
        val recipientGroup = BloodGroup.fromCode(request.bloodGroup) ?: return false
        if (!donorGroup.canDonateTo(recipientGroup)) return false

        val sameDivision = donor.division.equals(request.division, ignoreCase = true)
        val donorArea = donor.area.trim()
        val reqArea = request.area.trim()
        val areaOverlap = donorArea.isNotEmpty() && reqArea.isNotEmpty() &&
            (donorArea.contains(reqArea, ignoreCase = true) ||
                reqArea.contains(donorArea, ignoreCase = true))
        return sameDivision || areaOverlap
    }
}
