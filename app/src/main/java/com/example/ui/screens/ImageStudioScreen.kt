package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ImageMediaUtils
import com.example.data.ai.ImageAspectOption
import com.example.data.ai.ImageSizeOption
import com.example.data.ai.ImageStylePreset
import com.example.ui.ImageGenUiState
import com.example.ui.theme.LocalIcomPalette

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImageStudioScreen(
    uiState: ImageGenUiState,
    onBack: () -> Unit,
    onGenerate: (String, ImageStylePreset, ImageAspectOption, ImageSizeOption) -> Unit,
    onSendToChat: (prompt: String, localPath: String) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current
    val context = LocalContext.current

    var prompt by rememberSaveable { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(ImageStylePreset.CINEMATIC) }
    var selectedAspect by remember { mutableStateOf(ImageAspectOption.SQUARE) }
    var selectedSize by remember { mutableStateOf(ImageSizeOption.SIZE_1K) }
    var showImageContextMenu by remember { mutableStateOf(false) }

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
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text("I.COM Image Studio", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Real AI Image Synthesis • Long-press image for actions", color = palette.textMuted, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Describe the image you want to create") },
            placeholder = { Text("مثال: مدينة مستقبلية أرجوانية تحت النجوم بأسلوب سينمائي") },
            minLines = 3,
            maxLines = 5,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("image_prompt_input")
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text("Style Preset", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ImageStylePreset.entries.forEach { style ->
                FilterChip(
                    selected = selectedStyle == style,
                    onClick = { selectedStyle = style },
                    label = { Text("${style.label} • ${style.labelAr}", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.22f),
                        selectedLabelColor = palette.accent,
                        labelColor = palette.textMuted
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Aspect Ratio & Resolution", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ImageAspectOption.entries.forEach { aspect ->
                FilterChip(
                    selected = selectedAspect == aspect,
                    onClick = { selectedAspect = aspect },
                    label = { Text(aspect.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.22f),
                        selectedLabelColor = palette.accent,
                        labelColor = palette.textMuted
                    )
                )
            }
            ImageSizeOption.entries.forEach { sz ->
                FilterChip(
                    selected = selectedSize == sz,
                    onClick = { selectedSize = sz },
                    label = { Text(sz.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.22f),
                        selectedLabelColor = palette.accent,
                        labelColor = palette.textMuted
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { onGenerate(prompt, selectedStyle, selectedAspect, selectedSize) },
            enabled = prompt.isNotBlank() && uiState !is ImageGenUiState.Loading,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_image_button")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                if (uiState is ImageGenUiState.Loading) "Synthesizing..." else "Generate Image",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (uiState) {
                    is ImageGenUiState.Idle -> {
                        Text(
                            "Enter a prompt above to generate real artwork, logos, anime, characters, or product visuals.",
                            color = palette.textMuted,
                            fontSize = 13.sp
                        )
                    }
                    is ImageGenUiState.Loading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 36.dp)
                        ) {
                            CircularProgressIndicator(color = palette.accent)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Creating artwork (typically 30–60s)...", color = palette.textMuted, fontSize = 13.sp)
                        }
                    }
                    is ImageGenUiState.Error -> {
                        Text(
                            text = uiState.message,
                            color = Color(0xFFFCA5A5),
                            fontSize = 13.sp
                        )
                    }
                    is ImageGenUiState.Success -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box {
                                Image(
                                    bitmap = uiState.bitmap.asImageBitmap(),
                                    contentDescription = uiState.prompt,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { showImageContextMenu = true }
                                        ),
                                    contentScale = ContentScale.Fit
                                )

                                DropdownMenu(
                                    expanded = showImageContextMenu,
                                    onDismissRequest = { showImageContextMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("إعادة إنشاء الصورة") },
                                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                        onClick = {
                                            showImageContextMenu = false
                                            onGenerate(prompt.ifBlank { uiState.prompt }, selectedStyle, selectedAspect, selectedSize)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("تنزيل الصورة") },
                                        leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                        onClick = {
                                            showImageContextMenu = false
                                            val saved = ImageMediaUtils.saveBitmapToGallery(context, uiState.bitmap)
                                            onNotify(if (saved) "تم تنزيل الصورة في Pictures/I.COM" else "فشل تنزيل الصورة")
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("مشاركة الصورة") },
                                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                        onClick = {
                                            showImageContextMenu = false
                                            ImageMediaUtils.shareBitmap(context, uiState.bitmap)
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            if (uiState.savedToLibrary) {
                                Text("Saved to I.COM Library • Long-press image for menu", color = palette.accent, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onGenerate(prompt.ifBlank { uiState.prompt }, selectedStyle, selectedAspect, selectedSize) },
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.textPrimary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("إعادة", color = palette.textPrimary)
                                }
                                Button(
                                    onClick = {
                                        val saved = ImageMediaUtils.saveBitmapToGallery(context, uiState.bitmap)
                                        onNotify(if (saved) "Saved image to Pictures/I.COM" else "Saved inside app Library")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تنزيل")
                                }
                            }
                            if (!uiState.localPath.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onSendToChat(uiState.prompt, uiState.localPath) },
                                    border = BorderStroke(1.dp, palette.accent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = palette.accent)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إرسال الصورة إلى المحادثة", color = palette.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
