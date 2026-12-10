package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.ActiveSession
import com.example.ui.theme.LocalIcomPalette

enum class AppRoute(val route: String) {
    CHAT("chat"),
    LIBRARY("library"),
    PERSONALIZATION("personalization"),
    PROJECTS("projects"),
    VOICE("voice"),
    HISTORY("history"),
    MEMORY("memory"),
    DISCOVER("discover"),
    SUBSCRIPTIONS("subscriptions"),
    SETTINGS("settings"),
    PROFILE("profile"),
    ABOUT_ICOM("about_icom"),
    ABOUT_INDRIVENT("about_indrivent"),
    IMAGE_STUDIO("image_studio")
}

@Composable
fun IcomDrawerContent(
    session: ActiveSession,
    displayName: String,
    activeRoute: String,
    onNavigate: (AppRoute) -> Unit,
    onNewChat: () -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenCreateAccount: () -> Unit,
    onLogOut: () -> Unit
) {
    val palette = LocalIcomPalette.current
    ModalDrawerSheet(
        drawerContainerColor = palette.sidebarBackground,
        drawerContentColor = palette.textPrimary,
        modifier = Modifier.width(308.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Top Identity Header + Accented New Chat button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_icom_logo),
                        contentDescription = "I.COM Logo",
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("I.COM", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("AI by INDRIVENT", color = palette.textMuted, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 1. Accented New Chat Button (follows selected accent color)
            Button(
                onClick = onNewChat,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sidebar_new_chat_button")
            ) {
                Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("إضافة دردشة  •  New Chat", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = palette.border)
            Spacer(modifier = Modifier.height(8.dp))

            // Core Workspace
            DrawerSectionLabel("مساحة العمل  •  Workspace")
            // 2. Library
            DrawerNavItem(
                icon = Icons.Default.PhotoLibrary,
                label = "المكتبة  •  Library",
                selected = activeRoute == AppRoute.LIBRARY.route,
                onClick = { onNavigate(AppRoute.LIBRARY) }
            )
            // 3. Personalization
            DrawerNavItem(
                icon = Icons.Default.Tune,
                label = "التخصيص  •  Personalization",
                selected = activeRoute == AppRoute.PERSONALIZATION.route,
                onClick = { onNavigate(AppRoute.PERSONALIZATION) }
            )
            // 4. Projects
            DrawerNavItem(
                icon = Icons.Default.FolderSpecial,
                label = "المشاريع  •  Projects",
                selected = activeRoute == AppRoute.PROJECTS.route,
                onClick = { onNavigate(AppRoute.PROJECTS) }
            )
            // 5. Voice
            DrawerNavItem(
                icon = Icons.Default.Mic,
                label = "التحدث بالصوت  •  Voice",
                selected = activeRoute == AppRoute.VOICE.route,
                onClick = { onNavigate(AppRoute.VOICE) }
            )
            // 6. History (separate from sidebar per spec)
            DrawerNavItem(
                icon = Icons.Default.History,
                label = "سجل المحادثات  •  History",
                selected = activeRoute == AppRoute.HISTORY.route,
                onClick = { onNavigate(AppRoute.HISTORY) }
            )
            // 7. Memory
            DrawerNavItem(
                icon = Icons.Default.Psychology,
                label = "ذاكرة I.COM  •  Memory",
                selected = activeRoute == AppRoute.MEMORY.route,
                onClick = { onNavigate(AppRoute.MEMORY) }
            )
            // 8. Features
            DrawerNavItem(
                icon = Icons.AutoMirrored.Filled.ManageSearch,
                label = "البحث عن ميزات  •  Features",
                selected = activeRoute == AppRoute.DISCOVER.route,
                onClick = { onNavigate(AppRoute.DISCOVER) }
            )
            // 9. Image Studio
            DrawerNavItem(
                icon = Icons.Default.AutoAwesome,
                label = "إنشاء الصور  •  Image Studio",
                selected = activeRoute == AppRoute.IMAGE_STUDIO.route,
                onClick = { onNavigate(AppRoute.IMAGE_STUDIO) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = palette.border)
            Spacer(modifier = Modifier.height(8.dp))

            DrawerSectionLabel("النظام والحساب  •  System")
            // 10. Subscriptions
            DrawerNavItem(
                icon = Icons.Default.WorkspacePremium,
                label = "الاشتراكات  •  Free / Pro",
                selected = activeRoute == AppRoute.SUBSCRIPTIONS.route,
                onClick = { onNavigate(AppRoute.SUBSCRIPTIONS) }
            )
            // 11. Central Settings Hub
            DrawerNavItem(
                icon = Icons.Default.Settings,
                label = "الإعدادات  •  Settings",
                selected = activeRoute == AppRoute.SETTINGS.route,
                onClick = { onNavigate(AppRoute.SETTINGS) }
            )
            // 12. Account
            DrawerNavItem(
                icon = Icons.Default.Person,
                label = "الحساب والملف الشخصي",
                selected = activeRoute == AppRoute.PROFILE.route,
                onClick = { onNavigate(AppRoute.PROFILE) }
            )
            // 13. About I.COM & APK
            DrawerNavItem(
                icon = Icons.Default.Info,
                label = "حول I.COM & APK",
                selected = activeRoute == AppRoute.ABOUT_ICOM.route,
                onClick = { onNavigate(AppRoute.ABOUT_ICOM) }
            )
            // 14. About INDRIVENT
            DrawerNavItem(
                icon = Icons.Default.Business,
                label = "حول INDRIVENT",
                selected = activeRoute == AppRoute.ABOUT_INDRIVENT.route,
                onClick = { onNavigate(AppRoute.ABOUT_INDRIVENT) }
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = palette.border)
            Spacer(modifier = Modifier.height(10.dp))

            // Account footer card (ChatGPT-style bottom anchor)
            if (session is ActiveSession.Guest) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Guest Mode", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Sign in or create an INDRIVENT account anytime to sync and personalize.",
                            color = palette.textMuted,
                            fontSize = 12.sp
                        )
                    }
                }
                DrawerNavItem(
                    icon = Icons.AutoMirrored.Filled.Login,
                    label = "Sign in",
                    selected = false,
                    onClick = onOpenSignIn
                )
                DrawerNavItem(
                    icon = Icons.Default.PersonAdd,
                    label = "Create an account",
                    selected = false,
                    onClick = onOpenCreateAccount
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                        .clickable { onNavigate(AppRoute.PROFILE) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = palette.accent,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    displayName.firstOrNull()?.uppercase() ?: "U",
                                    color = palette.onAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                if (session is ActiveSession.GoogleUser) "Google Account" else "INDRIVENT Account",
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                DrawerNavItem(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    label = "Log out",
                    selected = false,
                    onClick = onLogOut
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    val palette = LocalIcomPalette.current
    Text(
        text = text,
        color = palette.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalIcomPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.20f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) palette.accent else palette.textMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = if (selected) palette.textPrimary else palette.textPrimary.copy(alpha = 0.90f),
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
