package com.kvdownload.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvdownload.app.api.GalleryFolder
import com.kvdownload.app.api.GalleryItem
import com.kvdownload.app.api.PhoneTransferState
import com.kvdownload.app.api.RetrofitClient
import com.kvdownload.app.api.SavedPhoneFile
import com.kvdownload.app.player.MediaKind
import com.kvdownload.app.player.MediaPlayRequest
import com.kvdownload.app.storage.PhoneDownloadManager
import com.kvdownload.app.ui.adaptive.LocalBottomChromePadding
import com.kvdownload.app.ui.adaptive.LocalWindowState
import com.kvdownload.app.ui.components.AppleIconPillButton
import com.kvdownload.app.ui.components.ApplePrimaryButton
import com.kvdownload.app.ui.components.AppleScreenHeader
import com.kvdownload.app.ui.components.AppleSearchField
import com.kvdownload.app.ui.components.AppleSegmentedControl
import com.kvdownload.app.ui.components.AppleTonalButton
import com.kvdownload.app.ui.components.AstryxCard
import com.kvdownload.app.ui.components.AstryxMediaThumbnail
import com.kvdownload.app.ui.components.AstryxStatusBadge
import com.kvdownload.app.ui.components.AstryxTone
import com.kvdownload.app.ui.theme.LocalAstryxPalette
import com.kvdownload.app.ui.theme.tabular
import kotlinx.coroutines.launch

@Composable
fun MediaGalleryScreen(
    phoneDownloadManager: PhoneDownloadManager,
    onPlayMedia: (MediaPlayRequest) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val windowState = LocalWindowState.current
    val bottomChromePadding = LocalBottomChromePadding.current
    val palette = LocalAstryxPalette.current
    val hPad = windowState.contentHorizontalPaddingDp.dp

    val savedFiles by phoneDownloadManager.savedFiles.collectAsState()
    val phoneTransfers by phoneDownloadManager.transfers.collectAsState()

    var sourceTab by remember { mutableStateOf("server") } // "server" | "phone"
    var serverItems by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    var serverFolders by remember { mutableStateOf<List<GalleryFolder>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("all") }
    var selectedServerFolder by remember { mutableStateOf("") }
    var selectedPhoneFolder by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("newest") }
    var showSortMenu by remember { mutableStateOf(false) }
    var groupByFolder by remember { mutableStateOf(true) }

    var pendingDeleteServer by remember { mutableStateOf<GalleryItem?>(null) }
    var pendingDeletePhone by remember { mutableStateOf<SavedPhoneFile?>(null) }
    var pendingDeleteFolder by remember { mutableStateOf<Pair<String, List<SavedPhoneFile>>?>(null) }
    var pendingDeleteAllPhone by remember { mutableStateOf(false) }

    fun loadServerGallery() {
        isLoading = true
        scope.launch {
            try {
                val res = RetrofitClient.getApi().getGallery(sort = sortBy)
                serverItems = res.items
                serverFolders = res.folders
            } catch (e: Exception) {
                onShowMessage(e.message ?: "Failed to load server gallery")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(sortBy) {
        loadServerGallery()
    }

    val phoneFolders = remember(savedFiles) {
        savedFiles.groupBy { phoneDownloadManager.vaultFolderOf(it) }
            .map { (name, items) -> name to items.size }
            .sortedBy { it.first.lowercase() }
    }

    val filteredServerItems = remember(serverItems, categoryFilter, selectedServerFolder, searchQuery, sortBy) {
        val q = searchQuery.trim().lowercase()
        val list = serverItems.filter { item ->
            val matchCat = categoryFilter == "all" || item.type == categoryFilter
            val matchFolder = selectedServerFolder.isBlank() ||
                item.channel.equals(selectedServerFolder, ignoreCase = true) ||
                item.group.equals(selectedServerFolder, ignoreCase = true) ||
                item.path.contains("/$selectedServerFolder/", ignoreCase = true)
            val matchSearch = q.isBlank() ||
                item.displayTitle().lowercase().contains(q) ||
                (item.channel ?: "").lowercase().contains(q) ||
                (item.group ?: "").lowercase().contains(q) ||
                (item.platform ?: "").lowercase().contains(q)
            matchCat && matchFolder && matchSearch
        }

        when (sortBy) {
            "oldest" -> list.sortedBy { it.modTime }
            "size_desc" -> list.sortedByDescending { it.sizeInBytes }
            "size_asc" -> list.sortedBy { it.sizeInBytes }
            "name_asc" -> list.sortedBy { it.displayTitle().lowercase() }
            "name_desc" -> list.sortedByDescending { it.displayTitle().lowercase() }
            "channel_asc" -> list.sortedBy { (it.channel ?: "zzz").lowercase() }
            else -> list.sortedByDescending { it.modTime }
        }
    }

    val filteredPhoneFiles = remember(savedFiles, categoryFilter, selectedPhoneFolder, searchQuery, sortBy) {
        val q = searchQuery.trim().lowercase()
        val list = savedFiles.filter { f ->
            val matchCat = when (categoryFilter) {
                "all" -> true
                "photo" -> f.category == "photo" || f.category == "image"
                else -> f.category == categoryFilter
            }
            val matchFolder = selectedPhoneFolder.isBlank() ||
                phoneDownloadManager.vaultFolderOf(f).equals(selectedPhoneFolder, ignoreCase = true)
            val matchSearch = q.isBlank() ||
                f.title.lowercase().contains(q) ||
                f.fileName.lowercase().contains(q) ||
                (f.channel ?: "").lowercase().contains(q) ||
                f.relativePath.lowercase().contains(q)
            matchCat && matchFolder && matchSearch
        }

        when (sortBy) {
            "oldest" -> list.sortedBy { it.savedAt }
            "size_desc" -> list.sortedByDescending { it.sizeBytes }
            "size_asc" -> list.sortedBy { it.sizeBytes }
            "name_asc" -> list.sortedBy { it.title.lowercase() }
            "name_desc" -> list.sortedByDescending { it.title.lowercase() }
            "channel_asc" -> list.sortedBy { (it.channel ?: "zzz").lowercase() }
            else -> list.sortedByDescending { it.savedAt }
        }
    }

    fun shareVaultFiles(files: List<SavedPhoneFile>, label: String) {
        if (!phoneDownloadManager.shareSavedFiles(files, context)) {
            onShowMessage("Unable to share \"$label\"")
        }
    }

    fun playServerItem(item: GalleryItem) {
        val saved = phoneDownloadManager.findSavedForGallery(item.path)
        val kind = when (item.type) {
            "photo", "image" -> MediaKind.IMAGE
            "audio" -> MediaKind.AUDIO
            else -> MediaKind.VIDEO
        }
        val serverInline = RetrofitClient.downloadGalleryUrl(item.path, inline = true)
        onPlayMedia(
            MediaPlayRequest(
                id = "gallery:${item.path}",
                title = item.displayTitle(),
                subtitle = item.channel ?: item.platform ?: item.humanSize,
                thumbnailUrl = RetrofitClient.galleryThumbnailUrl(item),
                primaryUrl = saved?.contentUri ?: serverInline,
                fallbackUrl = "$serverInline&compat=1",
                kind = kind,
                isLocalUri = saved != null,
                onSaveToPhone = {
                    phoneDownloadManager.saveGalleryItemToPhone(item)
                    onShowMessage("Saving to Private Vault...")
                },
                onShare = saved?.let { savedFile ->
                    { shareVaultFiles(listOf(savedFile), savedFile.title) }
                }
            )
        )
    }

    fun playPhoneFile(file: SavedPhoneFile) {
        val kind = when {
            file.category == "photo" || file.category == "image" || file.mimeType.startsWith("image/") -> MediaKind.IMAGE
            file.category == "audio" || file.mimeType.startsWith("audio/") -> MediaKind.AUDIO
            else -> MediaKind.VIDEO
        }
        onPlayMedia(
            MediaPlayRequest(
                id = "phone:${file.id}",
                title = file.title,
                subtitle = file.relativePath,
                thumbnailUrl = file.thumbnailUri ?: if (kind == MediaKind.IMAGE) file.contentUri else null,
                primaryUrl = file.contentUri,
                kind = kind,
                isLocalUri = true,
                onShare = { shareVaultFiles(listOf(file), file.title) }
            )
        )
    }

    val hasSidebarFolders = (sourceTab == "server" && serverFolders.isNotEmpty()) ||
        (sourceTab == "phone" && phoneFolders.isNotEmpty())
    val showLeftFolderSidebar = windowState.isTwoPane && hasSidebarFolders

    Row(modifier = Modifier.fillMaxSize()) {
        if (showLeftFolderSidebar) {
            val activeFolders: List<Pair<String, Int>> = if (sourceTab == "server") {
                serverFolders.map { it.name to it.fileCount }
            } else {
                phoneFolders
            }
            val selectedName = if (sourceTab == "server") selectedServerFolder else selectedPhoneFolder
            val totalCount = if (sourceTab == "server") serverItems.size else savedFiles.size

            val sidebarMod = if (windowState.isBook) {
                Modifier
                    .weight(0.32f)
                    .fillMaxHeight()
            } else {
                Modifier
                    .fillMaxWidth(0.24f)
                    .widthIn(min = 210.dp, max = 270.dp)
                    .fillMaxHeight()
            }

            LazyColumn(
                modifier = sidebarMod.background(palette.surface),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Text(
                        text = if (sourceTab == "server") "NAS FOLDERS (${activeFolders.size})" else "VAULT FOLDERS (${activeFolders.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                item {
                    FolderSidebarRow(
                        label = "All Media",
                        count = totalCount,
                        selected = selectedName.isBlank(),
                        onClick = {
                            if (sourceTab == "server") selectedServerFolder = "" else selectedPhoneFolder = ""
                        }
                    )
                }
                items(activeFolders, key = { it.first }) { (folderName, count) ->
                    FolderSidebarRow(
                        label = folderName,
                        count = count,
                        selected = selectedName == folderName,
                        onClick = {
                            if (sourceTab == "server") {
                                selectedServerFolder = if (selectedServerFolder == folderName) "" else folderName
                            } else {
                                selectedPhoneFolder = if (selectedPhoneFolder == folderName) "" else folderName
                            }
                        }
                    )
                }
            }
            if (windowState.isBook) {
                Spacer(Modifier.width(windowState.hingeGapDp.dp))
            } else {
                VerticalDivider(thickness = 0.5.dp, color = palette.divider)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val adaptiveCols = (((maxWidth - hPad * 2 + 12.dp) / 292.dp).toInt()).coerceIn(1, 4)
            LazyVerticalGrid(
                columns = GridCells.Fixed(adaptiveCols),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = hPad,
                    end = hPad,
                    top = 8.dp,
                    bottom = bottomChromePadding
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppleScreenHeader(
                        title = "Library",
                        subtitle = if (sourceTab == "server") {
                            "${filteredServerItems.size} of ${serverItems.size} server items"
                        } else {
                            "${filteredPhoneFiles.size} private items on device"
                        },
                        trailing = {
                            if (sourceTab == "server") {
                                AppleIconPillButton(
                                    icon = Icons.AutoMirrored.Filled.DriveFileMove,
                                    contentDescription = "Auto-organize server folders",
                                    onClick = {
                                        scope.launch {
                                            try {
                                                val res = RetrofitClient.getApi().organizeLibrary()
                                                onShowMessage("Organized (${res.movedFiles} files moved)")
                                                loadServerGallery()
                                            } catch (e: Exception) {
                                                onShowMessage(e.message ?: "Organize failed")
                                            }
                                        }
                                    }
                                )
                                AppleIconPillButton(
                                    icon = Icons.Default.Refresh,
                                    contentDescription = "Refresh library",
                                    onClick = { loadServerGallery() }
                                )
                            } else if (savedFiles.isNotEmpty()) {
                                AppleIconPillButton(
                                    icon = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete all private files",
                                    tint = palette.error,
                                    onClick = { pendingDeleteAllPhone = true }
                                )
                            }
                        }
                    )

                    AppleSegmentedControl(
                        items = listOf(
                            "Server (${serverItems.size})",
                            "Vault (${savedFiles.size})"
                        ),
                        selectedIndex = if (sourceTab == "server") 0 else 1,
                        onSelect = { idx -> sourceTab = if (idx == 0) "server" else "phone" },
                        modifier = if (windowState.isTwoPane) {
                            Modifier.widthIn(max = 420.dp).fillMaxWidth()
                        } else {
                            Modifier.fillMaxWidth()
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppleSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search title, channel or folder...",
                            modifier = Modifier.weight(1f)
                        )

                        AppleIconPillButton(
                            icon = if (groupByFolder) Icons.Default.Layers else Icons.AutoMirrored.Filled.List,
                            contentDescription = if (groupByFolder) "Grouped by folder" else "Flat list",
                            active = groupByFolder,
                            onClick = { groupByFolder = !groupByFolder }
                        )

                        Box {
                            AppleIconPillButton(
                                icon = Icons.Default.Tune,
                                contentDescription = "Sort options",
                                onClick = { showSortMenu = true }
                            )
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                listOf(
                                    "newest",
                                    "oldest",
                                    "size_desc",
                                    "size_asc",
                                    "name_asc",
                                    "name_desc",
                                    "channel_asc"
                                ).forEach { mode ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                sortLabel(mode) + if (sortBy == mode) " (Active)" else ""
                                            )
                                        },
                                        onClick = {
                                            sortBy = mode
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Category Segmented / Filter Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "all" to "All",
                            "video" to "Videos",
                            "audio" to "Audio",
                            "photo" to "Photos"
                        ).forEach { (key, label) ->
                            val selected = categoryFilter == key
                            AppleTonalButton(
                                text = label,
                                accentTinted = selected,
                                onClick = { categoryFilter = key }
                            )
                        }

                        if (sourceTab == "server" && selectedServerFolder.isNotBlank()) {
                            AppleTonalButton(
                                text = "Save ZIP",
                                icon = Icons.Default.FolderZip,
                                accentTinted = true,
                                onClick = {
                                    phoneDownloadManager.saveZipArchiveToPhone(
                                        zipUrl = RetrofitClient.folderZipUrl(selectedServerFolder),
                                        archiveLabel = selectedServerFolder,
                                        channelOrGroup = selectedServerFolder
                                    )
                                    onShowMessage("Saving ZIP for \"$selectedServerFolder\" to Downloads/KV Download")
                                }
                            )
                        }
                    }

                    // Horizontal Folder Filter Bar on Compact Phones (for both Server & Vault!)
                    if (!showLeftFolderSidebar && hasSidebarFolders) {
                        val folderChoices = if (sourceTab == "server") {
                            serverFolders.map { it.name to it.fileCount }
                        } else {
                            phoneFolders
                        }
                        val activeFolder = if (sourceTab == "server") selectedServerFolder else selectedPhoneFolder

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppleTonalButton(
                                text = "All Folders",
                                accentTinted = activeFolder.isBlank(),
                                onClick = {
                                    if (sourceTab == "server") selectedServerFolder = "" else selectedPhoneFolder = ""
                                }
                            )
                            folderChoices.forEach { (fname, fcount) ->
                                AppleTonalButton(
                                    text = "$fname ($fcount)",
                                    icon = Icons.Default.Folder,
                                    accentTinted = activeFolder == fname,
                                    onClick = {
                                        if (sourceTab == "server") {
                                            selectedServerFolder = if (selectedServerFolder == fname) "" else fname
                                        } else {
                                            selectedPhoneFolder = if (selectedPhoneFolder == fname) "" else fname
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (sourceTab == "server") {
                if (isLoading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = palette.accent)
                        }
                    }
                } else if (filteredServerItems.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyGalleryCard("No Server Media", "Completed server downloads appear here.")
                    }
                } else if (groupByFolder && selectedServerFolder.isBlank()) {
                    val sections = filteredServerItems.groupBy { it.channel ?: it.group ?: "General" }
                        .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                    sections.forEach { (folderTitle, sectionItems) ->
                        item(key = "hdr:$folderTitle", span = { GridItemSpan(maxLineSpan) }) {
                            FolderSectionHeader(
                                title = folderTitle,
                                count = sectionItems.size,
                                onSaveZip = if (folderTitle != "General") {
                                    {
                                        phoneDownloadManager.saveZipArchiveToPhone(
                                            zipUrl = RetrofitClient.folderZipUrl(folderTitle),
                                            archiveLabel = folderTitle,
                                            channelOrGroup = folderTitle
                                        )
                                        onShowMessage("Saving ZIP of \"$folderTitle\" to phone storage")
                                    }
                                } else null
                            )
                        }
                        items(sectionItems, key = { it.path }) { item ->
                            ServerGalleryItemCard(
                                item = item,
                                savedOnPhone = phoneDownloadManager.findSavedForGallery(item.path),
                                transfer = phoneTransfers["gallery:${item.path}"],
                                onPlay = { playServerItem(item) },
                                onSaveToPhone = {
                                    phoneDownloadManager.saveGalleryItemToPhone(item)
                                    onShowMessage("Saving \"${item.displayTitle()}\" to Private Vault")
                                },
                                onOpenSaved = { saved -> playPhoneFile(saved) },
                                onShareSaved = { saved -> shareVaultFiles(listOf(saved), saved.title) },
                                onDelete = { pendingDeleteServer = item }
                            )
                        }
                    }
                } else {
                    items(filteredServerItems, key = { it.path }) { item ->
                        ServerGalleryItemCard(
                            item = item,
                            savedOnPhone = phoneDownloadManager.findSavedForGallery(item.path),
                            transfer = phoneTransfers["gallery:${item.path}"],
                            onPlay = { playServerItem(item) },
                            onSaveToPhone = {
                                phoneDownloadManager.saveGalleryItemToPhone(item)
                                onShowMessage("Saving \"${item.displayTitle()}\" to Private Vault")
                            },
                            onOpenSaved = { saved -> playPhoneFile(saved) },
                            onShareSaved = { saved -> shareVaultFiles(listOf(saved), saved.title) },
                            onDelete = { pendingDeleteServer = item }
                        )
                    }
                }
            } else {
                val activePhone = phoneTransfers.values.filter { !it.isCompleted && it.error == null }
                if (activePhone.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        AstryxCard(emphasized = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Saving to Private Vault (${activePhone.size})", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                TextButton(onClick = { phoneDownloadManager.cancelAllTransfers() }) {
                                    Text("Cancel All", color = palette.error)
                                }
                            }
                            activePhone.forEach { tr ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { phoneDownloadManager.cancelTransfer(tr.key) },
                                        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Cancel",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { tr.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = palette.success,
                                    trackColor = palette.muted,
                                    strokeCap = StrokeCap.Round
                                )
                                Text(
                                    text = tr.statusText ?: "${(tr.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = palette.success
                                )
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.muted.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = palette.success, modifier = Modifier.size(18.dp))
                            Text(
                                text = "App-only Private Vault (${phoneDownloadManager.vaultLocationHint()}) — hidden from system Gallery and other apps; browse, play, share and delete here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                if (filteredPhoneFiles.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyGalleryCard(
                            "No Private Files Yet",
                            "Tap 'To Phone' or select Private Vault in the Browser to store encrypted/app-only media here."
                        )
                    }
                } else if (groupByFolder && selectedPhoneFolder.isBlank()) {
                    val sections = filteredPhoneFiles.groupBy { phoneDownloadManager.vaultFolderOf(it) }
                        .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                    sections.forEach { (folderTitle, sectionFiles) ->
                        item(key = "ph_hdr:$folderTitle", span = { GridItemSpan(maxLineSpan) }) {
                            FolderSectionHeader(
                                title = folderTitle,
                                count = sectionFiles.size,
                                onSaveZip = null,
                                onShareFolder = { shareVaultFiles(sectionFiles, folderTitle) },
                                onDeleteFolder = { pendingDeleteFolder = folderTitle to sectionFiles }
                            )
                        }
                        items(sectionFiles, key = { it.id }) { file ->
                            PhoneSavedItemCard(
                                file = file,
                                onPlay = { playPhoneFile(file) },
                                onShare = { shareVaultFiles(listOf(file), file.title) },
                                onDelete = { pendingDeletePhone = file }
                            )
                        }
                    }
                } else {
                    items(filteredPhoneFiles, key = { it.id }) { file ->
                        PhoneSavedItemCard(
                            file = file,
                            onPlay = { playPhoneFile(file) },
                            onShare = { shareVaultFiles(listOf(file), file.title) },
                            onDelete = { pendingDeletePhone = file }
                        )
                    }
                }
            }
        }
        }
    }

    pendingDeleteServer?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteServer = null },
            title = { Text("Delete File from Server?") },
            text = { Text("Permanently delete \"${item.displayTitle()}\" (${item.humanSize}) from server disk?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val path = item.path
                        pendingDeleteServer = null
                        scope.launch {
                            try {
                                RetrofitClient.getApi().deleteGalleryFile(path)
                                loadServerGallery()
                                onShowMessage("Deleted file from server")
                            } catch (e: Exception) {
                                onShowMessage(e.message ?: "Delete failed")
                            }
                        }
                    }
                ) { Text("Delete", color = palette.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteServer = null }) { Text("Cancel") }
            }
        )
    }

    pendingDeletePhone?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingDeletePhone = null },
            title = { Text("Remove from Private Vault?") },
            text = { Text("Delete \"${file.fileName}\" at ${file.relativePath}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = file
                        pendingDeletePhone = null
                        phoneDownloadManager.deleteSavedPhoneFile(target)
                        onShowMessage("Deleted file from Private Vault")
                    }
                ) { Text("Delete", color = palette.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePhone = null }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteFolder?.let { (folderName, files) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            title = { Text("Delete folder \"$folderName\"?") },
            text = { Text("Permanently delete ${files.size} file(s) in this folder from the Private Vault?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteFolder = null
                        phoneDownloadManager.deleteSavedPhoneFiles(files)
                        onShowMessage("Deleted folder \"$folderName\" (${files.size} files)")
                    }
                ) { Text("Delete folder", color = palette.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFolder = null }) { Text("Cancel") }
            }
        )
    }

    if (pendingDeleteAllPhone) {
        AlertDialog(
            onDismissRequest = { pendingDeleteAllPhone = false },
            title = { Text("Delete all private files?") },
            text = { Text("Permanently delete all ${savedFiles.size} file(s) stored in KV Download's Private Vault? Server copies are not affected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteAllPhone = false
                        val all = savedFiles
                        phoneDownloadManager.deleteSavedPhoneFiles(all)
                        onShowMessage("Deleted ${all.size} private file(s)")
                    }
                ) { Text("Delete all", color = palette.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAllPhone = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FolderSidebarRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAstryxPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .hoverable(interactionSource)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = when {
            selected -> palette.accentContainer
            isHovered -> palette.surfacePressed
            else -> Color.Transparent
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = if (selected) palette.accentText else palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (selected) palette.accentText else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = if (selected) palette.accentText else palette.textSecondary
            )
        }
    }
}

@Composable
private fun FolderSectionHeader(
    title: String,
    count: Int,
    onSaveZip: (() -> Unit)?,
    onShareFolder: (() -> Unit)? = null,
    onDeleteFolder: (() -> Unit)? = null
) {
    val palette = LocalAstryxPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text("($count)", style = MaterialTheme.typography.bodySmall.tabular(), color = palette.textSecondary)
            }
            if (onSaveZip != null) {
                TextButton(onClick = onSaveZip) {
                    Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("ZIP", modifier = Modifier.padding(start = 4.dp))
                }
            }
            if (onShareFolder != null) {
                TextButton(onClick = onShareFolder) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(16.dp))
                    Text("Share", color = palette.accentText, modifier = Modifier.padding(start = 4.dp))
                }
            }
            if (onDeleteFolder != null) {
                TextButton(onClick = onDeleteFolder) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = palette.error, modifier = Modifier.size(16.dp))
                    Text("Delete", color = palette.error, modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
    }
}

@Composable
private fun ServerGalleryItemCard(
    item: GalleryItem,
    savedOnPhone: SavedPhoneFile?,
    transfer: PhoneTransferState?,
    onPlay: () -> Unit,
    onSaveToPhone: () -> Unit,
    onOpenSaved: (SavedPhoneFile) -> Unit,
    onShareSaved: (SavedPhoneFile) -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalAstryxPalette.current
    val isPhoto = item.type == "photo" || item.type == "image"

    AstryxCard(contentPadding = PaddingValues(12.dp)) {
        AstryxMediaThumbnail(
            imageUrl = RetrofitClient.galleryThumbnailUrl(item),
            mediaType = item.type,
            badgeText = item.channel ?: item.platform,
            durationText = item.duration ?: item.humanSize,
            showPlayOverlay = true,
            onClick = onPlay
        )

        Text(
            text = item.displayTitle(),
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AstryxStatusBadge(item.type.uppercase(), AstryxTone.Accent)
            if (item.humanSize.isNotBlank()) AstryxStatusBadge(item.humanSize, AstryxTone.Neutral)
            item.platform?.takeIf { it.isNotBlank() }?.let { AstryxStatusBadge(it, AstryxTone.Info) }
        }

        if (transfer != null && !transfer.isCompleted && transfer.error == null) {
            LinearProgressIndicator(
                progress = { transfer.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = palette.success,
                trackColor = palette.muted,
                strokeCap = StrokeCap.Round
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ApplePrimaryButton(
                text = if (isPhoto) "View" else "Play",
                icon = if (isPhoto) Icons.Default.Image else Icons.Default.PlayArrow,
                compact = true,
                onClick = onPlay,
                modifier = Modifier.weight(1f)
            )
            if (savedOnPhone != null) {
                AppleTonalButton(
                    text = "Saved",
                    icon = Icons.Default.CheckCircle,
                    accentTinted = true,
                    compact = true,
                    onClick = { onOpenSaved(savedOnPhone) },
                    modifier = Modifier.weight(1f)
                )
                AppleIconPillButton(
                    icon = Icons.Default.Share,
                    contentDescription = "Share saved file",
                    tint = palette.accentText,
                    onClick = { onShareSaved(savedOnPhone) }
                )
            } else {
                AppleTonalButton(
                    text = "To Phone",
                    icon = Icons.Default.SaveAlt,
                    compact = true,
                    onClick = onSaveToPhone,
                    modifier = Modifier.weight(1f)
                )
            }
            AppleIconPillButton(
                icon = Icons.Default.DeleteOutline,
                contentDescription = "Delete from server",
                tint = palette.error,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun PhoneSavedItemCard(
    file: SavedPhoneFile,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalAstryxPalette.current
    val isPhoto = file.category == "photo" || file.category == "image" || file.mimeType.startsWith("image/")
    val isPlayable = file.category == "video" || file.category == "audio" || isPhoto

    AstryxCard(contentPadding = PaddingValues(12.dp)) {
        if (isPlayable) {
            AstryxMediaThumbnail(
                imageUrl = file.thumbnailUri ?: if (isPhoto) file.contentUri else null,
                mediaType = file.category,
                badgeText = file.channel ?: "PRIVATE",
                durationText = PhoneDownloadManager.formatFileSize(file.sizeBytes),
                showPlayOverlay = true,
                onClick = onPlay
            )
        }

        Text(
            text = file.title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AstryxStatusBadge("PRIVATE", AstryxTone.Success, showDot = true)
            Text(
                text = "${file.relativePath} · ${PhoneDownloadManager.formatFileSize(file.sizeBytes)}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPlayable) {
                ApplePrimaryButton(
                    text = if (isPhoto) "View" else "Play",
                    icon = if (isPhoto) Icons.Default.Image else Icons.Default.PlayArrow,
                    compact = true,
                    onClick = onPlay,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    AstryxStatusBadge("APP VAULT ONLY", AstryxTone.Neutral)
                }
            }
            AppleTonalButton(
                text = "Share",
                icon = Icons.Default.Share,
                accentTinted = true,
                compact = true,
                onClick = onShare,
                modifier = Modifier.weight(1f)
            )
            AppleIconPillButton(
                icon = Icons.Default.DeleteOutline,
                contentDescription = "Delete private file",
                tint = palette.error,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun EmptyGalleryCard(title: String, body: String) {
    val palette = LocalAstryxPalette.current
    AstryxCard(contentPadding = PaddingValues(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = palette.accentText
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

private fun sortLabel(mode: String): String = when (mode) {
    "oldest" -> "Oldest"
    "size_desc" -> "Largest"
    "size_asc" -> "Smallest"
    "name_asc" -> "Title A-Z"
    "name_desc" -> "Title Z-A"
    "channel_asc" -> "Channel"
    else -> "Newest"
}
