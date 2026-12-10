package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.apk.ApkExportManager
import com.example.data.apk.ApkPackageInfo
import com.example.data.auth.ActiveSession
import com.example.data.local.AppPreferences
import com.example.data.local.UserPreferencesState
import com.example.data.remote.CloudUserProfile
import com.example.ui.ApkDownloadUiState
import com.example.ui.theme.LocalIcomPalette

@Composable
fun AccountProfileScreen(
    session: ActiveSession,
    cloudProfile: CloudUserProfile?,
    onBack: () -> Unit,
    onSaveProfile: (firstName: String, lastName: String, bio: String, avatarUri: String) -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenCreateAccount: () -> Unit,
    onLogOut: () -> Unit
) {
    BackHandler(onBack = onBack)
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
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("الحساب والملف الشخصي", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (session is ActiveSession.Guest) {
            Surface(color = palette.surface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, palette.border)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Guest Mode Active", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "You can use I.COM right away as a Guest. Sign in with Google or create an INDRIVENT account to save your profile, projects, and memories.",
                        color = palette.textMuted,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = onOpenCreateAccount,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Create an INDRIVENT account") }
                    OutlinedButton(onClick = onOpenSignIn, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign in", color = palette.textPrimary)
                    }
                }
            }
        } else {
            val initialFirst = when (session) {
                is ActiveSession.IndriventUser -> session.account.firstName
                is ActiveSession.GoogleUser -> cloudProfile?.firstName ?: session.displayName?.split(" ")?.firstOrNull().orEmpty()
                ActiveSession.Guest -> ""
            }
            val initialLast = when (session) {
                is ActiveSession.IndriventUser -> session.account.lastName
                is ActiveSession.GoogleUser -> cloudProfile?.lastName.orEmpty()
                ActiveSession.Guest -> ""
            }
            val initialBio = when (session) {
                is ActiveSession.IndriventUser -> session.account.bio
                is ActiveSession.GoogleUser -> cloudProfile?.bio.orEmpty()
                ActiveSession.Guest -> ""
            }
            val initialAvatar = when (session) {
                is ActiveSession.IndriventUser -> session.account.avatarUri
                is ActiveSession.GoogleUser -> cloudProfile?.avatarUri?.ifBlank { session.photoUrl.orEmpty() }.orEmpty()
                ActiveSession.Guest -> ""
            }

            var firstName by remember(initialFirst) { mutableStateOf(initialFirst) }
            var lastName by remember(initialLast) { mutableStateOf(initialLast) }
            var bio by remember(initialBio) { mutableStateOf(initialBio) }
            var avatarUri by remember(initialAvatar) { mutableStateOf(initialAvatar) }

            val photoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri -> if (uri != null) avatarUri = uri.toString() }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(palette.surface)
                        .border(1.5.dp, palette.accent, CircleShape)
                        .clickable { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarUri.isNotBlank()) {
                        AsyncImage(model = avatarUri, contentDescription = "Avatar", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Pick photo", tint = palette.textMuted)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val accountTag = when (session) {
                    is ActiveSession.IndriventUser -> "INDRIVENT ID: ${session.account.indriventId} (@${session.account.username})"
                    is ActiveSession.GoogleUser -> session.email ?: "Google Account"
                    ActiveSession.Guest -> ""
                }
                Text(accountTag, color = palette.textMuted, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("First Name") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Last Name") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biography") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onSaveProfile(firstName, lastName, bio, avatarUri) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("حفظ التعديلات") }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onLogOut,
                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color(0xFFF87171))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log out", color = Color(0xFFF87171), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun SubscriptionsScreen(
    prefs: UserPreferencesState,
    cloudProfile: CloudUserProfile?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current
    val isPro = cloudProfile?.plan == "PRO"
    var showBillingNotice by remember { mutableStateOf(false) }

    if (showBillingNotice) {
        AlertDialog(
            onDismissRequest = { showBillingNotice = false },
            containerColor = palette.surface,
            title = { Text("تأكيد الدفع والاشتراك الحقيقي", color = palette.textPrimary) },
            text = {
                Text(
                    "لضمان الأمان التام وعدم قبول أي بيانات غير صحيحة، يتم تفعيل باقة I.COM Pro حصراً عبر Google Play Billing والتحقق الرسمي من الخادم. لم يتم محاكاة أي عملية دفع وهمية.",
                    color = palette.textMuted,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showBillingNotice = false }) { Text("فهمت", color = palette.accent) }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("الاشتراكات • Free & Pro", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, if (!isPro) palette.accent else palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("I.COM FREE", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("• المحادثات الطويلة والمساعدة العامة\n• سجل المحادثات وذاكرة أساسية\n• حد استخدام يومي: 24 رسالة (يعود بعد ساعتين و45 دقيقة عند اكتماله)", color = palette.textMuted, fontSize = 13.sp)
                val used = prefs.dailyPromptCount.coerceAtMost(AppPreferences.FREE_DAILY_LIMIT)
                Text("الاستخدام اليومي: $used / ${AppPreferences.FREE_DAILY_LIMIT}", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                LinearProgressIndicator(
                    progress = { used.toFloat() / AppPreferences.FREE_DAILY_LIMIT.toFloat() },
                    color = palette.accent,
                    trackColor = palette.border,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, if (isPro) Color(0xFF22C55E) else palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("I.COM PRO", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "• بدون حدود استخدام يومية\n• ذاكرة موسعة وحصص أعلى لتوليد الصور\n• مشاريع أكثر وميزات متقدمة",
                    color = palette.textMuted,
                    fontSize = 13.sp
                )
                HorizontalDivider(color = palette.border)
                Text("الأسعار الرسمية:", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                Text("• $15 / الأسبوع\n• $30 / 6 أشهر\n• $60 / سنة كاملة", color = palette.textPrimary, fontSize = 14.sp)
                Button(
                    onClick = { showBillingNotice = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isPro) "باقتك الحالية: Pro" else "الاشتراك عبر Google Play") }
            }
        }
    }
}

@Composable
fun DiscoverFeaturesScreen(
    onBack: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current
    var query by remember { mutableStateOf("") }

    data class FeatureEntry(val title: String, val desc: String, val available: Boolean, val route: AppRoute? = null)
    val features = remember {
        listOf(
            FeatureEntry("AI Chat (Streaming)", "Multi-turn intelligent Arabic/English/French conversations", true, AppRoute.CHAT),
            FeatureEntry("AI Search & Image Lookup", "Live DuckDuckGo & Wikipedia text/image sources inside replies", true, AppRoute.CHAT),
            FeatureEntry("Advanced Reasoning (Reason)", "Deep structured analytical breakdown", true, AppRoute.CHAT),
            FeatureEntry("Image Generation", "Real AI image synthesis inside Chat & Image Studio", true, AppRoute.IMAGE_STUDIO),
            FeatureEntry("Image & File Understanding", "Analyze photos, PDFs, and code files via +", true, AppRoute.CHAT),
            FeatureEntry("Voice Interaction", "Speech-to-Text & Text-to-Speech cosmic assistant", true, AppRoute.VOICE),
            FeatureEntry("Long-Term Memory", "Remember user facts & preferences across sessions", true, AppRoute.MEMORY),
            FeatureEntry("Projects Workspace", "Isolated workspaces with custom AI instructions", true, AppRoute.PROJECTS),
            FeatureEntry("Library", "Manage generated artwork & saved assets", true, AppRoute.LIBRARY),
            FeatureEntry("Create Your Game", "Interactive AI game creation studio", false, null),
            FeatureEntry("Video Generation", "AI cinematic video synthesis", false, null),
            FeatureEntry("AI Agents", "Autonomous multi-step background workflows", false, null)
        )
    }

    val filtered = remember(query) {
        if (query.isBlank()) features else features.filter {
            it.title.contains(query, ignoreCase = true) || it.desc.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground)
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("البحث عن ميزات • Features", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search I.COM features...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
        )
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            filtered.forEach { feat ->
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth().clickable(enabled = feat.available && feat.route != null) {
                        feat.route?.let(onNavigate)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(feat.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text(feat.desc, color = palette.textMuted, fontSize = 12.sp)
                        }
                        Surface(
                            color = if (feat.available) Color(0xFF22C55E).copy(alpha = 0.16f) else palette.accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (feat.available) "Available" else "Coming Soon",
                                color = if (feat.available) Color(0xFF4ADE80) else palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutIcomScreen(
    apkInfo: ApkPackageInfo,
    downloadState: ApkDownloadUiState,
    onBack: () -> Unit,
    onDownloadApk: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("حول I.COM", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Image(
            painter = painterResource(id = R.drawable.ic_icom_logo),
            contentDescription = "I.COM Logo",
            modifier = Modifier.size(92.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text("I.COM", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Artificial Intelligence by INDRIVENT", color = palette.accent, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Version ${apkInfo.versionName} (Code ${apkInfo.versionCode})\nPackage: ${apkInfo.packageId}",
            color = palette.textMuted,
            fontSize = 12.5.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (apkInfo.isAvailable) {
            Surface(
                color = Color(0xFF18181B),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color(0xFF2E2E36)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_icom_launcher_src),
                                contentDescription = "I.COM App Icon",
                                modifier = Modifier.padding(4.dp).fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("تنزيل I.COM", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "v${apkInfo.versionName} • ${apkInfo.formattedSize} • متوفر للتنزيل",
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp
                            )
                        }
                    }

                    when (downloadState) {
                        is ApkDownloadUiState.Exporting -> {
                            LinearProgressIndicator(
                                progress = { downloadState.progress },
                                color = palette.accent,
                                trackColor = Color(0xFF2E2E36),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                        }
                        is ApkDownloadUiState.Ready -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تم حفظ الملف: ${downloadState.location}", color = Color(0xFF4ADE80), fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent.createChooser(ApkExportManager.shareApkIntent(downloadState.shareUri), "Share I.COM.apk"))
                                    }
                                },
                                border = BorderStroke(1.dp, palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = palette.accent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة ملف I.COM.apk", color = palette.accent)
                            }
                        }
                        is ApkDownloadUiState.Error -> {
                            Text(downloadState.message, color = Color(0xFFFCA5A5), fontSize = 12.sp)
                        }
                        ApkDownloadUiState.Idle -> Unit
                    }

                    Button(
                        onClick = onDownloadApk,
                        enabled = downloadState !is ApkDownloadUiState.Exporting,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_apk_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تنزيل ملف I.COM APK", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        PrivacyAndTermsContent()

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "© 2027 INDRIVENT",
            color = palette.textMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 12.dp)
        )
    }
}

@Composable
fun PrivacyAndTermsContent() {
    val palette = LocalIcomPalette.current
    var policyLang by remember { mutableStateOf("ar") }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = policyLang == "ar", onClick = { policyLang = "ar" }, label = { Text("العربية") })
                FilterChip(selected = policyLang == "en", onClick = { policyLang = "en" }, label = { Text("English") })
                FilterChip(selected = policyLang == "fr", onClick = { policyLang = "fr" }, label = { Text("Français") })
            }

            val (heading, body) = when (policyLang) {
                "en" -> "Privacy Policy & Terms of Service" to (
                    "1. Data Collection & Sessions: I.COM supports Guest Mode (local only) as well as Google Sign-In and INDRIVENT Accounts. Passwords for INDRIVENT accounts are never stored in plain text (salted PBKDF2-SHA256).\n" +
                        "2. Conversations, Memory & Files: Your conversations, optional memories, and attached files/images are processed to generate responses. Only explicit Google Cloud accounts sync to your personal Firestore user space.\n" +
                        "3. External AI & Web Search: Queries sent to AI chat/image synthesis use Gemini via Firebase AI Logic. Optional Search mode queries DuckDuckGo and Wikipedia/Wikimedia public APIs.\n" +
                        "4. Data Control & Deletion: You can export your JSON data or permanently delete your conversations and memories anytime from Settings > Security & Privacy.\n" +
                        "5. Subscriptions: Free tier includes 24 messages/day with a 2h 45m cooldown. I.COM Pro upgrades require official Google Play Billing verification.\n" +
                        "6. Intellectual Property: I.COM is developed and owned by INDRIVENT. © 2027 INDRIVENT."
                    )
                "fr" -> "Politique de confidentialité & Conditions d'utilisation" to (
                    "1. Données et Sessions : I.COM propose le mode Invité (local) ainsi que Google Sign-In et le compte INDRIVENT (hachage sécurisé PBKDF2-SHA256).\n" +
                        "2. Conversations, Mémoire et Fichiers : Vos messages, souvenirs optionnels et fichiers/images servent uniquement à produire des réponses et sont isolés par session.\n" +
                        "3. Technologie IA & Recherche : Le traitement IA utilise Gemini via Firebase AI Logic. Le mode Recherche interroge DuckDuckGo et Wikipedia/Wikimedia.\n" +
                        "4. Contrôle et Suppression : Vous pouvez exporter vos données JSON ou supprimer votre historique à tout moment dans Paramètres > Sécurité et Confidentialité.\n" +
                        "5. Abonnements : Le forfait gratuit inclut 24 messages/jour (pause 2h 45min). I.COM Pro nécessite une facturation Google Play officielle.\n" +
                        "6. Propriété : I.COM est développé et détenu par INDRIVENT. © 2027 INDRIVENT."
                    )
                else -> "سياسة الخصوصية وشروط الاستخدام" to (
                    "1. جمع البيانات والجلسات: يعمل I.COM بوضع الزائر المحلي أو عبر Google Sign-In أو حساب INDRIVENT. لا يتم حفظ كلمات مرور حساب INDRIVENT كنص صريح أبداً (تشفير PBKDF2-SHA256 مع Salt).\n" +
                        "2. المحادثات والذاكرة والملفات: تُستخدم رسائلك وذكرياتك الاختيارية والملفات/الصور المرفقة لتوليد الردود فقط، وتبقى جلسة الزائر وحسابات INDRIVENT مفصولة ومحفوظة بأمان.\n" +
                        "3. مزود الذكاء الاصطناعي والبحث: يعتمد I.COM على تقنية Gemini عبر Firebase AI Logic لتوليد الردود والصور، وعلى واجهات DuckDuckGo وWikipedia/Wikimedia عند تفعيل البحث.\n" +
                        "4. تصدير البيانات وحذفها: يمكنك تصدير بياناتك بصيغة JSON أو حذف سجل محادثاتك وذكرياتك بالكامل في أي وقت من الإعدادات > الأمان والخصوصية.\n" +
                        "5. الاشتراكات والدفع: تشمل الباقة المجانية 24 رسالة يومياً مع فترة تهدئة ساعتين و45 دقيقة، ولا تُفعّل باقة Pro إلا عبر Google Play Billing.\n" +
                        "6. الملكية: I.COM منصة ذكاء اصطناعي مستقلة طوّرها ويملكها INDRIVENT. © 2027 INDRIVENT."
                    )
            }

            Text(heading, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(body, color = palette.textMuted, fontSize = 12.5.sp, lineHeight = 19.5.sp)
        }
    }
}

@Composable
fun AboutIndriventScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("حول INDRIVENT", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Image(
            painter = painterResource(id = R.drawable.indrivent_banner),
            contentDescription = "INDRIVENT Official Logo",
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(18.dp)),
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("INDRIVENT", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Independent Algerian AI, Apps & Games Studio", color = palette.accent, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(14.dp))
        Surface(color = palette.surface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, palette.border)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "INDRIVENT علامة تطوير جزائرية مستقلة متخصصة في الذكاء الاصطناعي والتطبيقات والألعاب والبرمجيات، وهي المطور والمالك الرسمي لمنصة I.COM.",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
                HorizontalDivider(color = palette.border)
                Text("مشاريع INDRIVENT الرسمية:", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    "• I.COM — منصة ذكاء اصطناعي مستقلة\n" +
                        "• BLACK NIGHT\n" +
                        "• TAITSO HOUSE\n" +
                        "• VYORA (بالتعاون مع BLACK.md)",
                    color = palette.textMuted,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text("© 2027 INDRIVENT", color = palette.textMuted, fontSize = 12.5.sp)
    }
}
