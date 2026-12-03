package com.pluto.app.data.remote.cloud

import android.util.Log
import com.pluto.app.BuildConfig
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
  WRITE("write")
}

/**
 * Logs structured JSON diagnostics for every Firestore failure without leaking raw JSON to UI
 * or exposing user email/UID PII in release logs.
 */
fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?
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

  val includePii = BuildConfig.DEBUG
  val sanitizedPath = if (includePii) {
    path
  } else {
    path?.replace(Regex("users/[^/]+"), "users/[redacted]")
  }

  val providerInfoList = currentUser?.providerData?.map { provider ->
    JSONObject().apply {
      put("providerId", provider.providerId)
      put("email", if (includePii) provider.email else provider.email?.let { "[redacted]" })
    }
  } ?: emptyList()

  val authInfoJson = JSONObject().apply {
    put("userId", if (includePii) currentUser?.uid else currentUser?.uid?.let { "[redacted]" })
    put("email", if (includePii) currentUser?.email else currentUser?.email?.let { "[redacted]" })
    put("emailVerified", currentUser?.isEmailVerified)
    put("tenantId", currentUser?.tenantId)
    put("providerInfo", JSONArray(providerInfoList))
  }

  val errorInfoJson = JSONObject().apply {
    put(
      "error",
      if (includePii) {
        rootError.message ?: rootError.toString()
      } else {
        (rootError as? FirebaseFirestoreException)?.code?.name ?: rootError.javaClass.simpleName
      }
    )
    put("operationType", operationType.value)
    put("path", sanitizedPath)
    put("authInfo", authInfoJson)
  }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}
