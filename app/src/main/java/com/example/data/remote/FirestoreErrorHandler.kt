package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

private fun redactUid(uid: String?): String {
    if (uid.isNullOrBlank()) return "none"
    return if (BuildConfig.DEBUG && uid.length > 6) "***${uid.takeLast(6)}" else "redacted"
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()

    val errorInfoJson = JSONObject().apply {
        put("errorType", rootError.javaClass.simpleName)
        if (BuildConfig.DEBUG) {
            put("error", rootError.message ?: rootError.toString())
        }
        put("operationType", operationType.value)
        put("collection", path?.substringAfterLast('/') ?: "unknown")
        put("authenticated", currentUser != null)
        put("userRef", redactUid(currentUser?.uid))
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
