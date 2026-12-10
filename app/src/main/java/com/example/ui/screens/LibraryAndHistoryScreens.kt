package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.ConversationModel
import com.example.data.LibraryItemModel
import com.example.data.MemoryModel
import com.example.data.ProjectModel
import com.example.ui.theme.LocalIcomPalette
import java.io.File

@Composable
fun LibraryScreen(
    items: List<LibraryItemModel>,
    onBack: () -> Unit,
    onToggleFavorite: (LibraryItemModel) -> Unit,
    onDeleteItem: (String) -> Unit,
    onOpenImageStudio: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    var favoritesOnly by remember { mutableStateOf(false) }
    var zoomedItem by remember { mutableStateOf<LibraryItemModel?>(null) }

    val filtered = remember(items, favoritesOnly) {
        if (favoritesOnly) items.filter { it.favorite } else items
    }

    zoomedItem?.let { item ->
        Dialog(onDismissRequest = { zoomedItem = null }) {
            Surface(color = palette.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, palette.border)) {
                Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = File(item.localPath),
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(item.title, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    if (item.prompt.isNotBlank()) {
                        Text(item.prompt, color = palette.textMuted, fontSize = 12.sp, maxLines = 3)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = {
                            runCatching {
                                val f = File(item.localPath)
                                if (f.exists()) {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share I.COM Image"))
                                }
                            }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share")
                        }
                        TextButton(onClick = { zoomedItem = null }) { Text("Close") }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground)
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text("المكتبة • Library", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onOpenImageStudio) {
                Text("+ Create", color = palette.accent)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            FilterChip(selected = !favoritesOnly, onClick = { favoritesOnly = false }, label = { Text("All (${items.size})") })
            FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = true }, label = { Text("Favorites") })
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No saved images or assets yet. Generate one in Image Studio.", color = palette.textMuted)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(152.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.clickable { zoomedItem = item }
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            AsyncImage(
                                model = File(item.localPath),
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(124.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(item.title, color = palette.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                IconButton(onClick = { onToggleFavorite(item) }, modifier = Modifier.size(30.dp)) {
                                    Icon(
                                        imageVector = if (item.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (item.favorite) Color(0xFFEF4444) else palette.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteItem(item.id) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatHistoryScreen(
    conversations: List<ConversationModel>,
    onBack: () -> Unit,
    onOpenConversation: (ConversationModel) -> Unit,
    onRenameConversation: (ConversationModel, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onClearAll: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current
    var query by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ConversationModel?>(null) }
    var deleteTarget by remember { mutableStateOf<ConversationModel?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }

    val filtered = remember(conversations, query) {
        if (query.isBlank()) conversations
        else conversations.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.lastMessagePreview.contains(query, ignoreCase = true)
        }
    }

    renameTarget?.let { target ->
        var draft by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = palette.surface,
            title = { Text("Rename Conversation", color = palette.textPrimary) },
            text = { OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = { onRenameConversation(target, draft); renameTarget = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = palette.surface,
            title = { Text("Delete Conversation?", color = palette.textPrimary) },
            text = { Text("Remove \"${target.title}\" permanently?", color = palette.textMuted) },
            confirmButton = {
                Button(
                    onClick = { onDeleteConversation(target.id); deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            containerColor = palette.surface,
            title = { Text("Clear All History?", color = palette.textPrimary) },
            text = { Text("All saved chats in this session will be deleted.", color = palette.textMuted) },
            confirmButton = {
                Button(
                    onClick = { onClearAll(); confirmClearAll = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) { Text("Clear All") }
            },
            dismissButton = { TextButton(onClick = { confirmClearAll = false }) { Text("Cancel") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground)
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text("سجل المحادثات", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            if (conversations.isNotEmpty()) {
                TextButton(onClick = { confirmClearAll = true }) {
                    Text("Clear All", color = Color(0xFFF87171))
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search conversations...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No matching conversations.", color = palette.textMuted)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(filtered, key = { it.id }) { conv ->
                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenConversation(conv) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(conv.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (conv.lastMessagePreview.isNotBlank()) {
                                    Text(conv.lastMessagePreview, color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row {
                                IconButton(onClick = { renameTarget = conv }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Rename", tint = palette.textMuted)
                                }
                                IconButton(onClick = { deleteTarget = conv }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectsScreen(
    projects: List<ProjectModel>,
    onBack: () -> Unit,
    onSaveProject: (id: String?, name: String, desc: String, instructions: String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onStartProjectChat: (ProjectModel) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current
    var editorProject by remember { mutableStateOf<ProjectModel?>(null) }
    var showNewDialog by remember { mutableStateOf(false) }

    if (showNewDialog || editorProject != null) {
        val editing = editorProject
        var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
        var desc by remember(editing?.id) { mutableStateOf(editing?.description.orEmpty()) }
        var instructions by remember(editing?.id) { mutableStateOf(editing?.instructions.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showNewDialog = false; editorProject = null },
            containerColor = palette.surface,
            title = { Text(if (editing == null) "New I.COM Project" else "Edit Project", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name *") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("AI Instructions & Context") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveProject(editing?.id, name, desc, instructions)
                            showNewDialog = false
                            editorProject = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false; editorProject = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = palette.secondaryBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewDialog = true },
                containerColor = palette.accent,
                contentColor = palette.onAccent
            ) { Icon(Icons.Default.Add, contentDescription = "Create Project") }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text("المشاريع • Projects", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (projects.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Create independent workspaces with custom AI instructions.", color = palette.textMuted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(projects, key = { it.id }) { proj ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.FolderSpecial, contentDescription = null, tint = palette.accent)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(proj.name, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                    Row {
                                        IconButton(onClick = { editorProject = proj }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = palette.textMuted)
                                        }
                                        IconButton(onClick = { onDeleteProject(proj.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.textMuted)
                                        }
                                    }
                                }
                                if (proj.description.isNotBlank()) {
                                    Text(proj.description, color = palette.textMuted, fontSize = 13.sp)
                                }
                                if (proj.instructions.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Instructions: ${proj.instructions.take(120)}", color = palette.accent, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { onStartProjectChat(proj) },
                                    border = BorderStroke(1.dp, palette.accent)
                                ) { Text("Chat inside project", color = palette.accent) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MemoryScreen(
    memories: List<MemoryModel>,
    memoryEnabled: Boolean,
    onBack: () -> Unit,
    onToggleGlobalMemory: (Boolean) -> Unit,
    onSaveMemory: (id: String?, category: String, content: String, enabled: Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcomPalette.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<MemoryModel?>(null) }

    if (showAddDialog || editTarget != null) {
        val editing = editTarget
        var category by remember(editing?.id) { mutableStateOf(editing?.category ?: "Preference") }
        var content by remember(editing?.id) { mutableStateOf(editing?.content.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false; editTarget = null },
            containerColor = palette.surface,
            title = { Text(if (editing == null) "Add I.COM Memory" else "Edit Memory", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (Name, Style, Project, Fact)") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Memory Detail") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (content.isNotBlank()) {
                        onSaveMemory(editing?.id, category, content, editing?.enabled ?: true)
                        showAddDialog = false
                        editTarget = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false; editTarget = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = palette.secondaryBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = palette.accent,
                contentColor = palette.onAccent
            ) { Icon(Icons.Default.Add, contentDescription = "Add Memory") }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text("ذاكرة I.COM • Memory", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }

            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Long-Term Memory", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Remember preferences and facts across conversations.", color = palette.textMuted, fontSize = 12.sp)
                    }
                    Switch(checked = memoryEnabled, onCheckedChange = onToggleGlobalMemory)
                }
            }

            if (memories.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No saved memories yet. Tap + to add what I.COM should remember.", color = palette.textMuted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(memories, key = { it.id }) { mem ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Psychology, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(mem.category, color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(mem.content, color = palette.textPrimary, fontSize = 14.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = mem.enabled,
                                        onCheckedChange = { onSaveMemory(mem.id, mem.category, mem.content, it) }
                                    )
                                    IconButton(onClick = { editTarget = mem }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = palette.textMuted)
                                    }
                                    IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
