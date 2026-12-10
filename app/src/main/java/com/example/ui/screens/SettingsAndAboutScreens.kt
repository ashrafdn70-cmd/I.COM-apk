package com.example.ui.screens

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Assistant
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.OfficialAssetRegistry
import com.example.data.auth.ActiveSession
import com.example.data.local.AccentOption
import com.example.data.local.AppLanguage
import com.example.data.local.BackgroundThemeOption
import com.example.data.local.ResponseStyle
import com.example.data.local.UserPreferencesState
import com.example.data.local.VoicePersona
import com.example.ui.theme.LocalIcomPalette
import kotlinx.coroutines.launch
import java.io.File

enum class SettingsSubpage(val title: String) {
    HUB("الإعدادات • Settings"),
    PERSONALIZATION("التخصيص • Personalization"),
    VOICE("الصوت • Voice"),
    NOTIFICATIONS("الإشعارات • Notifications"),
    SECURITY_PRIVACY("الأمان والخصوصية • Security & Privacy"),
    STORAGE("التخزين • Storage"),
    ASSISTANT("المساعد الافتراضي • Assistant"),
    PRIVACY_TERMS("سياسة الخصوصية والشروط")
}

@Composable
fun SettingsHubScreen(
    initialSubpage: SettingsSubpage = SettingsSubpage.HUB,
    session: ActiveSession,
    prefs: UserPreferencesState,
    libraryCount: Int,
    conversationCount: Int,
    onBack: () -> Unit,
    onSelectAccent: (AccentOption) -> Unit,
    onSelectBackground: (BackgroundThemeOption) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectStyle: (ResponseStyle) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onVoiceSettingsChange: (Boolean, Float, VoicePersona) -> Unit,
    onTestVoice: () -> Unit,
    onNotificationSettingsChange: (usageAlerts: Boolean, subscriptionAlerts: Boolean, updates: Boolean) -> Unit,
    onPickOfficialAsset: (slotId: String, Uri?) -> Unit,
    onExportData: suspend () -> String,
    onClearHistory: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenAboutIcom: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenVoiceMode: () -> Unit,
    onNotify: (String) -> Unit
) {
    var activeSubpage by remember(initialSubpage) { mutableStateOf(initialSubpage) }

    BackHandler {
        if (activeSubpage != SettingsSubpage.HUB && initialSubpage == SettingsSubpage.HUB) {
            activeSubpage = SettingsSubpage.HUB
        } else {
            onBack()
        }
    }

    val palette = LocalIcomPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (activeSubpage != SettingsSubpage.HUB && initialSubpage == SettingsSubpage.HUB) {
                    activeSubpage = SettingsSubpage.HUB
                } else {
                    onBack()
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text(activeSubpage.title, color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (activeSubpage) {
            SettingsSubpage.HUB -> {
                SettingsCategoryHeader("الحساب والتخصيص • Account & Experience")
                SettingsHubRow(
                    icon = Icons.Default.Person,
                    title = "الحساب • Account",
                    subtitle = when (session) {
                        is ActiveSession.GoogleUser -> session.displayName ?: session.email ?: "Google Account"
                        is ActiveSession.IndriventUser -> "${session.account.firstName} (@${session.account.username})"
                        ActiveSession.Guest -> "Guest Mode — Sign in or create an INDRIVENT account"
                    },
                    onClick = onOpenAccount
                )
                SettingsHubRow(
                    icon = Icons.Default.Tune,
                    title = "التخصيص • Personalization",
                    subtitle = "${prefs.language.displayName} • ${prefs.responseStyle.labelAr} • ${prefs.accent.labelAr}",
                    onClick = { activeSubpage = SettingsSubpage.PERSONALIZATION }
                )
                SettingsHubRow(
                    icon = Icons.Default.Psychology,
                    title = "الذاكرة • Memory",
                    subtitle = if (prefs.memoryEnabled) "Active across sessions" else "Paused",
                    onClick = onOpenMemory
                )
                SettingsHubRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = "الصوت • Voice",
                    subtitle = "${prefs.voicePersona.labelAr} • ${String.format("%.1fx", prefs.voiceSpeed)}",
                    onClick = { activeSubpage = SettingsSubpage.VOICE }
                )

                Spacer(modifier = Modifier.height(14.dp))
                SettingsCategoryHeader("النظام والبيانات • System & Privacy")
                SettingsHubRow(
                    icon = Icons.Default.Notifications,
                    title = "الإشعارات • Notifications",
                    subtitle = "Usage alerts, subscription & updates",
                    onClick = { activeSubpage = SettingsSubpage.NOTIFICATIONS }
                )
                SettingsHubRow(
                    icon = Icons.Default.Security,
                    title = "الأمان والخصوصية • Security & Privacy",
                    subtitle = "Session security, JSON export & data deletion",
                    onClick = { activeSubpage = SettingsSubpage.SECURITY_PRIVACY }
                )
                SettingsHubRow(
                    icon = Icons.Default.Storage,
                    title = "التخزين • Storage",
                    subtitle = "$libraryCount images/assets • $conversationCount chats",
                    onClick = { activeSubpage = SettingsSubpage.STORAGE }
                )
                SettingsHubRow(
                    icon = Icons.Default.Assistant,
                    title = "المساعد الافتراضي • Assistant",
                    subtitle = "استبدال Gemini بـ I.COM",
                    onClick = { activeSubpage = SettingsSubpage.ASSISTANT }
                )

                Spacer(modifier = Modifier.height(14.dp))
                SettingsCategoryHeader("الباقات والمعلومات • Plans & Legal")
                SettingsHubRow(
                    icon = Icons.Default.WorkspacePremium,
                    title = "الاشتراكات • Subscriptions",
                    subtitle = "Free (24/day) & I.COM Pro plans",
                    onClick = onOpenSubscriptions
                )
                SettingsHubRow(
                    icon = Icons.Default.Info,
                    title = "حول I.COM • About & Legal",
                    subtitle = "APK download, Privacy Policy & Terms",
                    onClick = onOpenAboutIcom
                )
            }

            SettingsSubpage.PERSONALIZATION -> {
                PersonalizationSubpageContent(
                    prefs = prefs,
                    onSelectAccent = onSelectAccent,
                    onSelectBackground = onSelectBackground,
                    onSelectLanguage = onSelectLanguage,
                    onSelectStyle = onSelectStyle,
                    onToggleMemory = onToggleMemory,
                    onPickOfficialAsset = onPickOfficialAsset,
                    onOpenMemory = onOpenMemory
                )
            }

            SettingsSubpage.VOICE -> {
                VoiceSettingsSubpageContent(
                    prefs = prefs,
                    onSelectLanguage = onSelectLanguage,
                    onVoiceSettingsChange = onVoiceSettingsChange,
                    onTestVoice = onTestVoice,
                    onOpenVoiceMode = onOpenVoiceMode
                )
            }

            SettingsSubpage.NOTIFICATIONS -> {
                NotificationsSubpageContent(
                    prefs = prefs,
                    onNotificationSettingsChange = onNotificationSettingsChange
                )
            }

            SettingsSubpage.SECURITY_PRIVACY -> {
                SecurityPrivacySubpageContent(
                    session = session,
                    onExportData = onExportData,
                    onClearHistory = onClearHistory,
                    onOpenPrivacyTerms = { activeSubpage = SettingsSubpage.PRIVACY_TERMS },
                    onNotify = onNotify
                )
            }

            SettingsSubpage.STORAGE -> {
                StorageSubpageContent(
                    libraryCount = libraryCount,
                    conversationCount = conversationCount,
                    onOpenLibrary = onOpenLibrary,
                    onNotify = onNotify
                )
            }

            SettingsSubpage.ASSISTANT -> {
                AssistantSubpageContent(onOpenVoiceMode = onOpenVoiceMode)
            }

            SettingsSubpage.PRIVACY_TERMS -> {
                PrivacyAndTermsContent()
            }
        }
    }
}

@Composable
private fun SettingsCategoryHeader(text: String) {
    val palette = LocalIcomPalette.current
    Text(
        text = text,
        color = palette.accent,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalIcomPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                    Text(subtitle, color = palette.textMuted, fontSize = 12.sp)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textMuted)
        }
    }
}

@Composable
private fun PersonalizationSubpageContent(
    prefs: UserPreferencesState,
    onSelectAccent: (AccentOption) -> Unit,
    onSelectBackground: (BackgroundThemeOption) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectStyle: (ResponseStyle) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onPickOfficialAsset: (slotId: String, Uri?) -> Unit,
    onOpenMemory: () -> Unit
) {
    val palette = LocalIcomPalette.current
    var activeSlotId by remember { mutableStateOf<String?>(null) }
    val assetPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = activeSlotId
        if (slot != null && uri != null) {
            onPickOfficialAsset(slot, uri)
        }
        activeSlotId = null
    }

    SettingsCategoryHeader("اللغة • Language")
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { lang ->
            FilterChip(selected = prefs.language == lang, onClick = { onSelectLanguage(lang) }, label = { Text(lang.displayName) })
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    SettingsCategoryHeader("طريقة الاستخدام • Response Style")
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ResponseStyle.entries.forEach { style ->
            FilterChip(
                selected = prefs.responseStyle == style,
                onClick = { onSelectStyle(style) },
                label = { Text("${style.labelAr} (${style.label})") }
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    SettingsCategoryHeader("لون التميّز • Accent Color")
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AccentOption.entries.forEach { acc ->
            FilterChip(
                selected = prefs.accent == acc,
                onClick = { onSelectAccent(acc) },
                label = { Text(acc.labelAr) }
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    SettingsCategoryHeader("لون الخلفية • Background")
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BackgroundThemeOption.entries.forEach { bg ->
            FilterChip(
                selected = prefs.backgroundTheme == bg,
                onClick = { onSelectBackground(bg) },
                label = { Text(bg.labelAr) }
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    SettingsCategoryHeader("الذاكرة • Long-Term Memory")
    Surface(color = palette.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.border)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("تفعيل ذاكرة I.COM", color = palette.textPrimary)
                Switch(checked = prefs.memoryEnabled, onCheckedChange = onToggleMemory)
            }
            OutlinedButton(onClick = onOpenMemory, modifier = Modifier.fillMaxWidth()) {
                Text("إدارة الذكريات المحفوظة", color = palette.textPrimary)
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    SettingsCategoryHeader("مكتبة الشعارات الرسمية (INDRIVENT / BLACK.md / VYORA)")
    val slots = OfficialAssetRegistry.resolveAll(prefs.blackMdAssetUri, prefs.vyoraAssetUri)
        .filter { it.id == "black_md_slot" || it.id == "vyora_slot" }
    slots.forEach { slot ->
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(slot.brand, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Text(
                        if (slot.customUri.isNullOrBlank()) "لم يتم إرفاق الشعار الرسمي بعد" else "تم حفظ الشعار الرسمي",
                        color = palette.textMuted,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(onClick = {
                    activeSlotId = slot.id
                    assetPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("اختيار صورة", color = palette.accent) }
            }
        }
    }
}

@Composable
private fun VoiceSettingsSubpageContent(
    prefs: UserPreferencesState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onVoiceSettingsChange: (Boolean, Float, VoicePersona) -> Unit,
    onTestVoice: () -> Unit,
    onOpenVoiceMode: () -> Unit
) {
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> micGranted = granted }

    Surface(color = palette.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.border)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("تشغيل الرد الصوتي تلقائياً", color = palette.textPrimary)
                Switch(checked = prefs.voiceAutoSpeak, onCheckedChange = {
                    onVoiceSettingsChange(it, prefs.voiceSpeed, prefs.voicePersona)
                })
            }

            Text("لغة الصوت • Voice Language", color = palette.textMuted, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(selected = prefs.language == lang, onClick = { onSelectLanguage(lang) }, label = { Text(lang.displayName) })
                }
            }

            Text("نبرة الصوت: ${prefs.voicePersona.labelAr}", color = palette.textMuted, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoicePersona.entries.forEach { persona ->
                    FilterChip(
                        selected = prefs.voicePersona == persona,
                        onClick = { onVoiceSettingsChange(prefs.voiceAutoSpeak, prefs.voiceSpeed, persona) },
                        label = { Text(persona.labelAr) }
                    )
                }
            }

            Text("سرعة النطق: ${String.format("%.1fx", prefs.voiceSpeed)}", color = palette.textMuted, fontSize = 12.sp)
            Slider(
                value = prefs.voiceSpeed,
                onValueChange = { onVoiceSettingsChange(prefs.voiceAutoSpeak, it, prefs.voicePersona) },
                valueRange = 0.6f..1.6f
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onTestVoice, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اختبار الصوت", color = palette.textPrimary)
                }
                Button(
                    onClick = onOpenVoiceMode,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فتح المحادثة الصوتية")
                }
            }

            HorizontalDivider(color = palette.border)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إذن الميكروفون", color = palette.textPrimary, fontWeight = FontWeight.Medium)
                    Text(if (micGranted) "ممنوح وجاهز للاستخدام" else "غير ممنوح بعد", color = palette.textMuted, fontSize = 12.sp)
                }
                if (!micGranted) {
                    OutlinedButton(onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                        Text("السماح", color = palette.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsSubpageContent(
    prefs: UserPreferencesState,
    onNotificationSettingsChange: (Boolean, Boolean, Boolean) -> Unit
) {
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    var postGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> postGranted = granted }

    Surface(color = palette.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.border)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("حالة إذن إشعارات Android", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text(if (postGranted) "الإشعارات مسموح بها" else "يلزم منح الإذن لإرسال التنبيهات", color = palette.textMuted, fontSize = 12.sp)
                }
                if (!postGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(onClick = { notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("تفعيل الإذن", color = palette.accent)
                    }
                }
            }
            HorizontalDivider(color = palette.border)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("تنبيهات الاستهلاك والحد اليومي", color = palette.textPrimary)
                    Text("إشعار عند اقتراب انتهاء حد Free أو إعادة تعيينه", color = palette.textMuted, fontSize = 12.sp)
                }
                Switch(
                    checked = prefs.notifyUsageAlerts,
                    onCheckedChange = { onNotificationSettingsChange(it, prefs.notifySubscriptionAlerts, prefs.notifyUpdates) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إشعارات الاشتراك والباقة", color = palette.textPrimary)
                    Text("تحديثات حالة Pro وتجديد الباقات", color = palette.textMuted, fontSize = 12.sp)
                }
                Switch(
                    checked = prefs.notifySubscriptionAlerts,
                    onCheckedChange = { onNotificationSettingsChange(prefs.notifyUsageAlerts, it, prefs.notifyUpdates) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("تحديثات I.COM من INDRIVENT", color = palette.textPrimary)
                    Text("إصدارات APK الجديدة والميزات القادمة", color = palette.textMuted, fontSize = 12.sp)
                }
                Switch(
                    checked = prefs.notifyUpdates,
                    onCheckedChange = { onNotificationSettingsChange(prefs.notifyUsageAlerts, prefs.notifySubscriptionAlerts, it) }
                )
            }
        }
    }
}

@Composable
private fun SecurityPrivacySubpageContent(
    session: ActiveSession,
    onExportData: suspend () -> String,
    onClearHistory: () -> Unit,
    onOpenPrivacyTerms: () -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = palette.surface,
            title = { Text("تأكيد مسح سجل المحادثات", color = palette.textPrimary) },
            text = { Text("سيتم حذف جميع المحادثات في الجلسة الحالية نهائياً ولا يمكن التراجع.", color = palette.textMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) { Text("حذف الكل") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("إلغاء") } }
        )
    }

    Surface(color = palette.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.border)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("حالة الجلسة الحالية", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            val sessionDesc = when (session) {
                is ActiveSession.GoogleUser -> "جلسة Google موثّقة عبر Credential Manager وFirebase Auth مع App Check."
                is ActiveSession.IndriventUser -> "جلسة INDRIVENT محمية بتجزئة كلمة المرور (PBKDF2-SHA256) ومفصولة عن الزوار."
                ActiveSession.Guest -> "وضع الزائر (Guest Mode): محفوظ محلياً على جهازك فقط ولا يتم ربطه بأي حساب."
            }
            Text(sessionDesc, color = palette.textPrimary, fontSize = 13.sp, lineHeight = 19.sp)
            HorizontalDivider(color = palette.border)
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val json = onExportData()
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(share, "Export I.COM Data JSON"))
                        onNotify("تم تجهيز ملف البيانات JSON للمشاركة")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("تصدير بياناتك (JSON)", color = palette.textPrimary) }

            OutlinedButton(
                onClick = { confirmClear = true },
                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) { Text("حذف جميع المحادثات", color = Color(0xFFF87171)) }

            TextButton(onClick = onOpenPrivacyTerms, modifier = Modifier.fillMaxWidth()) {
                Text("قراءة سياسة الخصوصية وشروط الاستخدام", color = palette.accent)
            }
        }
    }
}

@Composable
private fun StorageSubpageContent(
    libraryCount: Int,
    conversationCount: Int,
    onOpenLibrary: () -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }

    val (libraryBytes, cacheBytes, dbBytes) = remember(refreshTick) {
        val libDir = File(context.filesDir, "icom_library")
        val libSize = dirBytes(libDir)
        val cacheSize = dirBytes(context.cacheDir)
        val dbFile = context.getDatabasePath("icom_local_db")
        val dbSize = if (dbFile.exists()) dbFile.length() else 0L
        Triple(libSize, cacheSize, dbSize)
    }

    Surface(color = palette.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.border)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StorageStatRow("الصور والملفات المحفوظة ($libraryCount)", formatBytes(libraryBytes))
            StorageStatRow("قاعدة البيانات المحلية ($conversationCount محادثة)", formatBytes(dbBytes))
            StorageStatRow("الذاكرة المؤقتة (Cache)", formatBytes(cacheBytes))
            HorizontalDivider(color = palette.border)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
                        refreshTick++
                        onNotify("تم تنظيف الملفات المؤقتة بنجاح")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مسح المؤقت", color = palette.textPrimary)
                }
                Button(
                    onClick = onOpenLibrary,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.weight(1f)
                ) { Text("فتح المكتبة") }
            }
        }
    }
}

@Composable
private fun StorageStatRow(label: String, value: String) {
    val palette = LocalIcomPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = palette.textPrimary, fontSize = 13.5.sp)
        Text(value, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
    }
}

private fun dirBytes(file: File?): Long {
    if (file == null || !file.exists()) return 0L
    if (file.isFile) return file.length()
    return file.listFiles()?.sumOf { dirBytes(it) } ?: 0L
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
    else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
}

@Composable
private fun AssistantSubpageContent(onOpenVoiceMode: () -> Unit) {
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    var showAssistantDialog by remember { mutableStateOf(false) }

    val isAssistantDefault = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val rm = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
                rm.isRoleHeld(RoleManager.ROLE_ASSISTANT)
            }.getOrDefault(false)
        } else false
    }

    if (showAssistantDialog) {
        AlertDialog(
            onDismissRequest = { showAssistantDialog = false },
            containerColor = palette.surface,
            title = { Text("استبدال Gemini بـ I.COM", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "عند الموافقة، سيفتح النظام إعدادات المساعد الرقمي الرسمية في Android لتعيين I.COM كمساعد افتراضي للجهاز. يمكنك الرجوع في أي وقت من نفس الإعدادات.",
                    color = palette.textMuted,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAssistantDialog = false
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                        }.onFailure {
                            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("فتح إعدادات Android") }
            },
            dismissButton = { TextButton(onClick = { showAssistantDialog = false }) { Text("إلغاء") } }
        )
    }

    Surface(color = palette.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.border)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Assistant, contentDescription = null, tint = palette.accent, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("المساعد الرقمي على Android", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        if (isAssistantDefault) "الحالة: I.COM هو المساعد الافتراضي" else "الحالة: غير معيّن كمساعد افتراضي بعد",
                        color = if (isAssistantDefault) Color(0xFF4ADE80) else palette.textMuted,
                        fontSize = 12.sp
                    )
                }
            }
            Text(
                "طرق الاستدعاء المدعومة:\n• الضغط المطوّل على زر الطاقة أو السحب من زاوية الشاشة (ACTION_ASSIST)\n• فتح وضع المحادثة الصوتية مباشرة من داخل التطبيق",
                color = palette.textMuted,
                fontSize = 12.5.sp,
                lineHeight = 19.sp
            )
            Button(
                onClick = { showAssistantDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                modifier = Modifier.fillMaxWidth().testTag("replace_gemini_button")
            ) { Text("استبدال Gemini بـ I.COM") }
            OutlinedButton(onClick = onOpenVoiceMode, modifier = Modifier.fillMaxWidth()) {
                Text("تجربة المساعد الصوتي الآن", color = palette.textPrimary)
            }
        }
    }
}
