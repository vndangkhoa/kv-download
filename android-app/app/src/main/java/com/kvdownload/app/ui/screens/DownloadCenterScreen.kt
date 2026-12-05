package com.kvdownload.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kvdownload.app.api.AV01Resolver
import com.kvdownload.app.api.DownloadTask
import com.kvdownload.app.api.EnqueueItemInput
import com.kvdownload.app.api.PhoneTransferState
import com.kvdownload.app.api.QueueAddRequest
import com.kvdownload.app.api.RetrofitClient
import com.kvdownload.app.api.SavedPhoneFile
import com.kvdownload.app.api.ScanEntry
import com.kvdownload.app.api.TaskGroup
import com.kvdownload.app.api.XTwitterResolver
import com.kvdownload.app.player.MediaKind
import com.kvdownload.app.player.MediaPlayRequest
import com.kvdownload.app.storage.HlsSegmentDownloader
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
import com.kvdownload.app.ui.components.AstryxStatPill
import com.kvdownload.app.ui.components.AstryxStatusBadge
import com.kvdownload.app.ui.components.AstryxTone
import com.kvdownload.app.ui.theme.LocalAstryxPalette
import com.kvdownload.app.ui.theme.tabular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

private val COMPOSER_URL_REGEX = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)

internal fun extractUrlsFromText(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    val seen = linkedSetOf<String>()
    for (m in COMPOSER_URL_REGEX.findAll(raw)) {
        val cleaned = m.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}').trim()
        if (cleaned.isNotBlank()) {
            seen.add(cleaned)
        }
    }
    return seen.toList()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadCenterScreen(
    tasks: List<DownloadTask>,
    initialSharedUrl: String?,
    onSharedUrlConsumed: () -> Unit,
    phoneDownloadManager: PhoneDownloadManager,
    onRefreshQueue: () -> Unit,
    onPlayMedia: (MediaPlayRequest) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val windowState = LocalWindowState.current
    val bottomChromePadding = LocalBottomChromePadding.current
    val palette = LocalAstryxPalette.current
    val hPad = windowState.contentHorizontalPaddingDp.dp

    val savedFiles by phoneDownloadManager.savedFiles.collectAsState()
    val phoneTransfers by phoneDownloadManager.transfers.collectAsState()

    var urlText by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf("highest") }
    var showFormatMenu by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var groupedMode by remember { mutableStateOf(true) }
    var sortBy by remember { mutableStateOf("newest") }
    var showSortMenu by remember { mutableStateOf(false) }

    var showScanSheet by remember { mutableStateOf(false) }
    var scanLoading by remember { mutableStateOf(false) }
    var scanTitle by remember { mutableStateOf("Channel / Playlist") }
    var scanChannel by remember { mutableStateOf("") }
    var scanEntries by remember { mutableStateOf<List<ScanEntry>>(emptyList()) }
    var scanSelectedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    var scanAutoSelect by remember { mutableStateOf(true) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var scanJob by remember { mutableStateOf<Job?>(null) }

    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    var pendingGroupDelete by remember { mutableStateOf<TaskGroup?>(null) }

    LaunchedEffect(initialSharedUrl) {
        if (!initialSharedUrl.isNullOrBlank()) {
            urlText = if (urlText.isBlank()) initialSharedUrl else "$urlText\n$initialSharedUrl"
            onSharedUrlConsumed()
        }
    }

    val parsedUrls = remember(urlText) {
        extractUrlsFromText(urlText)
    }

    val directHlsOrAv01Url = remember(parsedUrls) {
        parsedUrls.firstOrNull { u ->
            AV01Resolver.isAV01Url(u) || HlsSegmentDownloader.looksLikeHlsUrl(u)
        }
    }

    val directXUrl = remember(parsedUrls) {
        parsedUrls.firstOrNull { u -> XTwitterResolver.isXStatusUrl(u) }
    }

    val activeCount = remember(tasks) { tasks.count { it.status == "downloading" || it.status == "queued" } }
    val doneCount = remember(tasks) { tasks.count { it.status == "completed" } }
    val failedCount = remember(tasks) { tasks.count { it.status == "failed" || it.status == "cancelled" } }

    val filteredTasks = remember(tasks, statusFilter, searchQuery, sortBy) {
        val q = searchQuery.trim().lowercase()
        val list = tasks.filter { t ->
            val matchStatus = when (statusFilter) {
                "active" -> t.status == "downloading" || t.status == "queued"
                "completed" -> t.status == "completed"
                "failed" -> t.status == "failed" || t.status == "cancelled"
                else -> true
            }
            val matchSearch = q.isBlank() ||
                t.displayTitle().lowercase().contains(q) ||
                t.displayChannel().lowercase().contains(q) ||
                (t.groupTitle ?: "").lowercase().contains(q) ||
                t.url.lowercase().contains(q)
            matchStatus && matchSearch
        }

        when (sortBy) {
            "oldest" -> list.sortedBy { it.createdAt }
            "title" -> list.sortedBy { it.displayTitle().lowercase() }
            "status" -> list.sortedBy { statusOrder(it.status) }
            else -> list.sortedByDescending { it.createdAt }
        }
    }

    val (groups, singles) = remember(filteredTasks, sortBy) {
        buildGroupsAndSingles(filteredTasks, sortBy)
    }

    fun inspectUrl(targetUrl: String) {
        scanJob?.cancel()
        showScanSheet = true
        scanLoading = true
        scanError = null
        scanTitle = "Channel / Playlist"
        scanChannel = ""
        scanEntries = emptyList()
        scanSelectedUrls = emptySet()
        scanAutoSelect = true
        scanJob = scope.launch {
            try {
                val streamOk = withContext(Dispatchers.IO) {
                    val req = Request.Builder()
                        .url(RetrofitClient.scanStreamUrl(targetUrl))
                        .header("Accept", "text/event-stream")
                        .build()
                    val call = RetrofitClient.sseHttpClient.newCall(req)
                    coroutineContext[Job]?.invokeOnCompletion { call.cancel() }
                    call.execute().use { resp ->
                        if (!resp.isSuccessful) {
                            return@withContext false
                        }
                        val source = resp.body?.source() ?: return@withContext false
                        val accumulated = mutableListOf<ScanEntry>()
                        val seenUrls = hashSetOf<String>()
                        while (!source.exhausted()) {
                            val line = source.readUtf8Line() ?: break
                            if (!line.startsWith("data:")) continue
                            val raw = line.removePrefix("data:").trim()
                            if (raw.isBlank()) continue
                            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: continue
                            when (obj.optString("type")) {
                                "meta" -> {
                                    val t = obj.optString("title").takeIf { it.isNotBlank() }
                                    val c = obj.optString("channel").ifBlank { obj.optString("uploader") }
                                    withContext(Dispatchers.Main) {
                                        if (t != null) scanTitle = t
                                        if (c.isNotBlank()) scanChannel = c
                                    }
                                }
                                "item" -> {
                                    val e = obj.optJSONObject("entry") ?: continue
                                    val entryUrl = e.optString("url").ifBlank { e.optString("webpage_url") }
                                    if (entryUrl.isBlank() || !seenUrls.add(entryUrl)) continue
                                    val durNum = e.optDouble("duration", Double.NaN)
                                    val durStr = e.optString("duration_string").takeIf { it.isNotBlank() }
                                        ?: e.optString("durationString").takeIf { it.isNotBlank() }
                                        ?: if (!durNum.isNaN() && durNum > 0) formatSecondsDuration(durNum.toLong()) else null
                                    val entry = ScanEntry(
                                        id = e.optString("id").ifBlank { entryUrl },
                                        url = entryUrl,
                                        webpage_url = e.optString("webpage_url").takeIf { it.isNotBlank() },
                                        title = e.optString("title").ifBlank { entryUrl },
                                        durationString = durStr,
                                        thumbnail = e.optString("thumbnail").takeIf { it.isNotBlank() },
                                        uploader = e.optString("uploader").takeIf { it.isNotBlank() },
                                        channel = e.optString("channel").takeIf { it.isNotBlank() },
                                        infoJsonPath = e.optString("infoJsonPath").takeIf { it.isNotBlank() }
                                    )
                                    accumulated.add(entry)
                                    val snapshot = accumulated.toList()
                                    withContext(Dispatchers.Main) {
                                        scanEntries = snapshot
                                        if (scanAutoSelect) {
                                            scanSelectedUrls = scanSelectedUrls + entry.resolvedUrl()
                                        }
                                    }
                                }
                                "done" -> {
                                    val errMsg = obj.optString("error").takeIf { it.isNotBlank() }
                                    withContext(Dispatchers.Main) {
                                        if (errMsg != null && accumulated.isEmpty()) {
                                            scanError = errMsg
                                        }
                                    }
                                    break
                                }
                            }
                        }
                        true
                    }
                }

                if (!streamOk) {
                    val res = RetrofitClient.getApi().scanUrl(targetUrl, start = 1, limit = 500)
                    if (!res.error.isNullOrBlank()) {
                        scanError = res.error
                    } else {
                        scanTitle = res.title ?: res.playlistTitle ?: "Channel / Playlist"
                        scanChannel = res.channel ?: res.uploader ?: ""
                        val list = res.entries.orEmpty().ifEmpty {
                            val u = res.webpage_url ?: targetUrl
                            listOf(
                                ScanEntry(
                                    id = res.id ?: "single",
                                    url = u,
                                    title = res.title ?: u,
                                    thumbnail = res.thumbnail,
                                    channel = scanChannel
                                )
                            )
                        }
                        scanEntries = list
                        scanSelectedUrls = list.map { it.resolvedUrl() }.toSet()
                    }
                } else if (scanEntries.isEmpty() && scanError == null) {
                    scanError = "No playable items found for this link"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (scanEntries.isEmpty()) {
                    scanError = e.message ?: "Scan failed"
                }
            } finally {
                scanLoading = false
            }
        }
    }

    fun submitToServerQueue() {
        if (parsedUrls.isEmpty() || isSubmitting) return
        isSubmitting = true
        scope.launch {
            try {
                val resp = RetrofitClient.getApi().addQueue(
                    QueueAddRequest(
                        urls = parsedUrls,
                        format = selectedFormat,
                        groupType = if (parsedUrls.size > 1) "batch" else null,
                        groupTitle = if (parsedUrls.size > 1) "Mobile Batch (${parsedUrls.size} URLs)" else null
                    )
                )
                if (resp.success) {
                    urlText = ""
                    onRefreshQueue()
                    onShowMessage("Enqueued ${parsedUrls.size} URL(s)")
                } else {
                    onShowMessage(resp.error ?: "Failed to enqueue")
                }
            } catch (e: Exception) {
                onShowMessage(e.message ?: "Request failed")
            } finally {
                isSubmitting = false
            }
        }
    }

    @Composable
    fun TelemetryRow() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AstryxStatPill("Active", "$activeCount", AstryxTone.Accent, modifier = Modifier.weight(1f))
            AstryxStatPill("Done", "$doneCount", AstryxTone.Success, modifier = Modifier.weight(1f))
            AstryxStatPill("Vault", "${savedFiles.size}", AstryxTone.Info, modifier = Modifier.weight(1f))
        }
    }

    @Composable
    fun ComposerCard() {
        AstryxCard(emphasized = parsedUrls.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "New Download",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Paste links, playlists, AV01 or .m3u8 streams",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                if (directHlsOrAv01Url != null) {
                    AstryxStatusBadge(
                        text = if (AV01Resolver.isAV01Url(directHlsOrAv01Url)) "AV01 HLS" else "M3U8",
                        tone = AstryxTone.Accent,
                        showDot = true
                    )
                } else if (directXUrl != null) {
                    AstryxStatusBadge(
                        text = "X VIDEO",
                        tone = AstryxTone.Accent,
                        showDot = true
                    )
                }
            }

            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.muted.copy(alpha = 0.45f),
                    unfocusedContainerColor = palette.muted.copy(alpha = 0.45f),
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.borderSubtle
                ),
                placeholder = {
                    Text(
                        "https://... (one URL per line)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted
                    )
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppleTonalButton(
                    text = "Paste",
                    icon = Icons.Default.ContentPaste,
                    onClick = {
                        clipboardManager.getText()?.text?.let { clip ->
                            val clean = clip.trim()
                            urlText = if (urlText.isBlank()) clean else "$urlText\n$clean"
                        }
                    }
                )

                Box {
                    AppleTonalButton(
                        text = formatLabel(selectedFormat),
                        icon = Icons.Default.Tune,
                        onClick = { showFormatMenu = true }
                    )
                    DropdownMenu(
                        expanded = showFormatMenu,
                        onDismissRequest = { showFormatMenu = false }
                    ) {
                        listOf(
                            "highest" to "Best (8K / 4K)",
                            "1080p" to "1080p MP4",
                            "720p" to "720p MP4",
                            "480p" to "480p MP4",
                            "audio" to "Audio (MP3)"
                        ).forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedFormat = value
                                    showFormatMenu = false
                                }
                            )
                        }
                    }
                }

                if (parsedUrls.size == 1) {
                    AppleTonalButton(
                        text = "Scan Items",
                        icon = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                        onClick = { inspectUrl(parsedUrls.first()) }
                    )
                }
            }

            if (directHlsOrAv01Url != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppleTonalButton(
                        text = "Preview",
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onPlayMedia(
                                MediaPlayRequest(
                                    id = "direct:${directHlsOrAv01Url.hashCode()}",
                                    title = if (AV01Resolver.isAV01Url(directHlsOrAv01Url)) "AV01 Video Stream" else "HLS M3U8 Stream",
                                    subtitle = "Direct Stream",
                                    primaryUrl = directHlsOrAv01Url,
                                    fallbackUrl = RetrofitClient.browserStreamUrl(directHlsOrAv01Url, AV01Resolver.REFERER),
                                    kind = MediaKind.VIDEO,
                                    isHls = true,
                                    referer = if (AV01Resolver.isAV01Url(directHlsOrAv01Url)) AV01Resolver.REFERER else null,
                                    onSaveToPhone = {
                                        phoneDownloadManager.saveHlsOrAV01ToPhone(
                                            url = directHlsOrAv01Url,
                                            formatPref = selectedFormat
                                        )
                                        onShowMessage("Saving M3U8 segments to Private Vault...")
                                    }
                                )
                            )
                        }
                    )
                    AppleTonalButton(
                        text = "To Vault",
                        icon = Icons.Default.PhoneAndroid,
                        accentTinted = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            phoneDownloadManager.saveHlsOrAV01ToPhone(
                                url = directHlsOrAv01Url,
                                formatPref = selectedFormat
                            )
                            onShowMessage("Saving M3U8 stream to Private Vault...")
                        }
                    )
                }
            } else if (directXUrl != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppleTonalButton(
                        text = "Preview",
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                try {
                                    onShowMessage("Resolving X video...")
                                    val tweet = XTwitterResolver.resolve(directXUrl)
                                    val best = XTwitterResolver.selectVideo(
                                        tweet,
                                        XTwitterResolver.parseStatusUrl(directXUrl)?.videoIndex ?: 0
                                    ) ?: error("No video found in this X post")
                                    val picked = if (best.variants.isNotEmpty()) {
                                        XTwitterResolver.selectVariant(best.variants, selectedFormat)
                                    } else {
                                        null
                                    }
                                    val streamUrl = picked?.url ?: best.url
                                    onPlayMedia(
                                        MediaPlayRequest(
                                            id = "x:${tweet.tweetId}:${best.id}",
                                            title = best.title.ifBlank { tweet.title },
                                            subtitle = tweet.channel,
                                            thumbnailUrl = best.thumbnail ?: tweet.thumbnail,
                                            primaryUrl = streamUrl,
                                            fallbackUrl = RetrofitClient.browserStreamUrl(streamUrl, tweet.referer),
                                            kind = MediaKind.VIDEO,
                                            referer = tweet.referer,
                                            onSaveToPhone = {
                                                phoneDownloadManager.saveXVideoToPhone(
                                                    url = directXUrl,
                                                    title = best.title.ifBlank { tweet.title },
                                                    formatPref = selectedFormat,
                                                    channel = tweet.channel,
                                                    referer = tweet.referer
                                                )
                                                onShowMessage("Saving X video to Private Vault...")
                                            }
                                        )
                                    )
                                } catch (e: Exception) {
                                    onShowMessage("X resolve failed: ${e.message}")
                                }
                            }
                        }
                    )
                    AppleTonalButton(
                        text = "Save to Vault",
                        icon = Icons.Default.PhoneAndroid,
                        accentTinted = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            phoneDownloadManager.saveXVideoToPhone(
                                url = directXUrl,
                                formatPref = selectedFormat
                            )
                            onShowMessage("Saving X video to Private Vault...")
                        }
                    )
                }
            }

            ApplePrimaryButton(
                text = if (parsedUrls.size > 1) "Download ${parsedUrls.size} Links" else "Queue Download",
                icon = Icons.Default.Download,
                enabled = parsedUrls.isNotEmpty() && !isSubmitting,
                loading = isSubmitting,
                onClick = { submitToServerQueue() },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    @Composable
    fun ActivePhoneTransfersCard() {
        val activeTransfers = phoneTransfers.values.filter { !it.isCompleted || it.error != null }.take(4)
        if (activeTransfers.isEmpty()) return

        AstryxCard(emphasized = true, contentPadding = PaddingValues(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Phone Transfers (${activeTransfers.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
                TextButton(onClick = { phoneDownloadManager.clearCompletedTransferBadges() }) {
                    Text("Clear")
                }
            }
            activeTransfers.forEach { tr ->
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!tr.isCompleted && tr.error == null) {
                            IconButton(
                                onClick = { phoneDownloadManager.cancelTransfer(tr.key) },
                                modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Cancel transfer",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (tr.error != null) {
                        Text(tr.error, style = MaterialTheme.typography.labelSmall, color = palette.error, maxLines = 2)
                    } else {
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
    }

    @Composable
    fun QueueFilterBar() {
        val statusKeys = listOf("all", "active", "completed", "failed")
        val statusLabels = listOf(
            "All (${tasks.size})",
            "Active ($activeCount)",
            "Done ($doneCount)",
            "Failed ($failedCount)"
        )
        val selectedIdx = statusKeys.indexOf(statusFilter).coerceAtLeast(0)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppleSegmentedControl(
                items = statusLabels,
                selectedIndex = selectedIdx,
                onSelect = { idx -> statusFilter = statusKeys[idx] },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppleSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search title, channel or group...",
                    modifier = Modifier.weight(1f)
                )

                AppleIconPillButton(
                    icon = if (groupedMode) Icons.Default.Layers else Icons.AutoMirrored.Filled.List,
                    contentDescription = if (groupedMode) "Grouped view" else "Flat list",
                    active = groupedMode,
                    onClick = { groupedMode = !groupedMode }
                )

                Box {
                    AppleIconPillButton(
                        icon = Icons.Default.Tune,
                        contentDescription = "Sort queue",
                        onClick = { showSortMenu = true }
                    )
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        listOf("newest", "oldest", "status", "title").forEach { s ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Sort: ${s.replaceFirstChar { it.uppercase() }}" +
                                            if (sortBy == s) " (Active)" else ""
                                    )
                                },
                                onClick = {
                                    sortBy = s
                                    showSortMenu = false
                                }
                            )
                        }
                        if (doneCount > 0) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Clear Completed", color = palette.error) },
                                onClick = {
                                    showSortMenu = false
                                    scope.launch {
                                        try {
                                            RetrofitClient.getApi().clearCompleted()
                                            onRefreshQueue()
                                        } catch (_: Exception) {}
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (windowState.isTwoPane) {
        val leftWeight = if (windowState.isBook) windowState.bookLeadingPaneWeight else 0.36f
        val rightWeight = (1f - leftWeight).coerceAtLeast(0.42f)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(leftWeight)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleScreenHeader(
                    title = "Downloads",
                    subtitle = "${tasks.size} total · $activeCount active",
                    trailing = {
                        AppleIconPillButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh queue",
                            onClick = onRefreshQueue
                        )
                    }
                )
                TelemetryRow()
                ComposerCard()
                ActivePhoneTransfersCard()
            }

            Spacer(Modifier.width(if (windowState.isBook) windowState.hingeGapDp.dp else 18.dp))

            Column(
                modifier = Modifier
                    .weight(rightWeight)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QueueFilterBar()

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val adaptiveQueueCols = ((maxWidth + 12.dp) / 310.dp).toInt().coerceIn(1, 3)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(adaptiveQueueCols),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomChromePadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    if (filteredTasks.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyQueueCard()
                        }
                    } else if (groupedMode) {
                        items(groups, key = { it.groupId }, span = { GridItemSpan(maxLineSpan) }) { group ->
                            val isExpanded = expandedGroups[group.groupId] ?: (group.downloadingCount > 0 || group.tasks.size <= 3)
                            TaskGroupCardView(
                                group = group,
                                isExpanded = isExpanded,
                                onToggleExpand = { expandedGroups[group.groupId] = !isExpanded },
                                savedFiles = savedFiles,
                                phoneTransfers = phoneTransfers,
                                phoneDownloadManager = phoneDownloadManager,
                                onRetryGroup = {
                                    scope.launch {
                                        RetrofitClient.getApi().retryGroup(group.groupId)
                                        onRefreshQueue()
                                    }
                                },
                                onCancelGroup = {
                                    scope.launch {
                                        RetrofitClient.getApi().cancelGroup(group.groupId)
                                        onRefreshQueue()
                                    }
                                },
                                onRequestDeleteGroup = { pendingGroupDelete = group },
                                onRefreshQueue = onRefreshQueue,
                                onPlayMedia = onPlayMedia,
                                onShowMessage = onShowMessage
                            )
                        }
                        items(singles, key = { it.id }) { task ->
                            TaskCardView(
                                task = task,
                                savedRecord = savedFiles.firstOrNull { it.serverTaskId == task.id },
                                transfer = phoneTransfers["task:${task.id}"],
                                phoneDownloadManager = phoneDownloadManager,
                                onRefreshQueue = onRefreshQueue,
                                onPlayMedia = onPlayMedia,
                                onShowMessage = onShowMessage
                            )
                        }
                    } else {
                        items(filteredTasks, key = { it.id }) { task ->
                            TaskCardView(
                                task = task,
                                savedRecord = savedFiles.firstOrNull { it.serverTaskId == task.id },
                                transfer = phoneTransfers["task:${task.id}"],
                                phoneDownloadManager = phoneDownloadManager,
                                onRefreshQueue = onRefreshQueue,
                                onPlayMedia = onPlayMedia,
                                onShowMessage = onShowMessage
                            )
                        }
                    }
                }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = hPad,
                end = hPad,
                top = 8.dp,
                bottom = bottomChromePadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppleScreenHeader(
                    title = "Downloads",
                    subtitle = "${tasks.size} total · $activeCount active",
                    trailing = {
                        AppleIconPillButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh queue",
                            onClick = onRefreshQueue
                        )
                    }
                )
            }

            item { TelemetryRow() }
            item { ComposerCard() }
            item { ActivePhoneTransfersCard() }
            item { QueueFilterBar() }

            if (filteredTasks.isEmpty()) {
                item { EmptyQueueCard() }
            } else if (groupedMode) {
                items(groups, key = { it.groupId }) { group ->
                    val isExpanded = expandedGroups[group.groupId] ?: (group.downloadingCount > 0 || group.tasks.size <= 3)
                    TaskGroupCardView(
                        group = group,
                        isExpanded = isExpanded,
                        onToggleExpand = { expandedGroups[group.groupId] = !isExpanded },
                        savedFiles = savedFiles,
                        phoneTransfers = phoneTransfers,
                        phoneDownloadManager = phoneDownloadManager,
                        onRetryGroup = {
                            scope.launch {
                                RetrofitClient.getApi().retryGroup(group.groupId)
                                onRefreshQueue()
                            }
                        },
                        onCancelGroup = {
                            scope.launch {
                                RetrofitClient.getApi().cancelGroup(group.groupId)
                                onRefreshQueue()
                            }
                        },
                        onRequestDeleteGroup = { pendingGroupDelete = group },
                        onRefreshQueue = onRefreshQueue,
                        onPlayMedia = onPlayMedia,
                        onShowMessage = onShowMessage
                    )
                }

                items(singles, key = { it.id }) { task ->
                    TaskCardView(
                        task = task,
                        savedRecord = savedFiles.firstOrNull { it.serverTaskId == task.id },
                        transfer = phoneTransfers["task:${task.id}"],
                        phoneDownloadManager = phoneDownloadManager,
                        onRefreshQueue = onRefreshQueue,
                        onPlayMedia = onPlayMedia,
                        onShowMessage = onShowMessage
                    )
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    TaskCardView(
                        task = task,
                        savedRecord = savedFiles.firstOrNull { it.serverTaskId == task.id },
                        transfer = phoneTransfers["task:${task.id}"],
                        phoneDownloadManager = phoneDownloadManager,
                        onRefreshQueue = onRefreshQueue,
                        onPlayMedia = onPlayMedia,
                        onShowMessage = onShowMessage
                    )
                }
            }
        }
    }

    pendingGroupDelete?.let { grp ->
        AlertDialog(
            onDismissRequest = { pendingGroupDelete = null },
            title = { Text("Remove Group") },
            text = {
                Text("Remove all ${grp.tasks.size} items in \"${grp.title}\" from queue only, or also delete downloaded files on the server?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = grp.groupId
                        pendingGroupDelete = null
                        scope.launch {
                            RetrofitClient.getApi().deleteGroup(id, deleteFiles = true)
                            onRefreshQueue()
                        }
                    }
                ) { Text("Delete & Files", color = palette.error) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingGroupDelete = null }) { Text("Cancel") }
                    TextButton(
                        onClick = {
                            val id = grp.groupId
                            pendingGroupDelete = null
                            scope.launch {
                                RetrofitClient.getApi().deleteGroup(id, deleteFiles = false)
                                onRefreshQueue()
                            }
                        }
                    ) { Text("Queue Only") }
                }
            }
        )
    }

    if (showScanSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                scanJob?.cancel()
                showScanSheet = false
            },
            containerColor = palette.elevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = scanTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (scanChannel.isNotBlank()) {
                            Text(
                                text = scanChannel,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            val allUrls = scanEntries.map { it.resolvedUrl() }.toSet()
                            if (scanSelectedUrls.size == allUrls.size && allUrls.isNotEmpty()) {
                                scanAutoSelect = false
                                scanSelectedUrls = emptySet()
                            } else {
                                scanAutoSelect = true
                                scanSelectedUrls = allUrls
                            }
                        }
                    ) {
                        Text(
                            if (scanSelectedUrls.size == scanEntries.size && scanEntries.isNotEmpty())
                                "Clear (${scanEntries.size})"
                            else
                                "Select All (${scanEntries.size})"
                        )
                    }
                }

                when {
                    scanLoading && scanEntries.isEmpty() -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = palette.accent)
                            Text(
                                text = "Scanning entries...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                        }
                    }
                    scanError != null && scanEntries.isEmpty() -> {
                        Text(scanError ?: "Scan failed", color = palette.error, style = MaterialTheme.typography.bodyMedium)
                    }
                    else -> {
                        if (scanLoading) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accent)
                                Text(
                                    text = "Scanning... ${scanEntries.size} items found",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = palette.accentText
                                )
                            }
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(scanEntries, key = { it.id + it.resolvedUrl() }) { entry ->
                                val itemUrl = entry.resolvedUrl()
                                val checked = scanSelectedUrls.contains(itemUrl)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (checked) palette.accentContainer.copy(alpha = 0.5f) else palette.muted.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            scanSelectedUrls = if (checked) scanSelectedUrls - itemUrl else scanSelectedUrls + itemUrl
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = {
                                                scanSelectedUrls = if (checked) scanSelectedUrls - itemUrl else scanSelectedUrls + itemUrl
                                            }
                                        )
                                        if (!entry.thumbnail.isNullOrBlank()) {
                                            AsyncImage(
                                                model = entry.thumbnail,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(58.dp, 38.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            entry.resolvedDuration()?.let { d ->
                                                Text(
                                                    text = d,
                                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ApplePrimaryButton(
                            text = "Download Selected (${scanSelectedUrls.size})",
                            icon = Icons.Default.Download,
                            enabled = scanSelectedUrls.isNotEmpty(),
                            onClick = {
                                val chosen = scanEntries.filter { scanSelectedUrls.contains(it.resolvedUrl()) }
                                if (chosen.isEmpty()) return@ApplePrimaryButton
                                scanJob?.cancel()
                                showScanSheet = false
                                scope.launch {
                                    try {
                                        val resp = RetrofitClient.getApi().addQueue(
                                            QueueAddRequest(
                                                items = chosen.map {
                                                    EnqueueItemInput(
                                                        url = it.resolvedUrl(),
                                                        title = it.title,
                                                        thumbnail = it.thumbnail,
                                                        uploader = it.uploader ?: scanChannel,
                                                        channel = it.channel ?: scanChannel,
                                                        duration = it.resolvedDuration(),
                                                        infoJsonPath = it.infoJsonPath
                                                    )
                                                },
                                                format = selectedFormat,
                                                playlistTitle = scanTitle,
                                                channel = scanChannel.ifBlank { null },
                                                groupTitle = scanTitle,
                                                groupType = if (chosen.size > 1) "playlist" else "single"
                                            )
                                        )
                                        if (resp.success) {
                                            urlText = ""
                                            onRefreshQueue()
                                            onShowMessage("Enqueued ${chosen.size} items as \"$scanTitle\"")
                                        }
                                    } catch (e: Exception) {
                                        onShowMessage(e.message ?: "Failed")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyQueueCard() {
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
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = palette.accentText
                )
            }
            Text("No Transfers Match", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(
                text = "Paste links above or open the Browser tab to capture video streams and save privately.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun TaskGroupCardView(
    group: TaskGroup,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    savedFiles: List<SavedPhoneFile>,
    phoneTransfers: Map<String, PhoneTransferState>,
    phoneDownloadManager: PhoneDownloadManager,
    onRetryGroup: () -> Unit,
    onCancelGroup: () -> Unit,
    onRequestDeleteGroup: () -> Unit,
    onRefreshQueue: () -> Unit,
    onPlayMedia: (MediaPlayRequest) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LocalAstryxPalette.current
    AstryxCard(emphasized = group.downloadingCount > 0) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val thumb = group.tasks.firstOrNull()?.let { RetrofitClient.taskThumbnailUrl(it) }
            AsyncImage(
                model = thumb,
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp, 46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.muted),
                contentScale = ContentScale.Crop
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AstryxStatusBadge(group.platform, AstryxTone.Accent)
                    AstryxStatusBadge("${group.completedCount}/${group.tasks.size} DONE", AstryxTone.Success, showDot = true)
                    if (group.failedCount > 0) {
                        AstryxStatusBadge("${group.failedCount} FAILED", AstryxTone.Error, showDot = true)
                    }
                }
            }

            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "Collapse group" else "Expand group",
                tint = palette.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        if (group.completedCount < group.tasks.size) {
            LinearProgressIndicator(
                progress = { (group.overallPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = palette.accent,
                trackColor = palette.muted,
                strokeCap = StrokeCap.Round
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (group.completedCount > 0) {
                AppleTonalButton(
                    text = "Save (${group.completedCount})",
                    icon = Icons.Default.PhoneAndroid,
                    onClick = {
                        phoneDownloadManager.saveGroupToPhone(group.tasks)
                        onShowMessage("Saving completed items in \"${group.title}\" to phone")
                    }
                )
                AppleTonalButton(
                    text = "ZIP",
                    icon = Icons.Default.FolderZip,
                    onClick = {
                        phoneDownloadManager.saveZipArchiveToPhone(
                            zipUrl = RetrofitClient.groupZipUrl(group.groupId),
                            archiveLabel = group.title,
                            channelOrGroup = group.title
                        )
                        onShowMessage("Downloading ZIP archive to Downloads/KV Download")
                    }
                )
            }
            if (group.failedCount > 0 || group.cancelledCount > 0) {
                AppleTonalButton(
                    text = "Retry Failed",
                    icon = Icons.Default.Refresh,
                    onClick = onRetryGroup
                )
            }
            if (group.downloadingCount > 0 || group.queuedCount > 0) {
                AppleTonalButton(
                    text = "Cancel Active",
                    icon = Icons.Default.Cancel,
                    onClick = onCancelGroup
                )
            }
            AppleIconPillButton(
                icon = Icons.Default.DeleteOutline,
                contentDescription = "Delete group",
                tint = palette.error,
                onClick = onRequestDeleteGroup
            )
        }

        if (isExpanded) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
            val slice = group.tasks.take(25)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slice.forEach { task ->
                    TaskCardView(
                        task = task,
                        savedRecord = savedFiles.firstOrNull { it.serverTaskId == task.id },
                        transfer = phoneTransfers["task:${task.id}"],
                        phoneDownloadManager = phoneDownloadManager,
                        onRefreshQueue = onRefreshQueue,
                        onPlayMedia = onPlayMedia,
                        onShowMessage = onShowMessage
                    )
                }
                if (group.tasks.size > slice.size) {
                    Text(
                        text = "Showing ${slice.size} of ${group.tasks.size} items in this group",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskCardView(
    task: DownloadTask,
    savedRecord: SavedPhoneFile?,
    transfer: PhoneTransferState?,
    phoneDownloadManager: PhoneDownloadManager,
    onRefreshQueue: () -> Unit,
    onPlayMedia: (MediaPlayRequest) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalAstryxPalette.current
    val isCompleted = task.status == "completed"
    val isDownloading = task.status == "downloading"
    val isRetryable = task.status == "failed" || task.status == "cancelled"

    val lowerName = (task.mediaName ?: "").lowercase()
    val mediaKind = when {
        task.format?.contains("audio", ignoreCase = true) == true ||
            lowerName.endsWith(".mp3") || lowerName.endsWith(".m4a") ||
            lowerName.endsWith(".flac") || lowerName.endsWith(".wav") -> MediaKind.AUDIO
        lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
            lowerName.endsWith(".png") || lowerName.endsWith(".webp") -> MediaKind.IMAGE
        else -> MediaKind.VIDEO
    }
    val typeString = when (mediaKind) {
        MediaKind.AUDIO -> "audio"
        MediaKind.IMAGE -> "photo"
        MediaKind.VIDEO -> "video"
    }

    fun launchPlayback() {
        val serverInline = RetrofitClient.downloadTaskUrl(task.id, inline = true, mediaId = task.mediaId)
        onPlayMedia(
            MediaPlayRequest(
                id = "task:${task.id}",
                title = task.displayTitle(),
                subtitle = task.displayChannel(),
                thumbnailUrl = RetrofitClient.taskThumbnailUrl(task),
                primaryUrl = savedRecord?.contentUri ?: serverInline,
                fallbackUrl = "$serverInline&compat=1",
                kind = mediaKind,
                isLocalUri = savedRecord != null,
                onSaveToPhone = {
                    phoneDownloadManager.saveTaskToPhone(task)
                    onShowMessage("Saving to Private Vault...")
                },
                onShare = if (savedRecord != null) {
                    {
                        if (!phoneDownloadManager.shareSavedFiles(listOf(savedRecord), context)) {
                            onShowMessage("Unable to open Share sheet for this file")
                        }
                    }
                } else null
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.card,
        border = BorderStroke(0.5.dp, if (isDownloading) palette.accent.copy(alpha = 0.45f) else palette.borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            AstryxMediaThumbnail(
                imageUrl = RetrofitClient.taskThumbnailUrl(task),
                mediaType = typeString,
                badgeText = task.platform ?: task.format?.uppercase(),
                durationText = task.duration ?: task.humanSize,
                showPlayOverlay = isCompleted,
                onClick = if (isCompleted) ::launchPlayback else null
            )

            Text(
                text = task.displayTitle(),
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
                AstryxStatusBadge(
                    text = task.status.uppercase(),
                    tone = when (task.status) {
                        "completed" -> AstryxTone.Success
                        "downloading" -> AstryxTone.Accent
                        "queued" -> AstryxTone.Info
                        else -> AstryxTone.Error
                    },
                    showDot = true
                )
                AstryxStatusBadge(task.displayChannel(), AstryxTone.Neutral)
                task.humanSize?.let { AstryxStatusBadge(it, AstryxTone.Neutral) }
            }

            if (!isCompleted && task.errorMessage.isNullOrBlank()) {
                LinearProgressIndicator(
                    progress = { (task.percent / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = palette.accent,
                    trackColor = palette.muted,
                    strokeCap = StrokeCap.Round
                )
                if (isDownloading) {
                    Text(
                        text = "${task.percent.toInt()}% · ${task.speed ?: "..."} ${task.eta?.let { "· ETA $it" } ?: ""}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = palette.accentText
                    )
                }
            }

            if (!task.errorMessage.isNullOrBlank()) {
                Text(
                    text = task.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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
                Text(
                    text = transfer.statusText ?: "Saving ${(transfer.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = palette.success
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCompleted) {
                    ApplePrimaryButton(
                        text = if (mediaKind == MediaKind.IMAGE) "View" else "Play",
                        icon = Icons.Default.PlayArrow,
                        compact = true,
                        onClick = ::launchPlayback,
                        modifier = Modifier.weight(1f)
                    )
                    if (savedRecord != null) {
                        AppleTonalButton(
                            text = "Private",
                            icon = Icons.Default.CheckCircle,
                            accentTinted = true,
                            compact = true,
                            onClick = ::launchPlayback,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        AppleTonalButton(
                            text = "To Phone",
                            icon = Icons.Default.SaveAlt,
                            compact = true,
                            onClick = {
                                phoneDownloadManager.saveTaskToPhone(task)
                                onShowMessage("Saving \"${task.displayTitle()}\" to Private Vault")
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (isRetryable) {
                    AppleTonalButton(
                        text = "Retry",
                        icon = Icons.Default.Refresh,
                        accentTinted = true,
                        compact = true,
                        onClick = {
                            scope.launch {
                                RetrofitClient.getApi().retryTask(task.id)
                                onRefreshQueue()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    AppleTonalButton(
                        text = "Cancel",
                        icon = Icons.Default.Cancel,
                        compact = true,
                        onClick = {
                            scope.launch {
                                RetrofitClient.getApi().cancelTask(task.id)
                                onRefreshQueue()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isCompleted && savedRecord != null) {
                    AppleIconPillButton(
                        icon = Icons.Default.Share,
                        contentDescription = "Share saved file",
                        tint = palette.accentText,
                        onClick = {
                            if (!phoneDownloadManager.shareSavedFiles(listOf(savedRecord), context)) {
                                onShowMessage("Unable to open Share sheet for this file")
                            }
                        }
                    )
                }

                AppleIconPillButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Remove task",
                    tint = palette.textSecondary,
                    onClick = {
                        scope.launch {
                            RetrofitClient.getApi().deleteTask(task.id, deleteFile = false)
                            onRefreshQueue()
                        }
                    }
                )
            }
        }
    }
}

private fun formatSecondsDuration(seconds: Long): String {
    if (seconds <= 0) return ""
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
}

private fun formatLabel(format: String): String = when (format) {
    "1080p" -> "1080p"
    "720p" -> "720p"
    "480p" -> "480p"
    "audio" -> "MP3"
    else -> "Highest"
}

private fun statusOrder(status: String): Int = when (status) {
    "downloading" -> 0
    "queued" -> 1
    "failed" -> 2
    "cancelled" -> 3
    else -> 4
}

private fun buildGroupsAndSingles(
    tasks: List<DownloadTask>,
    sortBy: String
): Pair<List<TaskGroup>, List<DownloadTask>> {
    val buckets = linkedMapOf<String, MutableList<DownloadTask>>()
    val singles = mutableListOf<DownloadTask>()

    for (task in tasks) {
        val key = task.groupId?.takeIf { it.isNotBlank() }
            ?: task.playlistTitle?.takeIf { it.isNotBlank() }?.let { "pl:$it" }
            ?: task.channel?.takeIf { it.isNotBlank() }?.let { "ch:${task.platform ?: "Web"}:$it" }
            ?: ""
        if (key.isBlank()) {
            singles.add(task)
        } else {
            buckets.getOrPut(key) { mutableListOf() }.add(task)
        }
    }

    val groups = mutableListOf<TaskGroup>()
    for ((key, list) in buckets) {
        val explicit = !list.first().groupId.isNullOrBlank() || !list.first().playlistTitle.isNullOrBlank()
        if (list.size == 1 && !explicit) {
            singles.add(list.first())
            continue
        }
        var done = 0
        var active = 0
        var queued = 0
        var failed = 0
        var cancelled = 0
        var totalBytes = 0L
        var pctSum = 0.0
        var latest = list.first().createdAt

        for (t in list) {
            when (t.status) {
                "completed" -> {
                    done++
                    pctSum += 100.0
                }
                "downloading" -> {
                    active++
                    pctSum += t.percent.coerceIn(0.0, 100.0)
                }
                "queued" -> queued++
                "failed" -> failed++
                "cancelled" -> cancelled++
            }
            totalBytes += t.totalBytes ?: 0L
            if (t.createdAt > latest) latest = t.createdAt
        }

        val first = list.first()
        groups.add(
            TaskGroup(
                groupId = first.groupId ?: key,
                title = first.groupTitle ?: first.playlistTitle ?: first.channel ?: "Batch (${list.size})",
                groupType = first.groupType ?: if (!first.playlistTitle.isNullOrBlank()) "playlist" else "channel",
                platform = first.platform ?: "Web",
                tasks = list,
                completedCount = done,
                downloadingCount = active,
                queuedCount = queued,
                failedCount = failed,
                cancelledCount = cancelled,
                totalBytes = totalBytes,
                overallPercent = if (list.isNotEmpty()) (pctSum / list.size).toInt() else 0,
                latestCreatedAt = latest
            )
        )
    }

    val sortedGroups = when (sortBy) {
        "oldest" -> groups.sortedBy { it.latestCreatedAt }
        "title" -> groups.sortedBy { it.title.lowercase() }
        "status" -> groups.sortedByDescending { it.downloadingCount }
        else -> groups.sortedByDescending { it.latestCreatedAt }
    }

    return sortedGroups to singles
}
