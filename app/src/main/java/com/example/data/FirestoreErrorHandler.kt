package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun Throwable.toBanglaErrorMessage(): String {
    val firestoreError = generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

    return when (firestoreError?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "অনুমতি নেই। অনুগ্রহ করে সঠিক অ্যাকাউন্ট দিয়ে সাইন-ইন করুন অথবা তথ্যের অবস্থা যাচাই করুন।"
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "সার্ভার বা ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। কিছুক্ষণ পর আবার চেষ্টা করুন।"
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "অনুরোধে বেশি সময় লাগছে। নেটওয়ার্ক যাচাই করে পুনরায় চেষ্টা করুন।"
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "দৈনিক ডাটাবেস সীমা শেষ হয়েছে। অনুগ্রহ করে পরে আবার চেষ্টা করুন।"
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "অনুরোধকৃত তথ্য ডাটাবেসে পাওয়া যায়নি।"
        else -> {
            val raw = message.orEmpty()
            when {
                raw.contains("সাইন-ইন") || raw.contains("তথ্য") || raw.contains("ভাড়া") -> raw
                else -> "তথ্য লোড বা সংরক্ষণ করতে সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
            }
        }
    }
}
