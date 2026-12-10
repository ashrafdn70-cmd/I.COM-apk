package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "indrivent_accounts")
data class LocalIndriventAccountEntity(
    @PrimaryKey val accountId: String,
    val indriventId: String,
    val username: String,
    val firstName: String,
    val lastName: String,
    val bio: String,
    val avatarUri: String,
    val passwordHash: String,
    val recoveryCodeHash: String,
    val createdAtMillis: Long
)

@Entity(tableName = "conversations")
data class LocalConversationEntity(
    @PrimaryKey val id: String,
    val ownerKey: String,
    val title: String,
    val projectId: String,
    val lastMessagePreview: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "messages")
data class LocalMessageEntity(
    @PrimaryKey val id: String,
    val ownerKey: String,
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

@Entity(tableName = "feedback_entries")
data class LocalFeedbackEntity(
    @PrimaryKey val id: String,
    val ownerKey: String,
    val conversationId: String,
    val messageId: String,
    val rating: String, // "LIKE" or "DISLIKE"
    val complaint: String,
    val explanation: String,
    val createdAtMillis: Long
)

@Entity(tableName = "memories")
data class LocalMemoryEntity(
    @PrimaryKey val id: String,
    val ownerKey: String,
    val category: String,
    val content: String,
    val enabled: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "projects")
data class LocalProjectEntity(
    @PrimaryKey val id: String,
    val ownerKey: String,
    val name: String,
    val description: String,
    val instructions: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "library_items")
data class LocalLibraryItemEntity(
    @PrimaryKey val id: String,
    val ownerKey: String,
    val title: String,
    val itemType: String,
    val prompt: String,
    val localPath: String,
    val favorite: Boolean,
    val createdAtMillis: Long
)

@Dao
interface IcomDao {
    // Accounts
    @Query("SELECT * FROM indrivent_accounts WHERE accountId = :accountId LIMIT 1")
    suspend fun getAccountById(accountId: String): LocalIndriventAccountEntity?

    @Query("SELECT * FROM indrivent_accounts WHERE LOWER(username) = LOWER(:username) OR LOWER(indriventId) = LOWER(:username) LIMIT 1")
    suspend fun findAccountByUsernameOrId(username: String): LocalIndriventAccountEntity?

    @Query("SELECT COUNT(*) FROM indrivent_accounts WHERE LOWER(username) = LOWER(:username)")
    suspend fun countByUsername(username: String): Int

    @Upsert
    suspend fun upsertAccount(account: LocalIndriventAccountEntity)

    @Query("DELETE FROM indrivent_accounts WHERE accountId = :accountId")
    suspend fun deleteAccount(accountId: String)

    // Conversations
    @Query("SELECT * FROM conversations WHERE ownerKey = :ownerKey ORDER BY updatedAtMillis DESC")
    fun observeConversations(ownerKey: String): Flow<List<LocalConversationEntity>>

    @Upsert
    suspend fun upsertConversation(conversation: LocalConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id AND ownerKey = :ownerKey")
    suspend fun deleteConversation(id: String, ownerKey: String)

    @Query("DELETE FROM conversations WHERE ownerKey = :ownerKey")
    suspend fun clearConversations(ownerKey: String)

    // Messages
    @Query("SELECT * FROM messages WHERE ownerKey = :ownerKey AND conversationId = :conversationId ORDER BY createdAtMillis ASC")
    fun observeMessages(ownerKey: String, conversationId: String): Flow<List<LocalMessageEntity>>

    @Query("SELECT * FROM messages WHERE ownerKey = :ownerKey AND conversationId = :conversationId ORDER BY createdAtMillis ASC")
    suspend fun getMessagesOnce(ownerKey: String, conversationId: String): List<LocalMessageEntity>

    @Upsert
    suspend fun upsertMessage(message: LocalMessageEntity)

    @Query("DELETE FROM messages WHERE ownerKey = :ownerKey AND conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(ownerKey: String, conversationId: String)

    @Query("DELETE FROM messages WHERE ownerKey = :ownerKey AND id = :messageId")
    suspend fun deleteMessage(ownerKey: String, messageId: String)

    @Query("DELETE FROM messages WHERE ownerKey = :ownerKey")
    suspend fun clearMessages(ownerKey: String)

    // Memories
    @Query("SELECT * FROM memories WHERE ownerKey = :ownerKey ORDER BY updatedAtMillis DESC")
    fun observeMemories(ownerKey: String): Flow<List<LocalMemoryEntity>>

    @Query("SELECT * FROM memories WHERE ownerKey = :ownerKey AND enabled = 1 ORDER BY updatedAtMillis DESC")
    suspend fun getEnabledMemoriesOnce(ownerKey: String): List<LocalMemoryEntity>

    @Upsert
    suspend fun upsertMemory(memory: LocalMemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id AND ownerKey = :ownerKey")
    suspend fun deleteMemory(id: String, ownerKey: String)

    @Query("DELETE FROM memories WHERE ownerKey = :ownerKey")
    suspend fun clearMemories(ownerKey: String)

    // Projects
    @Query("SELECT * FROM projects WHERE ownerKey = :ownerKey ORDER BY updatedAtMillis DESC")
    fun observeProjects(ownerKey: String): Flow<List<LocalProjectEntity>>

    @Upsert
    suspend fun upsertProject(project: LocalProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id AND ownerKey = :ownerKey")
    suspend fun deleteProject(id: String, ownerKey: String)

    @Query("DELETE FROM projects WHERE ownerKey = :ownerKey")
    suspend fun clearProjects(ownerKey: String)

    // Library
    @Query("SELECT * FROM library_items WHERE ownerKey = :ownerKey ORDER BY createdAtMillis DESC")
    fun observeLibrary(ownerKey: String): Flow<List<LocalLibraryItemEntity>>

    @Upsert
    suspend fun upsertLibraryItem(item: LocalLibraryItemEntity)

    @Query("DELETE FROM library_items WHERE id = :id AND ownerKey = :ownerKey")
    suspend fun deleteLibraryItem(id: String, ownerKey: String)

    @Query("DELETE FROM library_items WHERE ownerKey = :ownerKey")
    suspend fun clearLibrary(ownerKey: String)

    // Feedback
    @Query("SELECT * FROM feedback_entries WHERE ownerKey = :ownerKey")
    fun observeFeedback(ownerKey: String): Flow<List<LocalFeedbackEntity>>

    @Query("SELECT * FROM feedback_entries WHERE ownerKey = :ownerKey AND messageId = :messageId LIMIT 1")
    suspend fun getFeedbackForMessage(ownerKey: String, messageId: String): LocalFeedbackEntity?

    @Upsert
    suspend fun upsertFeedback(feedback: LocalFeedbackEntity)
}

@Database(
    entities = [
        LocalIndriventAccountEntity::class,
        LocalConversationEntity::class,
        LocalMessageEntity::class,
        LocalMemoryEntity::class,
        LocalProjectEntity::class,
        LocalLibraryItemEntity::class,
        LocalFeedbackEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class IcomDatabase : RoomDatabase() {
    abstract fun icomDao(): IcomDao

    companion object {
        @Volatile
        private var INSTANCE: IcomDatabase? = null

        fun getInstance(context: Context): IcomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IcomDatabase::class.java,
                    "icom_local_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
