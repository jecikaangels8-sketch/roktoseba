package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Converts Bengali digits ('০'..'৯') to ASCII digits ('0'..'9') so both English and Bengali
 * keyboards work seamlessly.
 */
fun normalizeDigitsToAscii(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
        when (ch) {
            in '০'..'৯' -> append(('0'.code + (ch.code - '০'.code)).toChar())
            else -> append(ch)
        }
    }
}

/**
 * Normalizes a Bangladesh phone number entered as "01712345678", "1712345678", or "+8801712345678"
 * into E.164 format ("+8801712345678"). Returns null if invalid.
 */
fun normalizeBangladeshPhoneToE164(rawInput: String): String? {
    val asciiInput = normalizeDigitsToAscii(rawInput)
    val digitsOnly = asciiInput.trim().replace(Regex("[^0-9+]"), "")
    val localPart = when {
        digitsOnly.startsWith("+880") -> digitsOnly.removePrefix("+880")
        digitsOnly.startsWith("880") -> digitsOnly.removePrefix("880")
        digitsOnly.startsWith("0") -> digitsOnly.removePrefix("0")
        else -> digitsOnly
    }
    // Bangladesh mobile numbers: 10 digits starting with 1[3-9] (after +880)
    if (!localPart.matches(Regex("^1[3-9][0-9]{8}$"))) {
        return null
    }
    return "+880$localPart"
}

/**
 * Formats an E.164 "+8801XXXXXXXXX" phone number into local 11-digit "01XXXXXXXXX" for display/forms.
 */
fun formatLocalBangladeshPhone(e164OrRaw: String?): String {
    val raw = e164OrRaw.orEmpty().trim()
    if (raw.startsWith("+880") && raw.length == 14) {
        return "0" + raw.removePrefix("+880")
    }
    return raw
}

fun sendPhoneOtp(
    context: Context,
    e164Phone: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onInstantSignIn: (PhoneAuthCredential) -> Unit,
    onError: (String) -> Unit,
) {
    val activity = context.findActivity() ?: run {
        onError("অ্যাক্টিভিটি পাওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            onInstantSignIn(credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("PhoneAuth", "Phone verification failed", e)
            onError(mapPhoneAuthErrorToBengali(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken,
        ) {
            onCodeSent(verificationId, token)
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(e164Phone)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(builder.build())
}

suspend fun verifyOtpAndSignIn(
    verificationId: String,
    otpCode: String,
): Result<Unit> {
    return try {
        val cleanOtp = normalizeDigitsToAscii(otpCode).filter { it in '0'..'9' }
        val credential = PhoneAuthProvider.getCredential(verificationId, cleanOtp)
        Firebase.auth.signInWithCredential(credential).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("PhoneAuth", "OTP verification failed", e)
        Result.failure(Exception(mapPhoneAuthErrorToBengali(e)))
    }
}

suspend fun signInWithAutoCredential(credential: PhoneAuthCredential): Result<Unit> {
    return try {
        Firebase.auth.signInWithCredential(credential).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("PhoneAuth", "Auto credential sign-in failed", e)
        Result.failure(Exception(mapPhoneAuthErrorToBengali(e)))
    }
}

fun signOutPhoneUser() {
    Firebase.auth.signOut()
}

fun mapPhoneAuthErrorToBengali(e: Exception): String {
    if (e is FirebaseNetworkException) {
        return "ইন্টারনেট সংযোগ নেই। নেটওয়ার্ক পরীক্ষা করে আবার চেষ্টা করুন।"
    }
    if (e is FirebaseTooManyRequestsException) {
        return "অতিরিক্ত চেষ্টার কারণে সাময়িকভাবে ব্লক করা হয়েছে। কিছুক্ষণ পর চেষ্টা করুন অথবা 'Google দিয়ে সাইন ইন করুন' ব্যবহার করুন।"
    }
    if (e is FirebaseAuthMissingActivityForRecaptchaException) {
        return "যাচাইকরণ পর্দা চালু করা যায়নি। Preview বা ইমুলেটরে সরাসরি প্রবেশ করতে নিচের 'Google দিয়ে সাইন ইন করুন' ব্যবহার করুন।"
    }
    if (e is FirebaseAuthInvalidCredentialsException) {
        val msg = e.message.orEmpty()
        return if (msg.contains("code", ignoreCase = true) || msg.contains("verification", ignoreCase = true)) {
            "ভুল ওটিপি কোড! অনুগ্রহ করে ৬ অঙ্কের সঠিক কোড দিন।"
        } else {
            "ফোন নম্বরটি সঠিক নয়। +880 ফরম্যাটে সঠিক নম্বর দিন।"
        }
    }
    val msg = e.message.orEmpty()
    if (msg.contains("App Check", ignoreCase = true)) {
        return "Firebase App Check টোকেন যাচাই হয়নি। Firebase Console → App Check → APIs থেকে Authentication 'Unenforce' করুন, অথবা নিচের 'Google দিয়ে দ্রুত সাইন ইন করুন' ব্যবহার করুন।"
    }
    if (e is FirebaseAuthException) {
        val code = e.errorCode
        if (code == "ERROR_OPERATION_NOT_ALLOWED" || msg.contains("operation-not-allowed", true)) {
            return "Firebase Console-এ Phone সাইন-ইন চালু করা নেই। Console → Authentication → Sign-in method থেকে Phone চালু করুন অথবা নিচের 'Google দিয়ে সাইন ইন করুন' ব্যবহার করুন।"
        }
        if (code == "ERROR_SESSION_EXPIRED") {
            return "ওটিপি কোডের মেয়াদ শেষ হয়ে গেছে। আবার নতুন কোড পাঠান।"
        }
        if (code == "ERROR_APP_NOT_AUTHORIZED" || code == "ERROR_INVALID_APP_CREDENTIAL" ||
            msg.contains("authorized", true) || msg.contains("SHA", true)
        ) {
            return "এই অ্যাপটি Firebase Console-এ Phone OTP-র জন্য অনুমোদিত নয়। অনুগ্রহ করে নিচের 'Google দিয়ে সাইন ইন করুন' ব্যবহার করুন।"
        }
        if (code == "ERROR_MISSING_CLIENT_IDENTIFIER" || code == "ERROR_CAPTCHA_CHECK_FAILED" ||
            msg.contains("missing a valid app identifier", true) ||
            msg.contains("reCAPTCHA", true) ||
            msg.contains("Play Integrity", true) ||
            msg.contains("token", true)
        ) {
            return "এই ডিভাইস বা Preview-তে নিরাপত্তা টোকেন (reCAPTCHA / Play Integrity) যাচাই করা যায়নি। সরাসরি প্রবেশ করতে 'Google দিয়ে সাইন ইন করুন' ব্যবহার করুন।"
        }
        if (msg.contains("BILLING_NOT_ENABLED", true) || msg.contains("billing", true)) {
            return "Firebase ফ্রি প্ল্যানে রিয়েল SMS ওটিপি বন্ধ আছে। টেস্টের জন্য Firebase Console-এ Test Phone Number যোগ করুন অথবা নিচের 'Google দিয়ে সাইন ইন করুন' ব্যবহার করুন।"
        }
        if (code == "ERROR_QUOTA_EXCEEDED" || msg.contains("quota", true) || msg.contains("region", true)) {
            return "এই মুহূর্তে SMS ওটিপি পাঠানো সম্ভব হচ্ছে না। অনুগ্রহ করে 'Google দিয়ে সাইন ইন করুন' ব্যবহার করুন।"
        }
    }
    if (msg.contains("BILLING_NOT_ENABLED", true)) {
        return "Firebase ফ্রি প্ল্যানে রিয়েল SMS ওটিপি বন্ধ আছে। নিচের 'Google দিয়ে সাইন ইন করুন' দিয়ে সরাসরি প্রবেশ করুন।"
    }
    if (msg.contains("token", true) || msg.contains("reCAPTCHA", true) || msg.contains("Play Integrity", true)) {
        return "Preview বা এই ডিভাইসে নিরাপত্তা টোকেন যাচাই করা যায়নি। নিচের 'Google দিয়ে সাইন ইন করুন' দিয়ে সরাসরি প্রবেশ করুন।"
    }
    return "ওটিপি যাচাই করতে সমস্যা হয়েছে: ${e.localizedMessage ?: "অনুগ্রহ করে Google দিয়ে সাইন ইন করুন।"}"
}
