package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.icomDataStore by preferencesDataStore(name = "icom_preferences")

enum class AccentOption(val label: String, val labelAr: String) {
    PURPLE("Purple", "البنفسجي"),
    RED("Red", "الأحمر"),
    ORANGE("Orange", "البرتقالي"),
    GREEN("Green", "الأخضر"),
    BLUE("Blue", "الأزرق"),
    WHITE("White", "الأبيض"),
    YELLOW("Yellow", "الأصفر")
}

enum class BackgroundThemeOption(val label: String, val labelAr: String) {
    DEFAULT_BLACK("Default (Black)", "الافتراضي (أسود)"),
    SPACE_NAVY("Space", "فضاء"),
    WHITE("White", "بيضاء")
}

enum class AppLanguage(val code: String, val displayName: String) {
    ARABIC("ar", "العربية"),
    ENGLISH("en", "English"),
    FRENCH("fr", "Français")
}

enum class ResponseStyle(val label: String, val labelAr: String) {
    DEFAULT("Default", "افتراضي"),
    FRIENDLY("Friendly", "ودّي"),
    PROFESSIONAL("Professional", "احترافي"),
    CONCISE("Concise", "مختصر"),
    DETAILED("Detailed", "مفصل")
}

enum class VoicePersona(val label: String, val labelAr: String, val pitch: Float, val rateMultiplier: Float) {
    MAN("Man", "رجل", 0.85f, 0.96f),
    WOMAN("Woman", "امرأة", 1.15f, 1.0f),
    TEEN_BOY("Teen Boy", "مراهق", 1.02f, 1.06f),
    TEEN_GIRL("Teen Girl", "مراهقة", 1.28f, 1.06f)
}

data class UserPreferencesState(
    val accent: AccentOption = AccentOption.PURPLE,
    val backgroundTheme: BackgroundThemeOption = BackgroundThemeOption.DEFAULT_BLACK,
    val language: AppLanguage = AppLanguage.ARABIC,
    val responseStyle: ResponseStyle = ResponseStyle.DEFAULT,
    val memoryEnabled: Boolean = true,
    val voiceAutoSpeak: Boolean = true,
    val voiceSpeed: Float = 1.0f,
    val voicePersona: VoicePersona = VoicePersona.MAN,
    val hasExplicitlyLoggedOut: Boolean = false,
    val activeIndriventAccountId: String? = null,
    val guestMessagesSent: Int = 0,
    val guestPromptDismissed: Boolean = false,
    val dailyPromptCount: Int = 0,
    val lastUsageDayKey: Int = 0,
    val cooldownUntilMillis: Long = 0L,
    val blackMdAssetUri: String? = null,
    val vyoraAssetUri: String? = null,
    val notifyUsageAlerts: Boolean = true,
    val notifySubscriptionAlerts: Boolean = true,
    val notifyUpdates: Boolean = true
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val ACCENT = stringPreferencesKey("accent_option")
        val BACKGROUND = stringPreferencesKey("background_theme")
        val LANGUAGE = stringPreferencesKey("app_language")
        val STYLE = stringPreferencesKey("response_style")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val VOICE_AUTO_SPEAK = booleanPreferencesKey("voice_auto_speak")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PERSONA = stringPreferencesKey("voice_persona")
        val EXPLICIT_LOGOUT = booleanPreferencesKey("explicit_logout")
        val ACTIVE_INDRIVENT_ID = stringPreferencesKey("active_indrivent_id")
        val GUEST_MSG_COUNT = intPreferencesKey("guest_msg_count")
        val GUEST_PROMPT_DISMISSED = booleanPreferencesKey("guest_prompt_dismissed")
        val DAILY_PROMPT_COUNT = intPreferencesKey("daily_prompt_count")
        val LAST_USAGE_DAY_KEY = intPreferencesKey("last_usage_day_key")
        val COOLDOWN_UNTIL = longPreferencesKey("cooldown_until_millis")
        val BLACK_MD_URI = stringPreferencesKey("black_md_asset_uri")
        val VYORA_URI = stringPreferencesKey("vyora_asset_uri")
        val NOTIFY_USAGE = booleanPreferencesKey("notify_usage_alerts")
        val NOTIFY_SUB = booleanPreferencesKey("notify_subscription_alerts")
        val NOTIFY_UPDATES = booleanPreferencesKey("notify_app_updates")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.icomDataStore.data.map { prefs ->
        UserPreferencesState(
            accent = prefs[Keys.ACCENT]?.let { v ->
                AccentOption.entries.firstOrNull { it.name == v }
            } ?: AccentOption.PURPLE,
            backgroundTheme = prefs[Keys.BACKGROUND]?.let { v ->
                BackgroundThemeOption.entries.firstOrNull { it.name == v }
            } ?: BackgroundThemeOption.DEFAULT_BLACK,
            language = prefs[Keys.LANGUAGE]?.let { v ->
                AppLanguage.entries.firstOrNull { it.name == v }
            } ?: AppLanguage.ARABIC,
            responseStyle = prefs[Keys.STYLE]?.let { v ->
                ResponseStyle.entries.firstOrNull { it.name == v }
            } ?: ResponseStyle.DEFAULT,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            voiceAutoSpeak = prefs[Keys.VOICE_AUTO_SPEAK] ?: true,
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
            voicePersona = prefs[Keys.VOICE_PERSONA]?.let { v ->
                VoicePersona.entries.firstOrNull { it.name == v }
            } ?: VoicePersona.MAN,
            hasExplicitlyLoggedOut = prefs[Keys.EXPLICIT_LOGOUT] ?: false,
            activeIndriventAccountId = prefs[Keys.ACTIVE_INDRIVENT_ID]?.takeIf { it.isNotBlank() },
            guestMessagesSent = prefs[Keys.GUEST_MSG_COUNT] ?: 0,
            guestPromptDismissed = prefs[Keys.GUEST_PROMPT_DISMISSED] ?: false,
            dailyPromptCount = prefs[Keys.DAILY_PROMPT_COUNT] ?: 0,
            lastUsageDayKey = prefs[Keys.LAST_USAGE_DAY_KEY] ?: 0,
            cooldownUntilMillis = prefs[Keys.COOLDOWN_UNTIL] ?: 0L,
            blackMdAssetUri = prefs[Keys.BLACK_MD_URI],
            vyoraAssetUri = prefs[Keys.VYORA_URI],
            notifyUsageAlerts = prefs[Keys.NOTIFY_USAGE] ?: true,
            notifySubscriptionAlerts = prefs[Keys.NOTIFY_SUB] ?: true,
            notifyUpdates = prefs[Keys.NOTIFY_UPDATES] ?: true
        )
    }

    suspend fun setAccent(accent: AccentOption) {
        context.icomDataStore.edit { it[Keys.ACCENT] = accent.name }
    }

    suspend fun setBackgroundTheme(theme: BackgroundThemeOption) {
        context.icomDataStore.edit { it[Keys.BACKGROUND] = theme.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.icomDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setResponseStyle(style: ResponseStyle) {
        context.icomDataStore.edit { it[Keys.STYLE] = style.name }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.icomDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun setVoiceSettings(autoSpeak: Boolean, speed: Float, persona: VoicePersona) {
        context.icomDataStore.edit {
            it[Keys.VOICE_AUTO_SPEAK] = autoSpeak
            it[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.6f)
            it[Keys.VOICE_PERSONA] = persona.name
        }
    }

    suspend fun setExplicitLoggedOut(loggedOut: Boolean) {
        context.icomDataStore.edit { it[Keys.EXPLICIT_LOGOUT] = loggedOut }
    }

    suspend fun setActiveIndriventAccountId(accountId: String?) {
        context.icomDataStore.edit {
            if (accountId.isNullOrBlank()) {
                it.remove(Keys.ACTIVE_INDRIVENT_ID)
            } else {
                it[Keys.ACTIVE_INDRIVENT_ID] = accountId
                it[Keys.EXPLICIT_LOGOUT] = false
            }
        }
    }

    suspend fun incrementGuestMessageCount() {
        context.icomDataStore.edit { prefs ->
            prefs[Keys.GUEST_MSG_COUNT] = (prefs[Keys.GUEST_MSG_COUNT] ?: 0) + 1
        }
    }

    suspend fun dismissGuestPrompt() {
        context.icomDataStore.edit { it[Keys.GUEST_PROMPT_DISMISSED] = true }
    }

    suspend fun recordFreeTierUsage(): Boolean {
        val today = currentDayKey()
        val now = System.currentTimeMillis()
        var allowed = true
        context.icomDataStore.edit { prefs ->
            val cooldownUntil = prefs[Keys.COOLDOWN_UNTIL] ?: 0L
            if (cooldownUntil > now) {
                allowed = false
                return@edit
            }
            val savedDay = prefs[Keys.LAST_USAGE_DAY_KEY] ?: 0
            val count = if (savedDay != today || (cooldownUntil in 1..now)) 0 else (prefs[Keys.DAILY_PROMPT_COUNT] ?: 0)
            val nextCount = count + 1
            prefs[Keys.LAST_USAGE_DAY_KEY] = today
            prefs[Keys.DAILY_PROMPT_COUNT] = nextCount
            if (nextCount >= FREE_DAILY_LIMIT) {
                prefs[Keys.COOLDOWN_UNTIL] = now + COOLDOWN_DURATION_MS
            } else {
                prefs[Keys.COOLDOWN_UNTIL] = 0L
            }
        }
        return allowed
    }

    suspend fun setCustomOfficialAsset(slotId: String, uri: String?) {
        context.icomDataStore.edit { prefs ->
            val key = if (slotId == "black_md_slot") Keys.BLACK_MD_URI else Keys.VYORA_URI
            if (uri.isNullOrBlank()) prefs.remove(key) else prefs[key] = uri
        }
    }

    suspend fun setNotificationSettings(usageAlerts: Boolean, subscriptionAlerts: Boolean, updates: Boolean) {
        context.icomDataStore.edit {
            it[Keys.NOTIFY_USAGE] = usageAlerts
            it[Keys.NOTIFY_SUB] = subscriptionAlerts
            it[Keys.NOTIFY_UPDATES] = updates
        }
    }

    private fun currentDayKey(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    companion object {
        const val FREE_DAILY_LIMIT = 24
        const val COOLDOWN_DURATION_MS = ((2 * 60) + 45) * 60 * 1000L // 2h 45m
    }
}
