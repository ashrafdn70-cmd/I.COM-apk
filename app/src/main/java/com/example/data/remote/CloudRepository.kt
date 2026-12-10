package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isValidDocId(id: String): Boolean =
        id.isNotBlank() && id.length <= 128 && id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))

    fun newValidId(): String = UUID.randomUUID().toString().replace("-", "_")

    // --- User Profile ---
    suspend fun ensureUserProfile(
        uid: String,
        displayName: String?,
        photoUrl: String?
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Authenticated user mismatch." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val parts = displayName.orEmpty().trim().split(" ").filter { it.isNotBlank() }
                val firstName = parts.firstOrNull()?.take(60) ?: "User"
                val lastName = parts.drop(1).joinToString(" ").take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "firstName" to firstName,
                    "lastName" to lastName,
                    "username" to "",
                    "bio" to "",
                    "avatarUri" to photoUrl.orEmpty().take(500),
                    "plan" to "FREE",
                    "dailyPromptCount" to 0L,
                    "cooldownUntilMillis" to 0L,
                    "indriventId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<CloudUserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.GET, path, uid)
                }
        )
    }

    suspend fun updateUserProfile(
        uid: String,
        firstName: String,
        lastName: String,
        username: String,
        bio: String,
        avatarUri: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(firstName.trim().length in 1..60) { "First name must be 1 to 60 characters." }
            db.collection("users").document(uid).update(
                mapOf(
                    "firstName" to firstName.trim().take(60),
                    "lastName" to lastName.trim().take(60),
                    "username" to username.trim().take(40),
                    "bio" to bio.trim().take(300),
                    "avatarUri" to avatarUri.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateUsageCounters(
        uid: String,
        dailyPromptCount: Long,
        cooldownUntilMillis: Long
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid).update(
                mapOf(
                    "dailyPromptCount" to dailyPromptCount.coerceIn(0L, 10000L),
                    "cooldownUntilMillis" to cooldownUntilMillis.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    // --- Conversations ---
    fun observeConversations(uid: String): Flow<List<CloudConversation>> = flow {
        val path = "users/$uid/conversations"
        emitAll(
            db.collection("users").document(uid).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun createConversation(
        uid: String,
        conversationId: String,
        title: String,
        projectId: String,
        lastMessagePreview: String
    ): Result<Unit> {
        val path = "users/$uid/conversations/$conversationId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(isValidDocId(conversationId))
            db.collection("users").document(uid).collection("conversations").document(conversationId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().ifBlank { "New Chat" }.take(120),
                        "projectId" to projectId.take(128),
                        "lastMessagePreview" to lastMessagePreview.take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversation(
        uid: String,
        conversationId: String,
        title: String,
        projectId: String,
        lastMessagePreview: String
    ): Result<Unit> {
        val path = "users/$uid/conversations/$conversationId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(isValidDocId(conversationId))
            db.collection("users").document(uid).collection("conversations").document(conversationId)
                .update(
                    mapOf(
                        "title" to title.trim().ifBlank { "New Chat" }.take(120),
                        "projectId" to projectId.take(128),
                        "lastMessagePreview" to lastMessagePreview.take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteConversation(uid: String, conversationId: String): Result<Unit> {
        val path = "users/$uid/conversations/$conversationId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(isValidDocId(conversationId))
            val convRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
            val msgs = convRef.collection("messages").get().await()
            for (doc in msgs.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Messages ---
    fun observeMessages(uid: String, conversationId: String): Flow<List<CloudMessage>> = flow {
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun addMessage(
        uid: String,
        conversationId: String,
        messageId: String,
        role: String,
        content: String,
        attachmentName: String,
        attachmentType: String,
        searchUsed: Boolean,
        reasonUsed: Boolean,
        generatedImagePath: String = "",
        generatedImagePrompt: String = "",
        retrievedImagesJson: String = ""
    ): Result<Unit> {
        val path = "users/$uid/conversations/$conversationId/messages/$messageId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(isValidDocId(conversationId) && isValidDocId(messageId))
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "conversationId" to conversationId,
                        "role" to if (role == "model") "model" else "user",
                        "content" to content.take(50000),
                        "attachmentName" to attachmentName.take(200),
                        "attachmentType" to attachmentType.take(40),
                        "searchUsed" to searchUsed,
                        "reasonUsed" to reasonUsed,
                        "generatedImagePath" to generatedImagePath.take(500),
                        "generatedImagePrompt" to generatedImagePrompt.take(1000),
                        "retrievedImagesJson" to retrievedImagesJson.take(12000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageGeneratedImage(
        uid: String,
        conversationId: String,
        messageId: String,
        generatedImagePath: String,
        generatedImagePrompt: String
    ): Result<Unit> {
        val path = "users/$uid/conversations/$conversationId/messages/$messageId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "generatedImagePath" to generatedImagePath.take(500),
                        "generatedImagePrompt" to generatedImagePrompt.take(1000)
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageContent(
        uid: String,
        conversationId: String,
        messageId: String,
        newContent: String
    ): Result<Unit> {
        val path = "users/$uid/conversations/$conversationId/messages/$messageId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(mapOf("content" to newContent.take(50000)))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(uid: String, conversationId: String, messageId: String): Result<Unit> {
        val path = "users/$uid/conversations/$conversationId/messages/$messageId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Memories ---
    fun observeMemories(uid: String): Flow<List<CloudMemory>> = flow {
        val path = "users/$uid/memories"
        emitAll(
            db.collection("users").document(uid).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun upsertMemory(
        uid: String,
        memoryId: String?,
        category: String,
        content: String,
        enabled: Boolean
    ): Result<Unit> {
        val id = memoryId ?: newValidId()
        val path = "users/$uid/memories/$id"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(content.trim().length in 1..500)
            val docRef = db.collection("users").document(uid).collection("memories").document(id)
            if (memoryId == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.trim().ifBlank { "Preference" }.take(40),
                        "content" to content.trim().take(500),
                        "enabled" to enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "category" to category.trim().ifBlank { "Preference" }.take(40),
                        "content" to content.trim().take(500),
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(uid: String, memoryId: String): Result<Unit> {
        val path = "users/$uid/memories/$memoryId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid).collection("memories").document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Projects ---
    fun observeProjects(uid: String): Flow<List<CloudProject>> = flow {
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun upsertProject(
        uid: String,
        projectId: String?,
        name: String,
        description: String,
        instructions: String
    ): Result<String> {
        val id = projectId ?: newValidId()
        val path = "users/$uid/projects/$id"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(name.trim().length in 1..80)
            val docRef = db.collection("users").document(uid).collection("projects").document(id)
            if (projectId == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to name.trim().take(80),
                        "description" to description.trim().take(500),
                        "instructions" to instructions.trim().take(4000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to name.trim().take(80),
                        "description" to description.trim().take(500),
                        "instructions" to instructions.trim().take(4000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(uid: String, projectId: String): Result<Unit> {
        val path = "users/$uid/projects/$projectId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid).collection("projects").document(projectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Library ---
    fun observeLibrary(uid: String): Flow<List<CloudLibraryItem>> = flow {
        val path = "users/$uid/library"
        emitAll(
            db.collection("users").document(uid).collection("library")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudLibraryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun addLibraryItem(
        uid: String,
        itemId: String,
        title: String,
        itemType: String,
        prompt: String,
        localPath: String,
        favorite: Boolean
    ): Result<Unit> {
        val path = "users/$uid/library/$itemId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid).collection("library").document(itemId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().ifBlank { "Saved Asset" }.take(120),
                        "itemType" to itemType,
                        "prompt" to prompt.take(1000),
                        "localPath" to localPath.take(500),
                        "favorite" to favorite,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLibraryFavorite(uid: String, itemId: String, favorite: Boolean): Result<Unit> {
        val path = "users/$uid/library/$itemId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid).collection("library").document(itemId)
                .update(mapOf("favorite" to favorite))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryItem(uid: String, itemId: String): Result<Unit> {
        val path = "users/$uid/library/$itemId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            db.collection("users").document(uid).collection("library").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Feedback ---
    fun observeFeedback(uid: String): Flow<List<CloudFeedback>> = flow {
        val path = "users/$uid/feedback"
        emitAll(
            db.collection("users").document(uid).collection("feedback")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun submitFeedback(
        uid: String,
        conversationId: String,
        messageId: String,
        rating: String,
        complaint: String,
        explanation: String
    ): Result<Unit> {
        val feedbackId = "fb_${messageId}".take(128)
        val path = "users/$uid/feedback/$feedbackId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(isValidDocId(conversationId) && isValidDocId(messageId) && isValidDocId(feedbackId))
            val docRef = db.collection("users").document(uid).collection("feedback").document(feedbackId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "conversationId" to conversationId,
                    "messageId" to messageId,
                    "rating" to if (rating == "DISLIKE") "DISLIKE" else "LIKE",
                    "complaint" to complaint.trim().take(1000),
                    "explanation" to explanation.trim().take(2000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun unwrapAndThrow(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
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
}
