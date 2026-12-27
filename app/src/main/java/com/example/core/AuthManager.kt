package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "AlQimmaAuth"
private const val WEB_CLIENT_ID_RES = "default_web_client_id"

private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(WEB_CLIENT_ID_RES, "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (credentialManager == null) {
        onUnauthenticated()
        return
    }
    val hasUser = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
    if (hasUser) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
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
        onUnauthenticated()
        return
    }
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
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
) {
    if (credentialManager == null) {
        onAuthError("خدمة تسجيل الدخول بحساب جوجل غير متاحة حالياً على هذا الجهاز. تأكد من تحديث خدمات Google Play.")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("تعذر فتح نافذة تسجيل الدخول الآن.")
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onAuthError("إعداد تسجيل الدخول بحساب جوجل غير مكتمل (أضف ملف google-services.json في أسرار المستودع ثم أعد البناء).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = try {
                credentialManager.getCredential(activity, request).credential
            } catch (cancel: GetCredentialCancellationException) {
                throw cancel
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (firstErr: Exception) {
                Log.w(AUTH_TAG, "GetSignInWithGoogleOption failed, trying GetGoogleIdOption fallback", firstErr)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(activity, fallbackRequest).credential
            }
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع الحساب غير مدعوم.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            val detail = "${e.javaClass.simpleName}: ${e.localizedMessage.orEmpty()}".trim().trimEnd(':')
            val friendly = when {
                detail.contains("28444") || detail.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                    detail.contains("10:", ignoreCase = true) ->
                    "خطأ التحقق من بصمة التطبيق (SHA-1) في Firebase [$detail]. تأكد من استخدام نفس ملف debug.keystore عند بناء APK أو ادخل مباشرة بالاسم والصف."
                detail.contains("network", ignoreCase = true) ->
                    "تحقق من الاتصال بالإنترنت وحاول مرة أخرى."
                detail.contains("NoCredential", ignoreCase = true) ||
                    detail.contains("no credential", ignoreCase = true) ->
                    "لا يوجد حساب Google مسجّل أو متاح على هذا الهاتف الآن [$detail]. تأكد من إضافة حساب Google وتحديث Google Play Services."
                detail.isNotBlank() ->
                    "تعذّر تسجيل الدخول بـ Google ($detail)."
                else ->
                    "فشل تسجيل الدخول بحساب جوجل. يمكنك استخدام الدخول المباشر بالاسم والصف بالأسفل."
            }
            onAuthError(friendly)
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}
