package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.core.ImageMediaUtils
import com.example.core.OfficialAssetRegistry
import com.example.core.OfficialBrandAsset
import com.example.data.FeedbackModel
import com.example.data.MessageModel
import com.example.data.ai.AttachedPayload
import com.example.data.ai.SearchSource
import com.example.data.ai.WebImageResult
import com.example.data.ai.WebSearchService
import com.example.data.auth.ActiveSession
import com.example.data.local.UserPreferencesState
import com.example.ui.theme.IcomElectricBlue
import com.example.ui.theme.IcomPurple
import com.example.ui.theme.LocalIcomPalette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MainChatScreen(
    session: ActiveSession,
    prefs: UserPreferencesState,
    messages: List<MessageModel>,
    feedbackByMessageId: Map<String, FeedbackModel>,
    isGenerating: Boolean,
    isSpeaking: Boolean,
    streamingText: String,
    chatError: String?,
    searchEnabled: Boolean,
    reasonEnabled: Boolean,
    attachedPayload: AttachedPayload?,
    searchSourcesByMessage: Map<String, List<SearchSource>>,
    activeProjectName: String?,
    isOnline: Boolean,
    onOpenDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerate: () -> Unit,
    onRegenerateImageInChat: (MessageModel) -> Unit,
    onEditMessage: (MessageModel, String) -> Unit,
    onToggleSearch: () -> Unit,
    onToggleReason: () -> Unit,
    onAttachUri: (Uri) -> Unit,
    onClearAttachment: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenVoiceMode: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSubmitFeedback: (message: MessageModel, rating: String, complaint: String, explanation: String) -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenCreateAccount: () -> Unit,
    onDismissGuestPrompt: () -> Unit,
    onClearError: () -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var inputText by rememberSaveable { mutableStateOf("") }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showComingSoonDialog by remember { mutableStateOf<String?>(null) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showModelDialog by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<MessageModel?>(null) }
    var zoomedAsset by remember { mutableStateOf<OfficialBrandAsset?>(null) }
    var zoomedWebImage by remember { mutableStateOf<WebImageResult?>(null) }
    var zoomedGenImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    var dislikeTargetMessage by remember { mutableStateOf<MessageModel?>(null) }

    // One-time left-to-right slide + fade + subtle blue/purple glow for "What can I help with?"
    var headlineAnimated by rememberSaveable { mutableStateOf(false) }
    val slideOffset = remember { Animatable(if (headlineAnimated) 0f else -42f) }
    val fadeAlpha = remember { Animatable(if (headlineAnimated) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!headlineAnimated) {
            coroutineScope {
                launch { slideOffset.animateTo(0f, tween(520, easing = FastOutSlowInEasing)) }
                launch { fadeAlpha.animateTo(1f, tween(480)) }
            }
            headlineAnimated = true
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onAttachUri(uri) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onAttachUri(uri) }

    LaunchedEffect(messages.size, streamingText.length) {
        if (messages.isNotEmpty() || streamingText.isNotBlank()) {
            val target = (messages.size + if (streamingText.isNotBlank()) 1 else 0).coerceAtLeast(1) - 1
            listState.animateScrollToItem(target)
        }
    }

    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            containerColor = palette.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Attach to I.COM", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showAttachSheet = false
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = palette.accent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Image (Photo Picker)", color = palette.textPrimary, fontWeight = FontWeight.Medium)
                        Text("Analyze photos with I.COM Vision", color = palette.textMuted, fontSize = 12.sp)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showAttachSheet = false
                            filePicker.launch(arrayOf("application/pdf", "text/*", "application/json"))
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = palette.accent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Document / PDF / Code", color = palette.textPrimary, fontWeight = FontWeight.Medium)
                        Text("Read and answer questions about PDF & text files", color = palette.textMuted, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = palette.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("More I.COM Tools", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(modifier = Modifier.height(12.dp))
                MoreActionRow(
                    icon = Icons.Default.SportsEsports,
                    title = "Create a game",
                    subtitle = "AI Game Development Studio",
                    badge = "Coming Soon",
                    onClick = {
                        showMoreSheet = false
                        showComingSoonDialog = "Create a game"
                    }
                )
                MoreActionRow(
                    icon = Icons.Default.Description,
                    title = "Programming Assistant",
                    subtitle = "Debug, refactor, or design architecture",
                    badge = null,
                    onClick = {
                        showMoreSheet = false
                        inputText = "Help me design and write clean code for: "
                    }
                )
                MoreActionRow(
                    icon = Icons.Default.Language,
                    title = "Smart Translation",
                    subtitle = "Arabic, English, and French translation",
                    badge = null,
                    onClick = {
                        showMoreSheet = false
                        inputText = "Translate accurately while preserving tone: "
                    }
                )
                MoreActionRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = "Voice Conversation",
                    subtitle = "Speak directly with I.COM",
                    badge = null,
                    onClick = {
                        showMoreSheet = false
                        onOpenVoiceMode()
                    }
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showComingSoonDialog != null) {
        AlertDialog(
            onDismissRequest = { showComingSoonDialog = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textMuted,
            title = { Text("${showComingSoonDialog} — Coming Soon") },
            text = {
                Text("هذه الميزة جزء من رؤية I.COM القادمة من INDRIVENT وهي قيد التطوير حالياً لضمان تجربة حقيقية متكاملة عند إطلاقها.")
            },
            confirmButton = {
                Button(onClick = { showComingSoonDialog = null }, colors = ButtonDefaults.buttonColors(containerColor = palette.accent)) {
                    Text("حسناً")
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textMuted,
            title = { Text("I.COM Quick Guide") },
            text = {
                Text(
                    "• Toggle Search for live web sources.\n" +
                        "• Toggle Reason for deeper structured analysis.\n" +
                        "• Tap + to attach images, PDFs, or text files.\n" +
                        "• Open the top-left menu for Voice mode, Image Studio, Projects, Memory, Settings, and APK export."
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Close", color = palette.accent) }
            }
        )
    }

    if (showModelDialog) {
        AlertDialog(
            onDismissRequest = { showModelDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textMuted,
            title = { Text("I.COM AI Engine") },
            text = {
                Text(
                    "I.COM — Artificial Intelligence by INDRIVENT\n" +
                        "Technical Engine: Gemini via Firebase AI Logic\n" +
                        "Modes: Standard Chat, Live Search, Deep Reason, Vision & Nano Banana Image Generation."
                )
            },
            confirmButton = {
                TextButton(onClick = { showModelDialog = false }) { Text("OK", color = palette.accent) }
            }
        )
    }

    editingMessage?.let { targetMsg ->
        var editDraft by remember(targetMsg.id) { mutableStateOf(targetMsg.content) }
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            title = { Text("Edit & Resend") },
            text = {
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 6
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditMessage(targetMsg, editDraft)
                        editingMessage = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Resend") }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) { Text("Cancel") }
            }
        )
    }

    zoomedAsset?.let { asset ->
        Dialog(onDismissRequest = { zoomedAsset = null }) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (asset.drawableRes != null) {
                        Image(
                            painter = painterResource(id = asset.drawableRes),
                            contentDescription = asset.title,
                            modifier = Modifier.fillMaxWidth().height(260.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else if (!asset.customUri.isNullOrBlank()) {
                        AsyncImage(
                            model = asset.customUri,
                            contentDescription = asset.title,
                            modifier = Modifier.fillMaxWidth().height(260.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(asset.title, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Text(asset.caption, color = palette.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Text("Source: ${asset.sourceLabel}", color = palette.accent, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { zoomedAsset = null }) { Text("Close") }
                }
            }
        }
    }

    zoomedWebImage?.let { img ->
        Dialog(onDismissRequest = { zoomedWebImage = null }) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = img.imageUrl,
                        contentDescription = img.title,
                        modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(img.title, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Text("Source: ${img.sourceLabel}", color = palette.accent, fontSize = 11.5.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(img.pageUrl))) }
                        }) { Text("Open Source", color = palette.accent) }
                        TextButton(onClick = { zoomedWebImage = null }) { Text("Close") }
                    }
                }
            }
        }
    }

    zoomedGenImage?.let { (path, promptText) ->
        Dialog(onDismissRequest = { zoomedGenImage = null }) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = promptText,
                        modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    if (promptText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(promptText, color = palette.textMuted, fontSize = 12.sp, maxLines = 3)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val ok = ImageMediaUtils.saveFileToGallery(context, path)
                            onNotify(if (ok) "تم تنزيل الصورة في Pictures/I.COM" else "فشل تنزيل الصورة")
                        }) { Text("تنزيل الصورة", color = palette.accent) }
                        TextButton(onClick = {
                            ImageMediaUtils.shareImageFile(context, path)
                        }) { Text("مشاركة", color = palette.textPrimary) }
                        TextButton(onClick = { zoomedGenImage = null }) { Text("Close") }
                    }
                }
            }
        }
    }

    dislikeTargetMessage?.let { targetMsg ->
        var complaint by remember(targetMsg.id) { mutableStateOf("") }
        var explanation by remember(targetMsg.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { dislikeTargetMessage = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            title = { Text("نشكرك على ملاحظتك") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "شكراً لك، يمكنك كتابة سبب عدم رضاك بشكل اختياري لمساعدتنا في تحسين I.COM:",
                        color = palette.textMuted,
                        fontSize = 12.5.sp
                    )
                    OutlinedTextField(
                        value = complaint,
                        onValueChange = { complaint = it },
                        label = { Text("الشكوى (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it },
                        label = { Text("التبرير أو التوضيح (اختياري)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitFeedback(targetMsg, "DISLIKE", complaint, explanation)
                        dislikeTargetMessage = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("إرسال الملاحظة") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onSubmitFeedback(targetMsg, "DISLIKE", "", "")
                    dislikeTargetMessage = null
                }) { Text("تخطي وحفظ 👎") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // --- TOP BAR (preserving 1796508539546_186e41d3.jpg) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.size(48.dp).testTag("menu_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Menu",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showModelDialog = true }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "I.COM",
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                if (!activeProjectName.isNullOrBlank()) {
                    Text(
                        text = activeProjectName,
                        color = palette.accent,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onNewChat,
                modifier = Modifier.size(48.dp).testTag("new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = "New Conversation",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (!isOnline) {
            Surface(
                color = Color(0xFF3B1219),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "Offline — Reconnect to chat with I.COM AI.",
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        // Guest 5-message friendly prompt (non-blocking)
        val showGuestBanner = session is ActiveSession.Guest &&
            prefs.guestMessagesSent >= 5 &&
            !prefs.guestPromptDismissed &&
            !isGenerating
        AnimatedVisibility(visible = showGuestBanner, enter = fadeIn()) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "أنشئ حساب INDRIVENT أو سجّل الدخول للاستمتاع بتجربة I.COM الكاملة.",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Button(
                            onClick = onOpenCreateAccount,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) { Text("Create an account", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = onOpenSignIn,
                            border = BorderStroke(1.dp, palette.border),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) { Text("Sign in", color = palette.textPrimary, fontSize = 12.sp) }
                        TextButton(onClick = onDismissGuestPrompt) {
                            Text("Continue as guest", color = palette.textMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // --- CENTER AREA: EMPTY STATE OR ACTIVE CHAT ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (messages.isEmpty() && !isGenerating && streamingText.isBlank()) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "What can I help with?",
                        style = TextStyle(
                            fontSize = 29.sp,
                            fontWeight = FontWeight.Bold,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    palette.textPrimary,
                                    palette.textPrimary,
                                    IcomElectricBlue.copy(alpha = 0.85f),
                                    IcomPurple.copy(alpha = 0.9f)
                                )
                            )
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .offset { IntOffset(slideOffset.value.roundToInt(), 0) }
                            .alpha(fadeAlpha.value)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Row 1: Get advice | Summary
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PromptActionPill(
                            icon = Icons.Outlined.Lightbulb,
                            label = "Get advice",
                            iconTint = palette.accent,
                            onClick = { inputText = "Give me practical advice about: " }
                        )
                        PromptActionPill(
                            icon = Icons.Outlined.Description,
                            label = "Summary",
                            iconTint = palette.accent,
                            onClick = { inputText = "Summarize this clearly in bullet points:\n" }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 2: Explain | Create image
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PromptActionPill(
                            icon = Icons.Outlined.School,
                            label = "Explain",
                            iconTint = palette.accent,
                            onClick = { inputText = "Explain step by step in simple terms: " }
                        )
                        PromptActionPill(
                            icon = Icons.Outlined.Image,
                            label = "Create image",
                            iconTint = palette.accent,
                            labelTint = palette.accent,
                            onClick = onOpenImageStudio
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 3: More
                    PromptActionPill(
                        icon = null,
                        label = "More",
                        iconTint = palette.textPrimary,
                        onClick = { showMoreSheet = true }
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(messages, key = { _, m -> m.id }) { index, msg ->
                        val isLastModel = msg.role == "model" && index == messages.lastIndex && !isGenerating
                        val feedback = feedbackByMessageId[msg.id]
                        ChatMessageBubble(
                            message = msg,
                            prefs = prefs,
                            sources = searchSourcesByMessage[msg.id].orEmpty(),
                            existingFeedback = feedback,
                            isSpeaking = isSpeaking,
                            isLastModel = isLastModel,
                            onCopy = {
                                clipboard.setText(AnnotatedString(msg.content))
                                onNotify("تم نسخ الرد")
                            },
                            onCopyCode = { code ->
                                clipboard.setText(AnnotatedString(code))
                                onNotify("تم نسخ الكود")
                            },
                            onShare = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg.content)
                                }
                                context.startActivity(Intent.createChooser(share, "Share I.COM response"))
                            },
                            onRegenerate = onRegenerate,
                            onRegenerateImage = { onRegenerateImageInChat(msg) },
                            onEdit = { editingMessage = msg },
                            onSpeakToggle = {
                                if (isSpeaking) onStopSpeaking() else onSpeakMessage(msg.content)
                            },
                            onLike = {
                                if (feedback == null) {
                                    onSubmitFeedback(msg, "LIKE", "", "")
                                }
                            },
                            onDislike = {
                                if (feedback == null) {
                                    dislikeTargetMessage = msg
                                }
                            },
                            onZoomAsset = { zoomedAsset = it },
                            onZoomWebImage = { zoomedWebImage = it },
                            onZoomGeneratedImage = { path, promptText -> zoomedGenImage = path to promptText },
                            onNotify = onNotify,
                            onOpenUrl = { url ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        )
                    }

                    if (isGenerating) {
                        item(key = "streaming_bubble") {
                            StreamingAssistantBubble(streamingText = streamingText)
                        }
                    }

                    if (!chatError.isNullOrBlank()) {
                        item(key = "chat_error") {
                            Surface(
                                color = Color(0xFF3B1219),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = chatError,
                                        color = Color(0xFFFCA5A5),
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = {
                                        onClearError()
                                        onRegenerate()
                                    }) { Text("Retry", color = Color.White) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- BOTTOM COMPOSER CARD (preserving 1796508539546_186e41d3.jpg) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 14.dp)
        ) {
            if (attachedPayload != null) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = attachedPayload.displayName,
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(onClick = onClearAttachment, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Remove attachment", tint = palette.textMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontSize = 16.sp
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("message_input"),
                        decorationBox = { innerTextField ->
                            Box {
                                if (inputText.isEmpty()) {
                                    Text(
                                        text = "Message I.COM",
                                        color = palette.textMuted,
                                        fontSize = 16.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // + Attachment button
                            Surface(
                                color = Color.Transparent,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable { showAttachSheet = true }
                                    .testTag("attach_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Attach file or photo",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Search toggle pill
                            ComposerModeToggle(
                                icon = Icons.Default.Language,
                                label = "Search",
                                active = searchEnabled,
                                onClick = onToggleSearch,
                                testTag = "search_toggle"
                            )

                            // Reason toggle pill
                            ComposerModeToggle(
                                icon = Icons.Outlined.Lightbulb,
                                label = "Reason",
                                active = reasonEnabled,
                                onClick = onToggleReason,
                                testTag = "reason_toggle"
                            )
                        }

                        // Purple Send / Stop button
                        val canSend = inputText.isNotBlank() || attachedPayload != null
                        Surface(
                            color = if (isGenerating || canSend) palette.accent else palette.accent.copy(alpha = 0.72f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (isGenerating) {
                                        onStopGeneration()
                                    } else if (canSend) {
                                        val msgToSend = inputText
                                        inputText = ""
                                        onSendMessage(msgToSend)
                                    }
                                }
                                .testTag("send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isGenerating) Icons.Default.Stop else Icons.Default.ArrowUpward,
                                    contentDescription = if (isGenerating) "Stop generation" else "Send message",
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Footer disclaimer + (?) icon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp)
            ) {
                Text(
                    text = "I.COM can make mistakes. Check important info.",
                    color = palette.textMuted.copy(alpha = 0.75f),
                    fontSize = 11.5.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
                IconButton(
                    onClick = { showHelpDialog = true },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Help",
                        tint = palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PromptActionPill(
    icon: ImageVector?,
    label: String,
    iconTint: Color,
    labelTint: Color? = null,
    onClick: () -> Unit
) {
    val palette = LocalIcomPalette.current
    Surface(
        color = palette.surface.copy(alpha = 0.65f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                color = labelTint ?: palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ComposerModeToggle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalIcomPalette.current
    Surface(
        color = if (active) palette.accent.copy(alpha = 0.22f) else Color.Transparent,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (active) palette.accent else palette.border),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) palette.accent else palette.textMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = if (active) palette.accent else palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun MoreActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String?,
    onClick: () -> Unit
) {
    val palette = LocalIcomPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = palette.accent)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                Text(subtitle, color = palette.textMuted, fontSize = 12.sp)
            }
        }
        if (badge != null) {
            Surface(
                color = palette.accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    badge,
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: MessageModel,
    prefs: UserPreferencesState,
    sources: List<SearchSource>,
    existingFeedback: FeedbackModel?,
    isSpeaking: Boolean,
    isLastModel: Boolean,
    onCopy: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
    onRegenerateImage: () -> Unit,
    onEdit: () -> Unit,
    onSpeakToggle: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onZoomAsset: (OfficialBrandAsset) -> Unit,
    onZoomWebImage: (WebImageResult) -> Unit,
    onZoomGeneratedImage: (path: String, promptText: String) -> Unit,
    onNotify: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    val isUser = message.role == "user"
    var showGenImageMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isUser) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (message.attachmentName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(message.attachmentName, color = palette.accent, fontSize = 12.sp)
                        }
                    }
                    Text(message.content, color = palette.textPrimary, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
            Row(modifier = Modifier.padding(top = 2.dp)) {
                IconButton(onClick = onCopy, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = palette.textMuted, modifier = Modifier.size(14.dp))
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit and Resend", tint = palette.textMuted, modifier = Modifier.size(14.dp))
                }
            }
        } else {
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = com.example.R.drawable.ic_icom_logo),
                    contentDescription = "I.COM",
                    modifier = Modifier.padding(top = 4.dp).size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (message.content.isNotBlank()) {
                        FormattedAiText(text = message.content, onCopyCode = onCopyCode)
                    }

                    // In-conversation Generated Image with 3-action Long-Press Contextual Menu
                    if (message.generatedImagePath.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box {
                            Surface(
                                color = palette.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = { onZoomGeneratedImage(message.generatedImagePath, message.generatedImagePrompt) },
                                        onLongClick = { showGenImageMenu = true }
                                    )
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    AsyncImage(
                                        model = File(message.generatedImagePath),
                                        contentDescription = message.generatedImagePrompt.ifBlank { "I.COM Generated Image" },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "AI Generated by I.COM • اضغط مطوّلاً للخيارات",
                                        color = palette.accent,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showGenImageMenu,
                                onDismissRequest = { showGenImageMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("إعادة إنشاء الصورة") },
                                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                    onClick = {
                                        showGenImageMenu = false
                                        onRegenerateImage()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("تنزيل الصورة") },
                                    leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                    onClick = {
                                        showGenImageMenu = false
                                        val ok = ImageMediaUtils.saveFileToGallery(context, message.generatedImagePath)
                                        onNotify(if (ok) "تم تنزيل الصورة في Pictures/I.COM" else "فشل تنزيل الصورة")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("مشاركة الصورة") },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = {
                                        showGenImageMenu = false
                                        ImageMediaUtils.shareImageFile(context, message.generatedImagePath)
                                    }
                                )
                            }
                        }
                    }

                    // Smart Official Reference Images (INDRIVENT / I.COM / BLACK.md / VYORA)
                    val refAssets = remember(message.content, prefs.blackMdAssetUri, prefs.vyoraAssetUri) {
                        OfficialAssetRegistry.detectReferenceAssets(
                            message.content,
                            prefs.blackMdAssetUri,
                            prefs.vyoraAssetUri
                        )
                    }
                    if (refAssets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            refAssets.forEach { asset ->
                                Surface(
                                    color = palette.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .width(148.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onZoomAsset(asset) }
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        if (asset.drawableRes != null) {
                                            Image(
                                                painter = painterResource(id = asset.drawableRes),
                                                contentDescription = asset.title,
                                                modifier = Modifier.fillMaxWidth().height(74.dp),
                                                contentScale = ContentScale.Fit
                                            )
                                        } else if (!asset.customUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = asset.customUri,
                                                contentDescription = asset.title,
                                                modifier = Modifier.fillMaxWidth().height(74.dp),
                                                contentScale = ContentScale.Fit
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(asset.title, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(asset.sourceLabel, color = palette.textMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    // External Web Search Images (max 3, clearly labeled with source domain)
                    val webImages = remember(message.retrievedImagesJson) {
                        WebSearchService.decodeImagesJson(message.retrievedImagesJson).take(3)
                    }
                    if (webImages.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            webImages.forEach { img ->
                                Surface(
                                    color = palette.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .width(148.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onZoomWebImage(img) }
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        AsyncImage(
                                            model = img.imageUrl,
                                            contentDescription = img.title,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(86.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(img.title, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Web: ${img.sourceLabel}", color = palette.accent, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    if (sources.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sources.forEach { src ->
                                Surface(
                                    color = palette.surface,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier.clickable { onOpenUrl(src.url) }
                                ) {
                                    Text(
                                        text = "🔗 ${src.title.take(28)}",
                                        color = palette.accent,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Complete Message Action Row: Copy, Share, Read Aloud/Stop, Like, Dislike, Regenerate
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy response", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Share, contentDescription = "Share response", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onSpeakToggle, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop playback" else "Read aloud",
                                tint = if (isSpeaking) palette.accent else palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        val liked = existingFeedback?.rating == "LIKE"
                        val disliked = existingFeedback?.rating == "DISLIKE"
                        IconButton(
                            onClick = onLike,
                            enabled = existingFeedback == null,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (liked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                                contentDescription = "Like response",
                                tint = if (liked) Color(0xFF4ADE80) else palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onDislike,
                            enabled = existingFeedback == null,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (disliked) Icons.Default.ThumbDown else Icons.Outlined.ThumbDown,
                                contentDescription = "Dislike response",
                                tint = if (disliked) Color(0xFFF87171) else palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (isLastModel) {
                            IconButton(onClick = onRegenerate, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "Regenerate", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingAssistantBubble(streamingText: String) {
    val palette = LocalIcomPalette.current
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(id = com.example.R.drawable.ic_icom_logo),
            contentDescription = "I.COM",
            modifier = Modifier.padding(top = 4.dp).size(26.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        if (streamingText.isBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = palette.accent,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("I.COM is thinking...", color = palette.textMuted, fontSize = 13.sp)
            }
        } else {
            FormattedAiText(text = streamingText, onCopyCode = {})
        }
    }
}

@Composable
private fun FormattedAiText(text: String, onCopyCode: (String) -> Unit) {
    val palette = LocalIcomPalette.current
    val segments = remember(text) { splitCodeBlocks(text) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        segments.forEach { seg ->
            if (seg.isCode) {
                Surface(
                    color = Color(0xFF0D0D12),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                seg.lang.ifBlank { "code" },
                                color = palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = { onCopyCode(seg.content) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy code", tint = palette.textMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                        HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = seg.content,
                            color = Color(0xFFE5E7EB),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                Text(
                    text = renderInlineMarkdown(seg.content, palette.textPrimary, palette.accent),
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

private data class TextSegment(val content: String, val isCode: Boolean, val lang: String = "")

private fun splitCodeBlocks(raw: String): List<TextSegment> {
    val out = mutableListOf<TextSegment>()
    val regex = Regex("```([a-zA-Z0-9_-]*)\\n([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > cursor) {
            out += TextSegment(raw.substring(cursor, match.range.first).trim(), false)
        }
        out += TextSegment(match.groupValues[2].trimEnd(), true, match.groupValues[1])
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        val tail = raw.substring(cursor).trim()
        if (tail.isNotEmpty()) out += TextSegment(tail, false)
    }
    return if (out.isEmpty()) listOf(TextSegment(raw, false)) else out
}

private fun renderInlineMarkdown(text: String, primary: Color, accent: Color): AnnotatedString {
    return buildAnnotatedString {
        val lines = text.lines()
        lines.forEachIndexed { idx, line ->
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                    val heading = trimmed.dropWhile { it == '#' }.trim()
                    withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)) {
                        append(heading)
                    }
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    withStyle(SpanStyle(color = primary)) {
                        append("• ")
                        appendBoldParts(trimmed.drop(2), primary)
                    }
                }
                else -> appendBoldParts(line, primary)
            }
            if (idx < lines.lastIndex) append("\n")
        }
    }
}

private fun AnnotatedString.Builder.appendBoldParts(line: String, primary: Color) {
    val parts = line.split("**")
    parts.forEachIndexed { i, part ->
        if (i % 2 == 1) {
            withStyle(SpanStyle(color = primary, fontWeight = FontWeight.Bold)) { append(part) }
        } else {
            withStyle(SpanStyle(color = primary)) { append(part) }
        }
    }
}
