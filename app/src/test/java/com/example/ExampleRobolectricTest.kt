package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.PasswordHasher
import com.example.data.local.AppPreferences
import com.example.data.local.IcomDatabase
import com.example.data.local.LocalConversationEntity
import com.example.data.local.LocalIndriventAccountEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: IcomDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, IcomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appName_matchesOfficialIcomBranding() {
        assertEquals("I.COM", context.getString(R.string.app_name))
    }

    @Test
    fun passwordHasher_hashesAndVerifiesWithPbkdf2() {
        val secret = "Indrivent#2026!Secure".toCharArray()
        val stored = PasswordHasher.hashSecret(secret)
        assertTrue(stored.startsWith("pbkdf2_sha256$"))
        assertFalse(stored.contains("Indrivent#2026!Secure"))
        assertTrue(PasswordHasher.verifySecret("Indrivent#2026!Secure".toCharArray(), stored))
        assertFalse(PasswordHasher.verifySecret("wrong-password".toCharArray(), stored))
    }

    @Test
    fun roomDao_isolatesGuestAndIndriventSessions() = runBlocking {
        val dao = db.icomDao()
        val acc = LocalIndriventAccountEntity(
            accountId = "acc_1",
            indriventId = "ahmed_1024",
            username = "ahmed_dz",
            firstName = "أحمد",
            lastName = "",
            bio = "Android Dev",
            avatarUri = "",
            passwordHash = PasswordHasher.hashSecret("MyStrongPass!99".toCharArray()),
            recoveryCodeHash = PasswordHasher.hashSecret("IND-AAAA-BBBB-CCCC-DDDD".toCharArray()),
            createdAtMillis = 1000L
        )
        dao.upsertAccount(acc)
        assertEquals(1, dao.countByUsername("AHMED_DZ"))
        assertNotEquals(null, dao.findAccountByUsernameOrId("ahmed_1024"))

        dao.upsertConversation(
            LocalConversationEntity("c_guest", "guest", "Guest Chat", "", "hi", 10L, 10L)
        )
        dao.upsertConversation(
            LocalConversationEntity("c_user", "indrivent:acc_1", "Account Chat", "", "hello", 20L, 20L)
        )

        val guestChats = dao.observeConversations("guest").first()
        val userChats = dao.observeConversations("indrivent:acc_1").first()
        assertEquals(listOf("c_guest"), guestChats.map { it.id })
        assertEquals(listOf("c_user"), userChats.map { it.id })
    }

    @Test
    fun appPreferences_tracksExplicitLogoutAndGuestMessages() = runBlocking {
        val prefs = AppPreferences(context)
        val initial = prefs.preferencesFlow.first()
        assertFalse(initial.hasExplicitlyLoggedOut)

        prefs.incrementGuestMessageCount()
        prefs.setExplicitLoggedOut(true)
        val afterLogout = prefs.preferencesFlow.first()
        assertEquals(1, afterLogout.guestMessagesSent)
        assertTrue(afterLogout.hasExplicitlyLoggedOut)

        prefs.setActiveIndriventAccountId("acc_1")
        val afterLogin = prefs.preferencesFlow.first()
        assertEquals("acc_1", afterLogin.activeIndriventAccountId)
        assertFalse(afterLogin.hasExplicitlyLoggedOut)
    }
}
