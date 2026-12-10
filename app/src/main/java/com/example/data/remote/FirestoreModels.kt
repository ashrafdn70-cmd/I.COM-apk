package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarUri: String = "",
    val plan: String = "FREE",
    val dailyPromptCount: Long = 0L,
    val cooldownUntilMillis: Long = 0L,
    val indriventId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val projectId: String = "",
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    val attachmentName: String = "",
    val attachmentType: String = "",
    val searchUsed: Boolean = false,
    val reasonUsed: Boolean = false,
    val generatedImagePath: String = "",
    val generatedImagePrompt: String = "",
    val retrievedImagesJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Preference",
    val content: String = "",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val instructions: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLibraryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val itemType: String = "IMAGE",
    val prompt: String = "",
    val localPath: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFeedback(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val messageId: String = "",
    val rating: String = "LIKE",
    val complaint: String = "",
    val explanation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
