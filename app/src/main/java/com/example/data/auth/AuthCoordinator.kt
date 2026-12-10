package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.core.PasswordHasher
import com.example.data.local.AppPreferences
import com.example.data.local.IcomDao
import com.example.data.local.LocalIndriventAccountEntity
import com.example.data.remote.CloudRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "Auth"

data class IndriventRegistrationResult(
    val account: LocalIndriventAccountEntity,
    val oneTimeRecoveryCode: String
)

sealed interface ActiveSession {
    data object Guest : ActiveSession
    data class GoogleUser(
        val uid: String,
        val email: String?,
        val displayName: String?,
        val photoUrl: String?
    ) : ActiveSession

    data class IndriventUser(
        val account: LocalIndriventAccountEntity
    ) : ActiveSession
}

class AuthCoordinator(
    private val dao: IcomDao,
    private val preferences: AppPreferences,
    private val cloudRepository: CloudRepository
) {
    private val auth: FirebaseAuth = Firebase.auth

    suspend fun attemptSilentGoogleSignIn(context: Context): Boolean {
        if (auth.currentUser != null) {
            val user = auth.currentUser!!
            cloudRepository.ensureUserProfile(user.uid, user.displayName, user.photoUrl?.toString())
            return true
        }
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
            ?: return false
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                val user = result.user
                if (user != null) {
                    preferences.setExplicitLoggedOut(false)
                    cloudRepository.ensureUserProfile(user.uid, user.displayName, user.photoUrl?.toString())
                    true
                } else false
            } else false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun signInWithGoogleInteractive(activityContext: Context): Result<Unit> {
        val clientId = try {
            activityContext.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return Result.failure(IllegalStateException("Google Sign-In configuration missing: default_web_client_id not found"))
        }
        val credentialManager = CredentialManager.create(activityContext)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val activity = activityContext as? Activity
                ?: return Result.failure(IllegalStateException("Activity context required for Google Sign-In."))
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authRes = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                val user = authRes.user
                if (user != null) {
                    preferences.setActiveIndriventAccountId(null)
                    preferences.setExplicitLoggedOut(false)
                    cloudRepository.ensureUserProfile(user.uid, user.displayName, user.photoUrl?.toString())
                }
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type returned."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    suspend fun registerIndriventAccount(
        firstName: String,
        lastName: String,
        usernameInput: String,
        password: String,
        bio: String,
        avatarUri: String
    ): Result<IndriventRegistrationResult> {
        val cleanFirst = firstName.trim()
        if (cleanFirst.length < 1 || cleanFirst.length > 60) {
            return Result.failure(IllegalArgumentException("الاسم الأول مطلوب (1 إلى 60 حرفاً)."))
        }
        if (password.length < 8) {
            return Result.failure(IllegalArgumentException("كلمة المرور يجب أن تكون 8 أحرف على الأقل لضمان الأمان."))
        }

        val generatedId = PasswordHasher.generateUniqueIndriventId(cleanFirst)
        val cleanUsername = usernameInput.trim().ifBlank { generatedId }
        if (!cleanUsername.matches(Regex("^[a-zA-Z0-9_.\\-]{3,32}$"))) {
            return Result.failure(
                IllegalArgumentException("اسم المستخدم يجب أن يكون 3-32 حرفاً (أحرف إنجليزية، أرقام، _ أو -).")
            )
        }

        if (dao.countByUsername(cleanUsername) > 0) {
            return Result.failure(IllegalArgumentException("اسم المستخدم محجوز بالفعل، يرجى اختيار اسم آخر."))
        }

        val recoveryCode = PasswordHasher.generateRecoveryCode()
        val passwordHash = PasswordHasher.hashSecret(password.toCharArray())
        val recoveryHash = PasswordHasher.hashSecret(recoveryCode.toCharArray())

        val entity = LocalIndriventAccountEntity(
            accountId = "ind_" + UUID.randomUUID().toString().replace("-", "").take(16),
            indriventId = generatedId,
            username = cleanUsername,
            firstName = cleanFirst,
            lastName = lastName.trim().take(60),
            bio = bio.trim().take(300),
            avatarUri = avatarUri.take(500),
            passwordHash = passwordHash,
            recoveryCodeHash = recoveryHash,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertAccount(entity)
        auth.signOut()
        preferences.setActiveIndriventAccountId(entity.accountId)
        preferences.setExplicitLoggedOut(false)

        return Result.success(IndriventRegistrationResult(entity, recoveryCode))
    }

    suspend fun signInIndrivent(usernameOrId: String, password: String): Result<LocalIndriventAccountEntity> {
        val clean = usernameOrId.trim()
        if (clean.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("يرجى إدخال اسم المستخدم وكلمة المرور."))
        }
        val account = dao.findAccountByUsernameOrId(clean)
            ?: return Result.failure(IllegalArgumentException("لم يتم العثور على حساب INDRIVENT بهذا الاسم."))
        val valid = PasswordHasher.verifySecret(password.toCharArray(), account.passwordHash)
        if (!valid) {
            return Result.failure(IllegalArgumentException("كلمة المرور غير صحيحة."))
        }
        auth.signOut()
        preferences.setActiveIndriventAccountId(account.accountId)
        preferences.setExplicitLoggedOut(false)
        return Result.success(account)
    }

    suspend fun recoverIndriventPassword(
        usernameOrId: String,
        recoveryCode: String,
        newPassword: String
    ): Result<Unit> {
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("كلمة المرور الجديدة يجب أن تكون 8 أحرف على الأقل."))
        }
        val account = dao.findAccountByUsernameOrId(usernameOrId.trim())
            ?: return Result.failure(IllegalArgumentException("الحساب غير موجود."))
        val validCode = PasswordHasher.verifySecret(recoveryCode.trim().toCharArray(), account.recoveryCodeHash)
        if (!validCode) {
            return Result.failure(IllegalArgumentException("رمز الاسترداد غير صحيح."))
        }
        val updated = account.copy(passwordHash = PasswordHasher.hashSecret(newPassword.toCharArray()))
        dao.upsertAccount(updated)
        return Result.success(Unit)
    }

    suspend fun updateIndriventProfile(
        account: LocalIndriventAccountEntity,
        firstName: String,
        lastName: String,
        bio: String,
        avatarUri: String
    ): Result<LocalIndriventAccountEntity> {
        val cleanFirst = firstName.trim()
        if (cleanFirst.isBlank()) {
            return Result.failure(IllegalArgumentException("الاسم الأول مطلوب."))
        }
        val updated = account.copy(
            firstName = cleanFirst.take(60),
            lastName = lastName.trim().take(60),
            bio = bio.trim().take(300),
            avatarUri = avatarUri.take(500)
        )
        dao.upsertAccount(updated)
        return Result.success(updated)
    }

    suspend fun continueAsGuest() {
        withContext(NonCancellable) {
            auth.signOut()
            preferences.setActiveIndriventAccountId(null)
            preferences.setExplicitLoggedOut(false)
        }
    }

    suspend fun logOut(context: Context) {
        val credentialManager = CredentialManager.create(context)
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
                preferences.setActiveIndriventAccountId(null)
                preferences.setExplicitLoggedOut(true)
            }
        }
    }
}
