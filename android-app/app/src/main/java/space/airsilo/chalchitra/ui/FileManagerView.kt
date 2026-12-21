package space.airsilo.chalchitra.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.airsilo.chalchitra.model.ClipboardAction
import space.airsilo.chalchitra.model.FsClipboard
import space.airsilo.chalchitra.model.FsItem
import space.airsilo.chalchitra.model.FsSortBy
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.theme.ChalchitraColors
import space.airsilo.chalchitra.util.FileManagerUtils
import space.airsilo.chalchitra.util.MediaUtils
import java.io.File

@Composable
fun FileManagerView(
    rootPath: String,
    rootLabel: String,
    currentPath: String,
    items: List<FsItem>,
    sortBy: FsSortBy,
    sortAscending: Boolean,
    showHidden: Boolean,
    showNonMedia: Boolean,
    hasAllFilesAccess: Boolean,
    clipboard: FsClipboard?,
    onNavigate: (String) -> Unit,
    onExitBrowser: () -> Unit,
    onChangeSort: (FsSortBy) -> Unit,
    onToggleHidden: () -> Unit,
    onToggleNonMedia: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameItem: (FsItem, String) -> Unit,
    onSetClipboard: (FsClipboard?) -> Unit,
    onPasteClipboard: () -> Unit,
    onPlayFile: (FsItem) -> Unit,
    onPlayFolder: (String) -> Unit,
    onAddToPlaylist: (MediaEntry) -> Unit,
    onMoveFileToBin: (FsItem) -> Unit,
    onDeleteItemForever: (FsItem) -> Unit,
) {
    var showNewFolder by remember { mutableStateOf(false) }
    var folderNameInput by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<FsItem?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<FsItem?>(null) }
    var detailsTarget by remember { mutableStateOf<FsItem?>(null) }

    val atRoot = currentPath == rootPath
    val breadcrumbs = remember(rootPath, rootLabel, currentPath) {
        val list = mutableListOf(rootLabel to rootPath)
        if (currentPath.startsWith(rootPath) && currentPath.length > rootPath.length) {
            val rel = currentPath.removePrefix(rootPath).trimStart(File.separatorChar)
            var acc = rootPath
            if (rel.isNotEmpty()) {
                rel.split(File.separatorChar).forEach { seg ->
                    if (seg.isNotBlank()) {
                        acc = "$acc${File.separatorChar}$seg"
                        list.add(seg to acc)
                    }
                }
            }
        }
        list
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Breadcrumb bar with Back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChalchitraColors.Surface)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BouncyIconButton(onClick = {
                if (atRoot) onExitBrowser()
                else {
                    val parent = File(currentPath).parentFile?.absolutePath ?: rootPath
                    onNavigate(if (parent.startsWith(rootPath)) parent else rootPath)
                }
            }) {
                Icon(ChalchitraIcons.Back, contentDescription = "Up", tint = ChalchitraColors.Primary)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                breadcrumbs.forEachIndexed { idx, (label, path) ->
                    val isLast = idx == breadcrumbs.lastIndex
                    Text(
                        text = label,
                        color = if (isLast) ChalchitraColors.Primary else ChalchitraColors.TextDim,
                        fontSize = 12.5.sp,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .bouncyClick(pressedScale = 0.9f) { onNavigate(path) }
                            .padding(horizontal = 5.dp, vertical = 4.dp)
                    )
                    if (!isLast) {
                        Text("›", color = ChalchitraColors.Outline, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 2.dp))
                    }
                }
            }
            BouncyIconButton(onClick = { showNewFolder = true }) {
                Icon(ChalchitraIcons.Plus, contentDescription = "New Folder", tint = ChalchitraColors.Primary, modifier = Modifier.size(20.dp))
            }
        }

        // Compact sort & filter toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChalchitraColors.Surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FsSortBy.entries.forEach { s ->
                val active = s == sortBy
                val arrow = if (active) (if (sortAscending) " ↑" else " ↓") else ""
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) ChalchitraColors.Primary else ChalchitraColors.SurfaceHi)
                        .bouncyClick(pressedScale = 0.92f) { onChangeSort(s) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${s.label}$arrow",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (showNonMedia) ChalchitraColors.Secondary else ChalchitraColors.SurfaceHi)
                    .bouncyClick(pressedScale = 0.92f, onClick = onToggleNonMedia)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (showNonMedia) "All Files" else "Media Only",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showNonMedia) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (showHidden) ChalchitraColors.Tertiary else ChalchitraColors.SurfaceHi)
                    .bouncyClick(pressedScale = 0.92f, onClick = onToggleHidden)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (showHidden) "Hidden: On" else "Hidden: Off",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showHidden) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim
                )
            }
        }

        // Optional non-blocking All Files Access banner on Android 12+
        AnimatedVisibility(visible = !hasAllFilesAccess) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ChalchitraColors.SurfaceTop)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Limited folder access", color = ChalchitraColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Enable All Files Access to rename, move, copy & see all folders.", color = ChalchitraColors.Outline, fontSize = 10.5.sp)
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onRequestAllFilesAccess) {
                    Text("Enable", color = ChalchitraColors.Primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Active Copy / Move clipboard bar
        AnimatedVisibility(visible = clipboard != null) {
            clipboard?.let { clip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ChalchitraColors.Primary.copy(alpha = 0.14f))
                        .border(0.5.dp, ChalchitraColors.Primary)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${if (clip.action == ClipboardAction.MOVE) "Move" else "Copy"}: ${clip.name}",
                        color = ChalchitraColors.Primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onSetClipboard(null) }) {
                        Text("Cancel", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onPasteClipboard,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChalchitraColors.Primary,
                            contentColor = ChalchitraColors.OnPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (clip.action == ClipboardAction.MOVE) "Move Here" else "Copy Here",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = ChalchitraColors.Border)

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(ChalchitraIcons.Folder, contentDescription = null, tint = ChalchitraColors.Outline, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Folder is empty", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.TextDim)
                    Text(
                        if (!hasAllFilesAccess) "Tap Enable above to grant full folder access." else "No matching files here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChalchitraColors.Outline
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.path }) { item ->
                    FsRow(
                        item = item,
                        onOpen = {
                            if (item.isDirectory) onNavigate(item.path)
                            else if (item.isVideo || item.isAudio) onPlayFile(item)
                        },
                        onPlayFolder = { onPlayFolder(item.path) },
                        onAddToPlaylist = {
                            onAddToPlaylist(
                                MediaEntry(
                                    uri = File(item.path).toURI().toString(),
                                    title = item.name,
                                    sizeBytes = item.sizeBytes,
                                    folderName = File(item.path).parentFile?.name ?: "",
                                    isAudio = item.isAudio,
                                )
                            )
                        },
                        onRename = {
                            renameTarget = item
                            renameInput = item.name
                        },
                        onCopy = {
                            onSetClipboard(FsClipboard(item.path, item.name, ClipboardAction.COPY))
                        },
                        onMove = {
                            onSetClipboard(FsClipboard(item.path, item.name, ClipboardAction.MOVE))
                        },
                        onMoveToBin = { onMoveFileToBin(item) },
                        onDelete = { deleteTarget = item },
                        onDetails = { detailsTarget = item },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    // Dialogs
    if (showNewFolder) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            containerColor = ChalchitraColors.Surface,
            title = { Text("New Folder", color = ChalchitraColors.Text) },
            text = {
                OutlinedTextField(
                    value = folderNameInput,
                    onValueChange = { folderNameInput = it },
                    placeholder = { Text("Folder name", color = ChalchitraColors.Outline) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChalchitraColors.Primary,
                        unfocusedBorderColor = ChalchitraColors.BorderHi,
                        focusedTextColor = ChalchitraColors.Text,
                        unfocusedTextColor = ChalchitraColors.Text
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFolder(folderNameInput)
                        folderNameInput = ""
                        showNewFolder = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChalchitraColors.Primary, contentColor = ChalchitraColors.OnPrimary)
                ) { Text("Create", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolder = false }) { Text("Cancel", color = ChalchitraColors.TextDim) }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Rename", color = ChalchitraColors.Text) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChalchitraColors.Primary,
                        unfocusedBorderColor = ChalchitraColors.BorderHi,
                        focusedTextColor = ChalchitraColors.Text,
                        unfocusedTextColor = ChalchitraColors.Text
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameItem(target, renameInput)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChalchitraColors.Primary, contentColor = ChalchitraColors.OnPrimary)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = ChalchitraColors.TextDim) }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Delete Permanently?", color = ChalchitraColors.Error) },
            text = {
                Text(
                    if (target.isDirectory) "Delete folder \"${target.name}\" and all files inside it? This cannot be undone."
                    else "Permanently delete \"${target.name}\" from storage?",
                    color = ChalchitraColors.TextDim,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItemForever(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChalchitraColors.Error, contentColor = ChalchitraColors.OnError)
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = ChalchitraColors.TextDim) }
            }
        )
    }

    detailsTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { detailsTarget = null },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Details", color = ChalchitraColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(target.name, color = ChalchitraColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Path: ${target.path}", color = ChalchitraColors.TextDim, fontSize = 11.5.sp)
                    if (target.isDirectory) {
                        Text("Contents: ${target.childDirCount} folder(s) · ${target.childMediaCount} media", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    } else {
                        Text("Size: ${MediaUtils.formatBytes(target.sizeBytes)}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    }
                    if (target.lastModifiedMs > 0L) {
                        Text("Modified: ${MediaUtils.formatRelativeDate(target.lastModifiedMs)}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsTarget = null }) { Text("Close", color = ChalchitraColors.Primary) }
            }
        )
    }
}

@Composable
private fun FsRow(
    item: FsItem,
    onOpen: () -> Unit,
    onPlayFolder: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onMoveToBin: () -> Unit,
    onDelete: () -> Unit,
    onDetails: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val (icon, tint) = when {
        item.isDirectory -> ChalchitraIcons.Folder to ChalchitraColors.Primary
        item.isVideo -> ChalchitraIcons.VideoTab to ChalchitraColors.Primary
        item.isAudio -> ChalchitraIcons.AudioTab to ChalchitraColors.Secondary
        item.isSubtitle -> ChalchitraIcons.Playlist to ChalchitraColors.Tertiary
        else -> ChalchitraIcons.Storage to ChalchitraColors.Outline
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(ChalchitraColors.Surface)
            .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(13.dp))
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, color = ChalchitraColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val meta = if (item.isDirectory) {
                buildString {
                    if (item.childDirCount > 0) append("${item.childDirCount} folder${if (item.childDirCount == 1) "" else "s"}")
                    if (item.childMediaCount > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${item.childMediaCount} media")
                    }
                    if (isEmpty()) append("Empty folder")
                }
            } else {
                buildString {
                    append(MediaUtils.formatBytes(item.sizeBytes))
                    if (item.lastModifiedMs > 0L) {
                        append(" · ")
                        append(MediaUtils.formatRelativeDate(item.lastModifiedMs))
                    }
                }
            }
            Text(meta, color = ChalchitraColors.Outline, fontSize = 11.sp, maxLines = 1)
        }
        Box {
            BouncyIconButton(onClick = { menuOpen = true }) {
                Icon(ChalchitraIcons.MoreVert, contentDescription = "Options", tint = ChalchitraColors.TextDim, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = ChalchitraColors.SurfaceTop
            ) {
                if (item.isDirectory) {
                    DropdownMenuItem(text = { Text("Open", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onOpen() })
                    if (item.childMediaCount > 0) {
                        DropdownMenuItem(text = { Text("Play All Media", color = ChalchitraColors.Primary) }, onClick = { menuOpen = false; onPlayFolder() })
                    }
                } else if (item.isVideo || item.isAudio) {
                    DropdownMenuItem(text = { Text("Play", color = ChalchitraColors.Primary) }, onClick = { menuOpen = false; onOpen() })
                    DropdownMenuItem(text = { Text("Add to Playlist", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onAddToPlaylist() })
                }
                DropdownMenuItem(text = { Text("Rename", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onRename() })
                DropdownMenuItem(text = { Text("Copy", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onCopy() })
                DropdownMenuItem(text = { Text("Move", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onMove() })
                if (!item.isDirectory && (item.isVideo || item.isAudio)) {
                    DropdownMenuItem(text = { Text("Move to Recycle Bin", color = ChalchitraColors.Pink) }, onClick = { menuOpen = false; onMoveToBin() })
                }
                DropdownMenuItem(text = { Text("Delete Permanently", color = ChalchitraColors.Error) }, onClick = { menuOpen = false; onDelete() })
                DropdownMenuItem(text = { Text("Details", color = ChalchitraColors.TextDim) }, onClick = { menuOpen = false; onDetails() })
            }
        }
    }
}
