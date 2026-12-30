package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val AUTH_TAG = "AlQimmaAuth"

/** SHA-1 of the project's committed debug keystore registered in app/google-services.json. */
internal const val EXPECTED_DEBUG_SHA1 =
    "A9:64:FE:E5:BF:78:7C:98:30:1D:55:15:24:33:01:94:60:9C:5C:CA"

/** Prevents auto-sign-in and manual Google Sign-In button taps from cancelling each other. */
private val authInFlight = AtomicBoolean(false)

/** Tracks whether the user explicitly signed out during this app launch so auto-sign-in won't force re-login. */
@Volatile
var suppressAutoSignInThisSession: Boolean = false

private fun resolveWebClientId(context: Context): String? =
    runCatching { context.getString(com.example.R.string.default_web_client_id) }
        .getOrNull()
        ?.trim()
        ?.takeIf { it.isNotBlank() && !it.contains("REPLACE", ignoreCase = true) }

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun formatFingerprintHex(bytes: ByteArray): String =
    bytes.joinToString(":") { byte -> String.format(Locale.US, "%02X", byte.toInt() and 0xFF) }

private fun computeCertDigest(context: Context, algorithm: String): String = runCatching {
    val pm = context.packageManager
    val pkg = context.packageName
    val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
        val signingInfo = info.signingInfo
        val sig = signingInfo?.apkContentsSigners?.firstOrNull()
            ?: signingInfo?.signingCertificateHistory?.firstOrNull()
        sig?.toByteArray()
    } else {
        @Suppress("DEPRECATION")
        val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
        @Suppress("DEPRECATION")
        info.signatures?.firstOrNull()?.toByteArray()
    } ?: return@runCatching ""
    val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
    formatFingerprintHex(digest)
}.getOrDefault("")

fun getAppSigningSha1(context: Context): String = computeCertDigest(context, "SHA-1")

fun getAppSigningSha256(context: Context): String = computeCertDigest(context, "SHA-256")

internal fun buildErrorDetail(err: Throwable): String {
    val type = when (err) {
        is GetCredentialException -> err.type
        is FirebaseAuthException -> "${err.javaClass.simpleName}(${err.errorCode})"
        else -> err.javaClass.simpleName
    }
    val msg = err.localizedMessage.orEmpty().trim()
    val causeMsg = err.cause?.localizedMessage.orEmpty().trim()
    return buildString {
        append(type)
        if (msg.isNotBlank()) {
            append(": ")
            append(msg)
        }
        if (causeMsg.isNotBlank() && causeMsg != msg) {
            append(" | ")
            append(causeMsg)
        }
    }.trim()
}

internal fun isPlainUserDismiss(err: Throwable): Boolean {
    val raw = "${err.localizedMessage.orEmpty()} ${err.cause?.localizedMessage.orEmpty()}".lowercase(Locale.US)
    if (raw.isBlank()) return true
    return (raw.contains("user cancel") || raw.contains("activity is cancelled by the user") ||
        raw.contains("canceled by user") || raw.contains("cancelled by user") ||
        raw.contains("operation was canceled") || raw.contains("operation was cancelled")) &&
        !raw.contains("reauth") &&
        !raw.contains("developer") &&
        !raw.contains("not authorized") &&
        !raw.contains("sha") &&
        !raw.contains("unregistered") &&
        !raw.contains("no credential") &&
        !raw.contains("28444") &&
        !raw.contains("16:") &&
        !raw.contains("10:") &&
        !raw.contains("error")
}

internal fun isWebContextCancelled(err: Throwable): Boolean {
    if (err is FirebaseAuthException && err.errorCode == "ERROR_WEB_CONTEXT_CANCELED") return true
    val raw = "${err.javaClass.simpleName} ${err.localizedMessage.orEmpty()}".lowercase(Locale.US)
    return raw.contains("web_context_canceled") ||
        raw.contains("web context was canceled") ||
        raw.contains("web operation was canceled by the user") ||
        raw.contains("cancelled by the user")
}

internal fun shouldJumpStraightToWebOAuth(err: Throwable): Boolean {
    if (err is NoCredentialException) return true
    val detail = buildErrorDetail(err)
    return detail.contains("TYPE_NO_CREDENTIAL", ignoreCase = true) ||
        detail.contains("no credentials available", ignoreCase = true) ||
        detail.contains("28444") ||
        detail.contains("DEVELOPER_ERROR", ignoreCase = true) ||
        detail.contains("10:", ignoreCase = true) ||
        detail.contains("16:", ignoreCase = true) ||
        detail.contains("reauth", ignoreCase = true) ||
        detail.contains("cannot find a matching credential", ignoreCase = true)
}

internal fun buildAuthDiagnosticSuffix(
    packageName: String,
    signingSha1: String,
    signingSha256: String = "",
    expectedSha1: String = EXPECTED_DEBUG_SHA1,
): String = buildString {
    if (packageName.isNotBlank()) {
        append("\nالحزمة: ")
        append(packageName)
    }
    if (signingSha1.isNotBlank()) {
        val matches = signingSha1.equals(expectedSha1, ignoreCase = true)
        append("\nSHA-1 للنسخة المثبّتة: ")
        append(signingSha1)
        if (!matches) {
            append(" (مختلفة عن البصمة المسجّلة في Firebase!)")
        } else {
            append(" (مطابقة)")
        }
    }
    if (signingSha256.isNotBlank()) {
        append("\nSHA-256 للنسخة المثبّتة: ")
        append(signingSha256)
    }
}

internal fun toArabicAuthError(
    detail: String,
    packageName: String = "",
    signingSha1: String = "",
    signingSha256: String = "",
): String {
    val shaMismatch = signingSha1.isNotBlank() &&
        !signingSha1.equals(EXPECTED_DEBUG_SHA1, ignoreCase = true)
    val suffix = buildAuthDiagnosticSuffix(packageName, signingSha1, signingSha256)
    val base = when {
        detail.contains("ERROR_INVALID_CERT_HASH", ignoreCase = true) ||
            detail.contains("package certificate hash", ignoreCase = true) ->
            "بصمة شهادة التطبيق (SHA-1/SHA-256) للنسخة المثبّتة غير مسجّلة في Firebase Console [$detail]. أضف البصمتين الظاهرتين بالأسفل في إعدادات تطبيق Android على Firebase، أو ثبّت النسخة الموقّعة ببصمة المشروع الرسمية (debug.keystore.base64). ويمكنك مؤقتاً الدخول عبر متصفح Google بالأسفل."
        detail.contains("ERROR_OPERATION_NOT_ALLOWED", ignoreCase = true) ->
            "مزوّد تسجيل الدخول بـ Google غير مفعّل في إعدادات Firebase Authentication [$detail]."
        detail.contains("ERROR_UNAUTHORIZED_DOMAIN", ignoreCase = true) ->
            "نطاق المصادقة غير مصرح به في Firebase Auth [$detail]."
        detail.contains("ERROR_WEB_CONTEXT_ALREADY_PRESENTED", ignoreCase = true) ->
            "هناك نافذة تسجيل دخول مفتوحة بالفعل. أغلقها وحاول مرة أخرى."
        detail.contains("ERROR_USER_DISABLED", ignoreCase = true) ->
            "هذا الحساب موقوف مؤقتاً من لوحة Firebase [$detail]."
        detail.contains("ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL", ignoreCase = true) ->
            "هذا البريد مسجّل بطريقة دخول مختلفة [$detail]."
        detail.contains("ActivityNotFoundException", ignoreCase = true) ->
            "لم يُعثر على متصفح لإكمال تسجيل Google. ثبّت Google Chrome أو حدّثه ثم حاول مرة أخرى."
        shaMismatch ->
            "النسخة المثبّتة على الجهاز موقّعة ببصمة SHA-1 مختلفة عن المسجّلة في Firebase، لذلك رفضت خدمات Google إصدار رمز الدخول [$detail]. أضف البصمة الظاهرة بالأسفل إلى Firebase Console أو أعد بناء APK باستخدام debug.keystore.base64 الرسمي، أو اضغط زر «الدخول عبر متصفح Google»."
        detail.contains("28444") ||
            detail.contains("DEVELOPER_ERROR", ignoreCase = true) ||
            detail.contains("10:", ignoreCase = true) ||
            detail.contains("16:", ignoreCase = true) ->
            "رفضت خدمات Google التحقق من بصمة التطبيق أو إعداد OAuth [$detail]. استخدم زر «الدخول عبر متصفح Google» بالأسفل لإكمال الدخول مباشرة."
        detail.contains("reauth", ignoreCase = true) ||
            detail.contains("cannot find a matching credential", ignoreCase = true) ->
            "خدمات Google على الجهاز (Play Services) رفضت جلسة الحساب المختار [$detail]. استخدم زر «الدخول عبر متصفح Google» بالأسفل أو امسح كاش Google Play Services."
        detail.contains("network", ignoreCase = true) ||
            detail.contains("timeout", ignoreCase = true) ||
            detail.contains("ERROR_NETWORK_REQUEST_FAILED", ignoreCase = true) ->
            "تعذر الاتصال بخوادم Google. تأكد من الإنترنت وحاول مرة أخرى [$detail]."
        detail.contains("NoCredential", ignoreCase = true) ||
            detail.contains("no credentials available", ignoreCase = true) ||
            detail.contains("no credential", ignoreCase = true) ->
            "خدمات Google على هذا الجهاز لم تُرجِع رمز دخول بعد اختيار الحساب [$detail]. هذا يحدث أحياناً على هواتف MIUI/HyperOS أو عند اختلاف بصمة APK. اضغط زر «الدخول عبر متصفح Google» بالأسفل ليدخل حسابك مباشرة بدون هذا الخطأ."
        detail.isNotBlank() ->
            "تعذّر إكمال تسجيل الدخول بحساب Google [$detail]. جرّب زر «الدخول عبر متصفح Google» بالأسفل أو انسخ التفاصيل."
        else ->
            "تعذّر تسجيل الدخول بحساب Google. جرّب زر «الدخول عبر متصفح Google» بالأسفل."
    }
    return base + suffix
}

fun openAddGoogleAccountSettings(context: Context) {
    runCatching {
        val intent = android.content.Intent(android.provider.Settings.ACTION_ADD_ACCOUNT).apply {
            putExtra(android.provider.Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            val fallback = android.content.Intent(android.provider.Settings.ACTION_SYNC_SETTINGS).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}

private suspend fun completeAuthResult(
    authResult: AuthResult?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    withContext(NonCancellable) {
        val signedInUser = authResult?.user ?: Firebase.auth.currentUser
        if (signedInUser != null) {
            suppressAutoSignInThisSession = false
            Log.i(AUTH_TAG, "Firebase Google sign-in succeeded for uid=${signedInUser.uid}")
            withContext(Dispatchers.Main.immediate) {
                onAuthSuccess()
            }
        } else {
            Log.e(AUTH_TAG, "Firebase auth completed but currentUser is null")
            withContext(Dispatchers.Main.immediate) {
                onAuthError("اكتمل اختيار الحساب ولكن لم تُحفظ جلسة Firebase. حاول مرة أخرى.")
            }
        }
    }
}

private suspend fun finishFirebaseGoogleSignIn(
    idToken: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    withContext(NonCancellable) {
        val authResult = Firebase.auth
            .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
            .await()
        completeAuthResult(authResult, onAuthSuccess, onAuthError)
    }
}

private fun buildGoogleOAuthProvider(): OAuthProvider =
    OAuthProvider.newBuilder("google.com")
        .setScopes(listOf("email", "profile"))
        .addCustomParameter("prompt", "select_account")
        .build()

/** Returns true if Firebase Auth holds an unfinished redirect OAuth result (e.g. after Activity recreation). */
fun hasPendingGoogleOAuthResult(): Boolean =
    runCatching { Firebase.auth.pendingAuthResult != null }.getOrDefault(false)

/**
 * Recovers a Google Web OAuth sign-in if Android recreated the Activity while Chrome Custom Tabs was open.
 */
fun checkPendingGoogleOAuthResult(
    context: Context,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit = {},
    onAuthCancelled: () -> Unit = {},
) {
    val auth = runCatching { Firebase.auth }.getOrNull() ?: return
    val pendingTask = runCatching { auth.pendingAuthResult }.getOrNull() ?: return
    if (!authInFlight.compareAndSet(false, true)) {
        return
    }
    val activity = context.findActivity()
    val pkg = context.packageName
    val sha1 = getAppSigningSha1(context)
    val sha256 = getAppSigningSha256(context)
    val runScope = (activity as? ComponentActivity)?.lifecycleScope ?: scope
    runScope.launch {
        try {
            val result = pendingTask.await()
            completeAuthResult(result, onAuthSuccess, onAuthError)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = buildErrorDetail(e)
            Log.w(AUTH_TAG, "Pending Google Web OAuth failed [$detail]", e)
            withContext(Dispatchers.Main.immediate) {
                if (isWebContextCancelled(e)) {
                    onAuthCancelled()
                } else {
                    onAuthError(toArabicAuthError(detail, pkg, sha1, sha256))
                }
            }
        } finally {
            authInFlight.set(false)
        }
    }
}

/**
 * Real Firebase Auth Google sign-in via Chrome Custom Tabs (`OAuthProvider("google.com")`).
 * Completely bypasses Credential Manager / MIUI TYPE_NO_CREDENTIAL and APK SHA-1 mismatches
 * while still returning a verified Google FirebaseUser (including verified Owner email).
 */
private suspend fun executeGoogleWebOAuth(
    activity: Activity,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
) {
    val pkg = activity.packageName
    val sha1 = getAppSigningSha1(activity)
    val sha256 = getAppSigningSha256(activity)
    if (activity.isFinishing || activity.isDestroyed) {
        withContext(Dispatchers.Main.immediate) {
            onAuthError(toArabicAuthError("Activity unavailable", pkg, sha1, sha256))
        }
        return
    }
    try {
        val auth = Firebase.auth
        val pending = runCatching { auth.pendingAuthResult }.getOrNull()
        val result = if (pending != null) {
            Log.d(AUTH_TAG, "Awaiting existing pending Google OAuth result")
            pending.await()
        } else {
            Log.d(AUTH_TAG, "Launching Firebase OAuthProvider(google.com) via Custom Tabs")
            withContext(Dispatchers.Main.immediate) {
                auth.startActivityForSignInWithProvider(activity, buildGoogleOAuthProvider())
            }.await()
        }
        completeAuthResult(result, onAuthSuccess, onAuthError)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val detail = buildErrorDetail(e)
        Log.e(AUTH_TAG, "Firebase Google Web OAuth failed [$detail]", e)
        withContext(Dispatchers.Main.immediate) {
            if (isWebContextCancelled(e)) {
                onAuthCancelled()
            } else {
                onAuthError(toArabicAuthError(detail, pkg, sha1, sha256))
            }
        }
    }
}

fun onGoogleWebOAuthClicked(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
    onStatusUpdate: (String) -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذّر فتح متصفح تسجيل الدخول الآن.")
        return
    }
    if (!authInFlight.compareAndSet(false, true)) {
        Log.d(AUTH_TAG, "Ignoring duplicate Google Web OAuth tap while request is in flight")
        onAuthCancelled()
        return
    }
    onStatusUpdate("جاري فتح متصفح Google الآمن...")
    val runScope = (activity as? ComponentActivity)?.lifecycleScope ?: scope
    runScope.launch {
        try {
            executeGoogleWebOAuth(
                activity = activity,
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError,
                onAuthCancelled = onAuthCancelled,
            )
        } finally {
            authInFlight.set(false)
        }
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (suppressAutoSignInThisSession || credentialManager == null) {
        onUnauthenticated()
        return
    }
    val hasUser = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
    if (hasUser) {
        onAuthSuccess()
        return
    }
    if (!authInFlight.compareAndSet(false, true)) {
        Log.d(AUTH_TAG, "Skipping auto-sign-in because an auth request is already in flight")
        return
    }
    val activity = context.findActivity() ?: run {
        authInFlight.set(false)
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        authInFlight.set(false)
        onUnauthenticated()
        return
    }
    val googleIdOption = runCatching {
        GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
    }.getOrNull() ?: run {
        authInFlight.set(false)
        onUnauthenticated()
        return
    }
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    val runScope = (activity as? ComponentActivity)?.lifecycleScope ?: scope
    runScope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                finishFirebaseGoogleSignIn(
                    idToken = token,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = { onUnauthenticated() },
                )
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(AUTH_TAG, "Auto sign-in skipped: ${buildErrorDetail(e)}")
            onUnauthenticated()
        } finally {
            authInFlight.set(false)
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
    onStatusUpdate: (String) -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذّر فتح نافذة تسجيل الدخول الآن.")
        return
    }
    val pkg = activity.packageName
    val sha1 = getAppSigningSha1(activity)
    val sha256 = getAppSigningSha256(activity)
    // If CredentialManager is unavailable on this ROM, go straight to Firebase's real Web OAuth flow.
    if (credentialManager == null) {
        onGoogleWebOAuthClicked(context, onAuthSuccess, onAuthError, scope, onAuthCancelled, onStatusUpdate)
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onGoogleWebOAuthClicked(context, onAuthSuccess, onAuthError, scope, onAuthCancelled, onStatusUpdate)
        return
    }
    if (!authInFlight.compareAndSet(false, true)) {
        Log.d(AUTH_TAG, "Ignoring duplicate Google Sign-In tap while request is in flight")
        onAuthCancelled()
        return
    }
    onStatusUpdate("جاري اختيار حساب Google...")
    // Use Activity lifecycleScope so dialog dismissal / Compose recomposition never cancels the Firebase handshake.
    val runScope = (activity as? ComponentActivity)?.lifecycleScope ?: scope
    runScope.launch {
        try {
            val primaryRequest = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = clientId).build())
                .build()

            val cred = try {
                Log.d(AUTH_TAG, "Starting GetSignInWithGoogleOption request (pkg=$pkg, sha1=$sha1)")
                credentialManager.getCredential(activity, primaryRequest).credential
            } catch (firstErr: Exception) {
                if (firstErr is CancellationException) {
                    throw firstErr
                }
                val firstDetail = buildErrorDetail(firstErr)
                Log.w(AUTH_TAG, "Primary Google sign-in failed [$firstDetail]", firstErr)

                // If the user explicitly pressed Back without choosing an account, stop cleanly.
                if (firstErr is GetCredentialCancellationException && isPlainUserDismiss(firstErr)) {
                    withContext(Dispatchers.Main.immediate) {
                        onAuthCancelled()
                    }
                    return@launch
                }

                // Clear any stale Play Services credential cache before retrying/falling back.
                runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }

                // On TYPE_NO_CREDENTIAL / SHA-1 / reauth errors (common on MIUI/HyperOS or re-signed APKs),
                // jump straight to Firebase's official Web OAuth flow so the user doesn't pick accounts 3 times.
                if (shouldJumpStraightToWebOAuth(firstErr)) {
                    Log.w(AUTH_TAG, "Switching automatically to Firebase Web OAuth fallback after [$firstDetail]")
                    withContext(Dispatchers.Main.immediate) {
                        onStatusUpdate("جاري التحويل لمتصفح Google الآمن...")
                    }
                    executeGoogleWebOAuth(
                        activity = activity,
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError,
                        onAuthCancelled = onAuthCancelled,
                    )
                    return@launch
                }

                // For transient Credential Manager errors, retry once with GetGoogleIdOption.
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                try {
                    Log.d(AUTH_TAG, "Retrying with GetGoogleIdOption fallback after clearCredentialState")
                    withContext(Dispatchers.Main.immediate) {
                        onStatusUpdate("جاري إعادة المحاولة بحساب Google...")
                    }
                    credentialManager.getCredential(activity, fallbackRequest).credential
                } catch (secondErr: Exception) {
                    if (secondErr is CancellationException) {
                        throw secondErr
                    }
                    val secondDetail = buildErrorDetail(secondErr)
                    Log.e(AUTH_TAG, "Secondary GetGoogleIdOption failed [$secondDetail]", secondErr)
                    if (secondErr is GetCredentialCancellationException && isPlainUserDismiss(secondErr)) {
                        withContext(Dispatchers.Main.immediate) {
                            onAuthError(toArabicAuthError(firstDetail, pkg, sha1, sha256))
                        }
                        return@launch
                    }
                    // Final guaranteed real Firebase Google OAuth fallback (Chrome Custom Tabs).
                    Log.w(AUTH_TAG, "Falling back to Firebase OAuthProvider(google.com) after [$secondDetail]")
                    withContext(Dispatchers.Main.immediate) {
                        onStatusUpdate("جاري التحويل لمتصفح Google الآمن...")
                    }
                    executeGoogleWebOAuth(
                        activity = activity,
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError,
                        onAuthCancelled = onAuthCancelled,
                    )
                    return@launch
                }
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Log.d(AUTH_TAG, "Received Google ID token (len=${token.length}), signing in to Firebase...")
                finishFirebaseGoogleSignIn(
                    idToken = token,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = { msg -> onAuthError(msg + buildAuthDiagnosticSuffix(pkg, sha1, sha256)) },
                )
            } else {
                Log.e(AUTH_TAG, "Unexpected credential type: ${cred.type}")
                withContext(Dispatchers.Main.immediate) {
                    onAuthError("نوع الحساب المختار غير مدعوم (${cred.type}).")
                }
            }
        } catch (e: GetCredentialCancellationException) {
            val detail = buildErrorDetail(e)
            Log.w(AUTH_TAG, "Google Sign-In cancelled with detail: $detail", e)
            withContext(Dispatchers.Main.immediate) {
                if (isPlainUserDismiss(e)) {
                    onAuthCancelled()
                } else {
                    onAuthError(toArabicAuthError(detail, pkg, sha1, sha256))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = buildErrorDetail(e)
            Log.e(AUTH_TAG, "Google Sign-In failed: $detail", e)
            withContext(Dispatchers.Main.immediate) {
                onAuthError(toArabicAuthError(detail, pkg, sha1, sha256))
            }
        } finally {
            authInFlight.set(false)
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    suppressAutoSignInThisSession = true
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                withContext(Dispatchers.Main.immediate) {
                    onSignOutComplete()
                }
            }
        }
    }
}
