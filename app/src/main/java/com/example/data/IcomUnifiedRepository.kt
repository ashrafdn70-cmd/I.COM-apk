package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.data.auth.ActiveSession
import com.example.data.local.AppPreferences
import com.example.data.local.IcomDao
import com.example.data.local.LocalConversationEntity
import com.example.data.local.LocalFeedbackEntity
import com.example.data.local.LocalLibraryItemEntity
import com.example.data.local.LocalMemoryEntity
import com.example.data.local.LocalMessageEntity
import com.example.data.local.LocalProjectEntity
import com.example.data.remote.CloudRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class ConversationModel(
    val id: String,
    val title: String,
    val projectId: String,
    val lastMessagePreview: String,
    val updatedAtMillis: Long
)

data class MessageModel(
    val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val attachmentName: String,
    val attachmentType: String,
    val searchUsed: Boolean,
    val reasonUsed: Boolean,
    val generatedImagePath: String = "",
    val generatedImagePrompt: String = "",
    val retrievedImagesJson: String = "",
    val createdAtMillis: Long
)

data class FeedbackModel(
    val id: String,
    val conversationId: String,
    val messageId: String,
    val rating: String,
    val complaint: String,
    val explanation: String
)

data class MemoryModel(
    val id: String,
    val category: String,
    val content: String,
    val enabled: Boolean,
    val updatedAtMillis: Long
)

data class ProjectModel(
    val id: String,
    val name: String,
    val description: String,
    val instructions: String,
    val updatedAtMillis: Long
)

data class LibraryItemModel(
    val id: String,
    val title: String,
    val itemType: String,
    val prompt: String,
    val localPath: String,
    val favorite: Boolean,
    val createdAtMillis: Long
)

class IcomUnifiedRepository(
    private val context: Context,
    private val dao: IcomDao,
    private val cloud: CloudRepository,
    private val preferences: AppPreferences
) {
    private fun ownerKeyFor(session: ActiveSession): String = when (session) {
        is ActiveSession.GoogleUser -> "google:${session.uid}"
        is ActiveSession.IndriventUser -> "indrivent:${session.account.accountId}"
        is ActiveSession.Guest -> "guest"
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "_")

    // --- Conversations ---
    fun observeConversations(session: ActiveSession): Flow<List<ConversationModel>> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.observeConversations(session.uid).map { list ->
                list.map {
                    ConversationModel(
                        id = it.id,
                        title = it.title,
                        projectId = it.projectId,
                        lastMessagePreview = it.lastMessagePreview,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
        } else {
            dao.observeConversations(ownerKeyFor(session)).map { list ->
                list.map {
                    ConversationModel(it.id, it.title, it.projectId, it.lastMessagePreview, it.updatedAtMillis)
                }
            }
        }
    }

    suspend fun createConversation(
        session: ActiveSession,
        title: String,
        projectId: String = "",
        preview: String = ""
    ): Result<String> {
        val id = newId()
        val now = System.currentTimeMillis()
        return if (session is ActiveSession.GoogleUser) {
            cloud.createConversation(session.uid, id, title, projectId, preview).map { id }
        } else {
            runCatching {
                dao.upsertConversation(
                    LocalConversationEntity(
                        id = id,
                        ownerKey = ownerKeyFor(session),
                        title = title.trim().ifBlank { "New Chat" }.take(120),
                        projectId = projectId,
                        lastMessagePreview = preview.take(240),
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                id
            }
        }
    }

    suspend fun updateConversation(
        session: ActiveSession,
        conversationId: String,
        title: String,
        projectId: String,
        preview: String
    ): Result<Unit> {
        val now = System.currentTimeMillis()
        return if (session is ActiveSession.GoogleUser) {
            cloud.updateConversation(session.uid, conversationId, title, projectId, preview)
        } else {
            runCatching {
                dao.upsertConversation(
                    LocalConversationEntity(
                        id = conversationId,
                        ownerKey = ownerKeyFor(session),
                        title = title.trim().ifBlank { "New Chat" }.take(120),
                        projectId = projectId,
                        lastMessagePreview = preview.take(240),
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    suspend fun deleteConversation(session: ActiveSession, conversationId: String): Result<Unit> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.deleteConversation(session.uid, conversationId)
        } else {
            runCatching {
                val key = ownerKeyFor(session)
                dao.deleteMessagesForConversation(key, conversationId)
                dao.deleteConversation(conversationId, key)
            }
        }
    }

    // --- Messages ---
    fun observeMessages(session: ActiveSession, conversationId: String): Flow<List<MessageModel>> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.observeMessages(session.uid, conversationId).map { list ->
                list.map {
                    MessageModel(
                        id = it.id,
                        conversationId = it.conversationId,
                        role = it.role,
                        content = it.content,
                        attachmentName = it.attachmentName,
                        attachmentType = it.attachmentType,
                        searchUsed = it.searchUsed,
                        reasonUsed = it.reasonUsed,
                        generatedImagePath = it.generatedImagePath,
                        generatedImagePrompt = it.generatedImagePrompt,
                        retrievedImagesJson = it.retrievedImagesJson,
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
        } else {
            dao.observeMessages(ownerKeyFor(session), conversationId).map { list ->
                list.map {
                    MessageModel(
                        id = it.id,
                        conversationId = it.conversationId,
                        role = it.role,
                        content = it.content,
                        attachmentName = it.attachmentName,
                        attachmentType = it.attachmentType,
                        searchUsed = it.searchUsed,
                        reasonUsed = it.reasonUsed,
                        generatedImagePath = it.generatedImagePath,
                        generatedImagePrompt = it.generatedImagePrompt,
                        retrievedImagesJson = it.retrievedImagesJson,
                        createdAtMillis = it.createdAtMillis
                    )
                }
            }
        }
    }

    suspend fun addMessage(
        session: ActiveSession,
        conversationId: String,
        role: String,
        content: String,
        attachmentName: String = "",
        attachmentType: String = "",
        searchUsed: Boolean = false,
        reasonUsed: Boolean = false,
        generatedImagePath: String = "",
        generatedImagePrompt: String = "",
        retrievedImagesJson: String = ""
    ): Result<String> {
        val id = newId()
        val now = System.currentTimeMillis()
        return if (session is ActiveSession.GoogleUser) {
            cloud.addMessage(
                uid = session.uid,
                conversationId = conversationId,
                messageId = id,
                role = role,
                content = content,
                attachmentName = attachmentName,
                attachmentType = attachmentType,
                searchUsed = searchUsed,
                reasonUsed = reasonUsed,
                generatedImagePath = generatedImagePath,
                generatedImagePrompt = generatedImagePrompt,
                retrievedImagesJson = retrievedImagesJson
            ).map { id }
        } else {
            runCatching {
                dao.upsertMessage(
                    LocalMessageEntity(
                        id = id,
                        ownerKey = ownerKeyFor(session),
                        conversationId = conversationId,
                        role = role,
                        content = content,
                        attachmentName = attachmentName,
                        attachmentType = attachmentType,
                        searchUsed = searchUsed,
                        reasonUsed = reasonUsed,
                        generatedImagePath = generatedImagePath,
                        generatedImagePrompt = generatedImagePrompt,
                        retrievedImagesJson = retrievedImagesJson,
                        createdAtMillis = now
                    )
                )
                id
            }
        }
    }

    suspend fun updateMessageGeneratedImage(
        session: ActiveSession,
        conversationId: String,
        messageId: String,
        generatedImagePath: String,
        generatedImagePrompt: String
    ): Result<Unit> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.updateMessageGeneratedImage(
                uid = session.uid,
                conversationId = conversationId,
                messageId = messageId,
                generatedImagePath = generatedImagePath,
                generatedImagePrompt = generatedImagePrompt
            )
        } else {
            runCatching {
                val existing = dao.getMessagesOnce(ownerKeyFor(session), conversationId)
                    .firstOrNull { it.id == messageId }
                if (existing != null) {
                    dao.upsertMessage(
                        existing.copy(
                            generatedImagePath = generatedImagePath,
                            generatedImagePrompt = generatedImagePrompt
                        )
                    )
                }
            }
        }
    }

    suspend fun updateMessageContent(
        session: ActiveSession,
        conversationId: String,
        messageId: String,
        content: String
    ): Result<Unit> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.updateMessageContent(session.uid, conversationId, messageId, content)
        } else {
            runCatching {
                val existing = dao.getMessagesOnce(ownerKeyFor(session), conversationId)
                    .firstOrNull { it.id == messageId }
                if (existing != null) {
                    dao.upsertMessage(existing.copy(content = content))
                }
            }
        }
    }

    suspend fun deleteMessage(session: ActiveSession, conversationId: String, messageId: String): Result<Unit> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.deleteMessage(session.uid, conversationId, messageId)
        } else {
            runCatching { dao.deleteMessage(ownerKeyFor(session), messageId) }
        }
    }

    // --- Feedback ---
    fun observeFeedback(session: ActiveSession): Flow<List<FeedbackModel>> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.observeFeedback(session.uid).map { list ->
                list.map { FeedbackModel(it.id, it.conversationId, it.messageId, it.rating, it.complaint, it.explanation) }
            }
        } else {
            dao.observeFeedback(ownerKeyFor(session)).map { list ->
                list.map { FeedbackModel(it.id, it.conversationId, it.messageId, it.rating, it.complaint, it.explanation) }
            }
        }
    }

    suspend fun submitFeedback(
        session: ActiveSession,
        conversationId: String,
        messageId: String,
        rating: String,
        complaint: String,
        explanation: String
    ): Result<Boolean> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.submitFeedback(session.uid, conversationId, messageId, rating, complaint, explanation)
                .map { true }
        } else {
            runCatching {
                val key = ownerKeyFor(session)
                val existing = dao.getFeedbackForMessage(key, messageId)
                if (existing != null) {
                    false // already submitted
                } else {
                    dao.upsertFeedback(
                        LocalFeedbackEntity(
                            id = "fb_$messageId",
                            ownerKey = key,
                            conversationId = conversationId,
                            messageId = messageId,
                            rating = if (rating == "DISLIKE") "DISLIKE" else "LIKE",
                            complaint = complaint.trim().take(1000),
                            explanation = explanation.trim().take(2000),
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                    true
                }
            }
        }
    }

    // --- Memories ---
    fun observeMemories(session: ActiveSession): Flow<List<MemoryModel>> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.observeMemories(session.uid).map { list ->
                list.map {
                    MemoryModel(
                        id = it.id,
                        category = it.category,
                        content = it.content,
                        enabled = it.enabled,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
        } else {
            dao.observeMemories(ownerKeyFor(session)).map { list ->
                list.map { MemoryModel(it.id, it.category, it.content, it.enabled, it.updatedAtMillis) }
            }
        }
    }

    suspend fun upsertMemory(
        session: ActiveSession,
        memoryId: String? = null,
        category: String,
        content: String,
        enabled: Boolean = true
    ): Result<Unit> {
        val now = System.currentTimeMillis()
        return if (session is ActiveSession.GoogleUser) {
            cloud.upsertMemory(session.uid, memoryId, category, content, enabled)
        } else {
            runCatching {
                dao.upsertMemory(
                    LocalMemoryEntity(
                        id = memoryId ?: newId(),
                        ownerKey = ownerKeyFor(session),
                        category = category.trim().ifBlank { "Preference" }.take(40),
                        content = content.trim().take(500),
                        enabled = enabled,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    suspend fun deleteMemory(session: ActiveSession, memoryId: String): Result<Unit> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.deleteMemory(session.uid, memoryId)
        } else {
            runCatching { dao.deleteMemory(memoryId, ownerKeyFor(session)) }
        }
    }

    // --- Projects ---
    fun observeProjects(session: ActiveSession): Flow<List<ProjectModel>> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.observeProjects(session.uid).map { list ->
                list.map {
                    ProjectModel(
                        id = it.id,
                        name = it.name,
                        description = it.description,
                        instructions = it.instructions,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
        } else {
            dao.observeProjects(ownerKeyFor(session)).map { list ->
                list.map { ProjectModel(it.id, it.name, it.description, it.instructions, it.updatedAtMillis) }
            }
        }
    }

    suspend fun upsertProject(
        session: ActiveSession,
        projectId: String? = null,
        name: String,
        description: String,
        instructions: String
    ): Result<String> {
        val now = System.currentTimeMillis()
        return if (session is ActiveSession.GoogleUser) {
            cloud.upsertProject(session.uid, projectId, name, description, instructions)
        } else {
            runCatching {
                val id = projectId ?: newId()
                dao.upsertProject(
                    LocalProjectEntity(
                        id = id,
                        ownerKey = ownerKeyFor(session),
                        name = name.trim().take(80),
                        description = description.trim().take(500),
                        instructions = instructions.trim().take(4000),
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                id
            }
        }
    }

    suspend fun deleteProject(session: ActiveSession, projectId: String): Result<Unit> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.deleteProject(session.uid, projectId)
        } else {
            runCatching { dao.deleteProject(projectId, ownerKeyFor(session)) }
        }
    }

    // --- Library ---
    fun observeLibrary(session: ActiveSession): Flow<List<LibraryItemModel>> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.observeLibrary(session.uid).map { list ->
                list.map {
                    LibraryItemModel(
                        id = it.id,
                        title = it.title,
                        itemType = it.itemType,
                        prompt = it.prompt,
                        localPath = it.localPath,
                        favorite = it.favorite,
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
        } else {
            dao.observeLibrary(ownerKeyFor(session)).map { list ->
                list.map {
                    LibraryItemModel(it.id, it.title, it.itemType, it.prompt, it.localPath, it.favorite, it.createdAtMillis)
                }
            }
        }
    }

    suspend fun saveGeneratedBitmapToLibrary(
        session: ActiveSession,
        bitmap: Bitmap,
        prompt: String
    ): Result<LibraryItemModel> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "icom_library").apply { mkdirs() }
            val itemId = newId()
            val file = File(dir, "icom_$itemId.png")
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val now = System.currentTimeMillis()
            val title = prompt.trim().take(60).ifBlank { "I.COM Artwork" }
            if (session is ActiveSession.GoogleUser) {
                cloud.addLibraryItem(session.uid, itemId, title, "IMAGE", prompt, file.absolutePath, false)
            } else {
                dao.upsertLibraryItem(
                    LocalLibraryItemEntity(
                        id = itemId,
                        ownerKey = ownerKeyFor(session),
                        title = title,
                        itemType = "IMAGE",
                        prompt = prompt.take(1000),
                        localPath = file.absolutePath,
                        favorite = false,
                        createdAtMillis = now
                    )
                )
            }
            LibraryItemModel(itemId, title, "IMAGE", prompt, file.absolutePath, false, now)
        }
    }

    suspend fun toggleLibraryFavorite(session: ActiveSession, item: LibraryItemModel): Result<Unit> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.toggleLibraryFavorite(session.uid, item.id, !item.favorite)
        } else {
            runCatching {
                dao.upsertLibraryItem(
                    LocalLibraryItemEntity(
                        id = item.id,
                        ownerKey = ownerKeyFor(session),
                        title = item.title,
                        itemType = item.itemType,
                        prompt = item.prompt,
                        localPath = item.localPath,
                        favorite = !item.favorite,
                        createdAtMillis = item.createdAtMillis
                    )
                )
            }
        }
    }

    suspend fun deleteLibraryItem(session: ActiveSession, itemId: String): Result<Unit> {
        return if (session is ActiveSession.GoogleUser) {
            cloud.deleteLibraryItem(session.uid, itemId)
        } else {
            runCatching { dao.deleteLibraryItem(itemId, ownerKeyFor(session)) }
        }
    }

    suspend fun clearAllLocalHistory(session: ActiveSession) {
        if (session !is ActiveSession.GoogleUser) {
            val key = ownerKeyFor(session)
            dao.clearMessages(key)
            dao.clearConversations(key)
        }
    }

    suspend fun exportLocalDataJson(
        conversations: List<ConversationModel>,
        memories: List<MemoryModel>,
        projects: List<ProjectModel>
    ): String {
        val root = JSONObject()
        root.put("platform", "I.COM by INDRIVENT")
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("conversations", JSONArray(conversations.map {
            JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("lastMessagePreview", it.lastMessagePreview)
            }
        }))
        root.put("memories", JSONArray(memories.map {
            JSONObject().apply {
                put("category", it.category)
                put("content", it.content)
                put("enabled", it.enabled)
            }
        }))
        root.put("projects", JSONArray(projects.map {
            JSONObject().apply {
                put("name", it.name)
                put("description", it.description)
                put("instructions", it.instructions)
            }
        }))
        return root.toString(2)
    }

    suspend fun checkAndConsumePromptQuota(isPro: Boolean): Boolean {
        if (isPro) return true
        return preferences.recordFreeTierUsage()
    }
}
