package com.kvdownload.app.storage

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kvdownload.app.api.AV01Resolver
import com.kvdownload.app.api.DownloadTask
import com.kvdownload.app.api.GalleryItem
import com.kvdownload.app.api.PhoneTransferState
import com.kvdownload.app.api.RetrofitClient
import com.kvdownload.app.api.SavedPhoneFile
import com.kvdownload.app.api.SniffedMedia
import com.kvdownload.app.api.XTwitterResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PhoneDownloadManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val transferSemaphore = Semaphore(MAX_CONCURRENT_FILE_DOWNLOADS)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val vaultRoot: File by lazy {
        File(context.filesDir, "private_vault").apply {
            if (!exists()) mkdirs()
            val nomedia = File(this, ".nomedia")
            if (!nomedia.exists()) runCatching { nomedia.createNewFile() }
        }
    }
    private val tempPartsRoot: File by lazy {
        File(vaultRoot, ".tmp_parts").apply { if (!exists()) mkdirs() }
    }

    private val _transfers = MutableStateFlow<Map<String, PhoneTransferState>>(emptyMap())
    val transfers: StateFlow<Map<String, PhoneTransferState>> = _transfers.asStateFlow()

    private val _savedFiles = MutableStateFlow<List<SavedPhoneFile>>(loadSavedCatalog())
    val savedFiles: StateFlow<List<SavedPhoneFile>> = _savedFiles.asStateFlow()

    private val _completedDownloads = MutableSharedFlow<SavedPhoneFile>(extraBufferCapacity = 32)
    val completedDownloads: SharedFlow<SavedPhoneFile> = _completedDownloads.asSharedFlow()

    private val _autoSaveEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SAVE, false))
    val autoSaveEnabled: StateFlow<Boolean> = _autoSaveEnabled.asStateFlow()

    private val _organizeByChannel = MutableStateFlow(prefs.getBoolean(KEY_ORG_CHANNEL, true))
    val organizeByChannel: StateFlow<Boolean> = _organizeByChannel.asStateFlow()

    private val _organizeByMediaType = MutableStateFlow(prefs.getBoolean(KEY_ORG_TYPE, true))
    val organizeByMediaType: StateFlow<Boolean> = _organizeByMediaType.asStateFlow()

    private val autoSavedTaskIds = CollectionsSafeSet(loadStringSet(KEY_AUTO_SAVED_IDS))

    init {
        // Older versions saved into public Movies/Music/Pictures via MediaStore. Move every readable
        // file into the private vault (so other apps can't see it) and drop broken/unreadable ones.
        scope.launch {
            runCatching { migrateLegacyPublicFiles() }
            runCatching { repairUnseekableVaultVideos() }
        }
    }

    /** Saved HLS videos without a sidx index can't be seeked (jump back to 0:00): index them in place. */
    private fun repairUnseekableVaultVideos() {
        _savedFiles.value.forEach { item ->
            val uri = Uri.parse(item.contentUri)
            if (uri.scheme != "file") return@forEach
            val path = uri.path ?: return@forEach
            val f = File(path)
            if (f.isFile && f.name.endsWith(".mp4", ignoreCase = true) && Fmp4Indexer.hasFragmentsWithoutIndex(f)) {
                Fmp4Indexer.addSidxIfMissing(f)
            }
        }
    }

    private fun hasValidMediaHeader(uri: Uri, category: String, mimeType: String): Boolean {
        val isVideo = category == "video" || mimeType.startsWith("video/")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val head = ByteArray(12)
                var n = 0
                while (n < head.size) {
                    val r = input.read(head, n, head.size - n)
                    if (r <= 0) break
                    n += r
                }
                if (n <= 0) return false
                if (!isVideo) return true
                if (n < 8) return false
                val ftyp = head[4] == 'f'.code.toByte() && head[5] == 't'.code.toByte() &&
                    head[6] == 'y'.code.toByte() && head[7] == 'p'.code.toByte()
                val ebml = head[0] == 0x1A.toByte() && head[1] == 0x45.toByte() &&
                    head[2] == 0xDF.toByte() && head[3] == 0xA3.toByte()
                ftyp || ebml
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun migrateLegacyPublicFiles() {
        val legacy = _savedFiles.value.filter { it.contentUri.startsWith("content://") }
        if (legacy.isEmpty()) return
        val resolved = mutableMapOf<String, SavedPhoneFile?>() // id -> replacement (null = drop)
        for (item in legacy) {
            val uri = Uri.parse(item.contentUri)
            if (!hasValidMediaHeader(uri, item.category, item.mimeType)) {
                runCatching { context.contentResolver.delete(uri, null, null) }
                resolved[item.id] = null
                continue
            }
            try {
                val sub = listOfNotNull(item.channel?.takeIf { it.isNotBlank() }?.let { sanitizeFileComponent(it, "Channel") }).joinToString("/")
                val result = context.contentResolver.openInputStream(uri)?.use { input ->
                    writeBytesToPrivateVault(
                        fileName = item.fileName,
                        category = item.category,
                        subfolder = sub,
                        totalBytes = item.sizeBytes,
                        inputStream = input,
                        onProgress = { _, _ -> }
                    )
                }
                if (result != null) {
                    val thumb = if (item.category == "video") extractPrivateVideoThumbnail(result.file, item.id) else item.thumbnailUri
                    runCatching { context.contentResolver.delete(uri, null, null) }
                    resolved[item.id] = item.copy(
                        contentUri = result.uri.toString(),
                        relativePath = result.displayPath,
                        sizeBytes = result.bytesWritten,
                        thumbnailUri = thumb
                    )
                }
            } catch (_: Exception) {
                // leave untouched; will retry next launch
            }
        }
        if (resolved.isEmpty()) return
        _savedFiles.update { current ->
            val updated = current.mapNotNull { f ->
                if (resolved.containsKey(f.id)) resolved[f.id] else f
            }
            persistCatalog(updated)
            updated
        }
    }

    fun setAutoSaveEnabled(enabled: Boolean) {
        _autoSaveEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_SAVE, enabled).apply()
    }

    fun setOrganizeByChannel(enabled: Boolean) {
        _organizeByChannel.value = enabled
        prefs.edit().putBoolean(KEY_ORG_CHANNEL, enabled).apply()
    }

    fun setOrganizeByMediaType(enabled: Boolean) {
        _organizeByMediaType.value = enabled
        prefs.edit().putBoolean(KEY_ORG_TYPE, enabled).apply()
    }

    fun isTaskSavedOnPhone(taskId: String): Boolean =
        _savedFiles.value.any { it.serverTaskId == taskId }

    fun isGalleryItemSavedOnPhone(path: String): Boolean =
        _savedFiles.value.any { it.serverPath == path }

    fun findSavedForTask(taskId: String): SavedPhoneFile? =
        _savedFiles.value.firstOrNull { it.serverTaskId == taskId }

    fun findSavedForGallery(path: String): SavedPhoneFile? =
        _savedFiles.value.firstOrNull { it.serverPath == path }

    fun autoSaveIfNeeded(tasks: List<DownloadTask>) {
        if (!_autoSaveEnabled.value) return
        tasks.forEach { task ->
            if (task.status == "completed" &&
                !isTaskSavedOnPhone(task.id) &&
                !autoSavedTaskIds.contains(task.id) &&
                _transfers.value["task:${task.id}"] == null
            ) {
                autoSavedTaskIds.add(task.id)
                persistStringSet(KEY_AUTO_SAVED_IDS, autoSavedTaskIds.snapshot())
                saveTaskToPhone(task)
            }
        }
    }

    fun saveTaskToPhone(task: DownloadTask) {
        val url = RetrofitClient.downloadTaskUrl(task.id, inline = false, mediaId = task.mediaId)
        val fallbackExt = if (task.format == "audio") "mp3" else "mp4"
        val baseTitle = sanitizeFileComponent(task.displayTitle(), "media_${task.id}")
        val fileName = ensureExtension(baseTitle, fallbackExt)
        val category = if (task.format == "audio") "audio" else guessCategoryFromFileName(fileName)
        enqueueDownload(
            transferKey = "task:${task.id}",
            sourceUrl = url,
            preferredFileName = fileName,
            title = task.displayTitle(),
            channel = task.displayChannel(),
            group = task.groupTitle ?: task.playlistTitle,
            category = category,
            serverTaskId = task.id,
            serverPath = null
        )
    }

    fun saveGroupToPhone(tasks: List<DownloadTask>) {
        val completed = tasks.filter { it.status == "completed" }
        completed.forEach { task ->
            if (!isTaskSavedOnPhone(task.id)) {
                saveTaskToPhone(task)
            }
        }
    }

    fun saveGalleryItemToPhone(item: GalleryItem) {
        val url = RetrofitClient.downloadGalleryUrl(item.path, inline = false)
        val fileName = sanitizeFileComponent(item.name, "kv_${System.currentTimeMillis()}.mp4")
        enqueueDownload(
            transferKey = "gallery:${item.path}",
            sourceUrl = url,
            preferredFileName = fileName,
            title = item.displayTitle(),
            channel = item.channel,
            group = item.group,
            category = item.type,
            serverTaskId = null,
            serverPath = item.path
        )
    }

    fun saveDirectMediaToPhone(
        mediaUrl: String,
        title: String,
        type: String,
        channel: String? = null,
        referer: String? = null,
        formatPref: String = "highest",
        group: String? = null
    ) {
        if (XTwitterResolver.isXStatusUrl(mediaUrl)) {
            saveXVideoToPhone(
                url = mediaUrl,
                title = title.ifBlank { null },
                formatPref = formatPref,
                channel = channel,
                referer = referer
            )
            return
        }

        if (AV01Resolver.isAV01Url(mediaUrl) || HlsSegmentDownloader.looksLikeHlsUrl(mediaUrl)) {
            saveHlsOrAV01ToPhone(
                url = mediaUrl,
                title = title.ifBlank { null },
                formatPref = formatPref,
                channel = channel,
                referer = referer
            )
            return
        }

        val ext = when (type) {
            "audio" -> "mp3"
            "image", "photo" -> "jpg"
            else -> "mp4"
        }
        val cleanTitle = sanitizeFileComponent(title, "kv_browser_${System.currentTimeMillis()}")
        val fileName = ensureExtension(cleanTitle, ext)
        val routedSource = if (isDirectMediaLink(mediaUrl)) {
            mediaUrl
        } else {
            RetrofitClient.browserStreamUrl(mediaUrl, referer)
        }
        val routedFallback = if (routedSource == mediaUrl) {
            RetrofitClient.browserStreamUrl(mediaUrl, referer)
        } else {
            null
        }
        enqueueDownload(
            transferKey = "direct:${mediaUrl.hashCode()}",
            sourceUrl = routedSource,
            fallbackSourceUrl = routedFallback,
            referer = referer,
            preferredFileName = fileName,
            title = title.ifBlank { fileName },
            channel = channel ?: "Browser Sniffer",
            group = group ?: "Browser Captures",
            category = type,
            serverTaskId = null,
            serverPath = null
        )
    }

    fun saveBatchToPhone(
        items: List<SniffedMedia>,
        formatPref: String = "highest",
        defaultReferer: String? = null,
        groupName: String? = null
    ) {
        items.forEach { item ->
            saveDirectMediaToPhone(
                mediaUrl = item.url,
                title = item.title,
                type = item.type,
                channel = item.channel ?: groupName,
                referer = item.referer ?: defaultReferer,
                formatPref = item.resolution ?: formatPref,
                group = groupName ?: "Browser Batch"
            )
        }
    }

    fun saveHlsOrAV01ToPhone(
        url: String,
        title: String? = null,
        formatPref: String = "highest",
        channel: String? = null,
        referer: String? = null
    ) {
        val transferKey = "hls:${url.hashCode()}"
        if (_transfers.value[transferKey]?.let { !it.isCompleted && it.error == null } == true) {
            return
        }

        val initialTitle = title?.takeIf { it.isNotBlank() } ?: "HLS Stream"
        updateTransfer(
            PhoneTransferState(
                key = transferKey,
                title = initialTitle,
                progress = 0f,
                statusText = if (AV01Resolver.isAV01Url(url)) "Queued (AV01)..." else "Queued (HLS)..."
            )
        )
        DownloadForegroundService.sync(context)

        val job = scope.launch {
            var tempFile: File? = null
            try {
                transferSemaphore.withPermit {
                    updateTransfer(
                        PhoneTransferState(
                            key = transferKey,
                            title = initialTitle,
                            progress = 0f,
                            statusText = if (AV01Resolver.isAV01Url(url)) "Resolving AV01 stream..." else "Preparing HLS segments..."
                        )
                    )

                    var targetPlaylistUrl = url
                    var resolvedTitle = title?.takeIf { it.isNotBlank() }
                    var resolvedChannel = channel
                    var resolvedReferer = referer
                    var qualityLabel: String? = null

                    if (AV01Resolver.isAV01Url(url)) {
                        val av = AV01Resolver.resolve(url)
                        resolvedTitle = resolvedTitle ?: av.title
                        resolvedChannel = resolvedChannel ?: "AV01"
                        resolvedReferer = resolvedReferer ?: av.referer
                        val picked = AV01Resolver.selectVariant(av.variants, formatPref)
                        targetPlaylistUrl = picked.url
                        qualityLabel = picked.label
                    }

                    val displayTitle = resolvedTitle ?: "HLS Video"
                    val downloaded = HlsSegmentDownloader.downloadHlsToTempFile(
                        context = context,
                        playlistUrl = targetPlaylistUrl,
                        referer = resolvedReferer,
                        preferredFormat = formatPref,
                        qualityLabel = qualityLabel
                    ) { progress, bytesNow, speedBps, status ->
                        val label = if (speedBps > 0L) "$status · ${formatSpeed(speedBps)}" else status
                        updateTransfer(
                            PhoneTransferState(
                                key = transferKey,
                                title = displayTitle,
                                progress = progress,
                                bytesDownloaded = bytesNow,
                                totalBytes = -1L,
                                statusText = label,
                                speedBytesPerSec = speedBps
                            )
                        )
                    }
                    tempFile = downloaded.file

                    val baseName = sanitizeFileComponent(displayTitle, "kv_hls_${System.currentTimeMillis()}")
                    val finalFileName = ensureExtension(baseName.substringBeforeLast('.', baseName), downloaded.extension)
                    val finalChannel = resolvedChannel ?: "HLS Streams"
                    val subfolder = buildRelativeSubfolder(finalChannel, "M3U8 Captures")
                    val recordId = UUID.randomUUID().toString()

                    // Atomic rename when cacheDir & vaultRoot share /data mount -> avoids full second file copy.
                    val vaultResult = moveFileToPrivateVault(
                        srcFile = downloaded.file,
                        fileName = finalFileName,
                        category = "video",
                        subfolder = subfolder
                    )
                    tempFile = null
                    val thumbUri = extractPrivateVideoThumbnail(vaultResult.file, recordId)

                    val record = SavedPhoneFile(
                        id = recordId,
                        serverTaskId = null,
                        serverPath = null,
                        fileName = finalFileName,
                        title = displayTitle,
                        channel = finalChannel,
                        group = "M3U8 Captures",
                        category = "video",
                        mimeType = downloaded.mimeType,
                        sizeBytes = vaultResult.bytesWritten,
                        savedAt = System.currentTimeMillis(),
                        contentUri = vaultResult.uri.toString(),
                        relativePath = vaultResult.displayPath,
                        thumbnailUri = thumbUri
                    )
                    addSavedRecord(record)

                    updateTransfer(
                        PhoneTransferState(
                            key = transferKey,
                            title = displayTitle,
                            progress = 1f,
                            bytesDownloaded = vaultResult.bytesWritten,
                            totalBytes = vaultResult.bytesWritten,
                            isCompleted = true,
                            savedUri = vaultResult.uri.toString(),
                            relativePath = vaultResult.displayPath,
                            statusText = "Saved privately in app"
                        )
                    )
                }
            } catch (e: CancellationException) {
                _transfers.update { it - transferKey }
                throw e
            } catch (e: Exception) {
                updateTransfer(
                    PhoneTransferState(
                        key = transferKey,
                        title = initialTitle,
                        error = e.message ?: "Failed saving M3U8 stream to phone"
                    )
                )
            } finally {
                tempFile?.delete()
                activeJobs.remove(transferKey)
            }
        }
        activeJobs[transferKey] = job
    }

    fun saveXVideoToPhone(
        url: String,
        title: String? = null,
        formatPref: String = "highest",
        channel: String? = null,
        referer: String? = null
    ) {
        val transferKey = "x:${url.hashCode()}"
        if (_transfers.value[transferKey]?.let { !it.isCompleted && it.error == null } == true) {
            return
        }

        val initialTitle = title?.takeIf { it.isNotBlank() } ?: "X / Twitter Video"
        updateTransfer(
            PhoneTransferState(
                key = transferKey,
                title = initialTitle,
                progress = 0f,
                statusText = "Queued (X)..."
            )
        )
        DownloadForegroundService.sync(context)

        val job = scope.launch {
            var partFile: File? = null
            var hlsTempFile: File? = null
            try {
                transferSemaphore.withPermit {
                    updateTransfer(
                        PhoneTransferState(
                            key = transferKey,
                            title = initialTitle,
                            progress = 0f,
                            statusText = "Resolving X video..."
                        )
                    )

                    val statusRef = XTwitterResolver.parseStatusUrl(url)
                    val resolved = XTwitterResolver.resolve(url)
                    val vid = XTwitterResolver.selectVideo(resolved, statusRef?.videoIndex ?: 0)
                        ?: throw IllegalStateException("No video found in X / Twitter post")
                    val picked = XTwitterResolver.selectVariant(vid.variants, formatPref)

                    val displayTitle = title?.takeIf { it.isNotBlank() && !it.startsWith("http") }
                        ?: vid.title.ifBlank { resolved.title }
                    val finalChannel = channel?.takeIf { it.isNotBlank() && !it.startsWith("http") }
                        ?: resolved.channel.ifBlank { "X / Twitter" }
                    val effReferer = referer?.takeIf { it.isNotBlank() } ?: resolved.referer
                    val subfolder = buildRelativeSubfolder(finalChannel, "X Videos")
                    val recordId = UUID.randomUUID().toString()

                    if (HlsSegmentDownloader.looksLikeHlsUrl(picked.url)) {
                        val downloaded = HlsSegmentDownloader.downloadHlsToTempFile(
                            context = context,
                            playlistUrl = picked.url,
                            referer = effReferer,
                            preferredFormat = formatPref,
                            qualityLabel = picked.label
                        ) { progress, bytesNow, speedBps, status ->
                            val label = if (speedBps > 0L) "$status · ${formatSpeed(speedBps)}" else status
                            updateTransfer(
                                PhoneTransferState(
                                    key = transferKey,
                                    title = displayTitle,
                                    progress = progress,
                                    bytesDownloaded = bytesNow,
                                    totalBytes = -1L,
                                    statusText = label,
                                    speedBytesPerSec = speedBps
                                )
                            )
                        }
                        hlsTempFile = downloaded.file
                        val baseName = sanitizeFileComponent(displayTitle, "kv_x_${resolved.tweetId}")
                        val finalFileName = ensureExtension(baseName.substringBeforeLast('.', baseName), downloaded.extension)
                        val vaultResult = moveFileToPrivateVault(
                            srcFile = downloaded.file,
                            fileName = finalFileName,
                            category = "video",
                            subfolder = subfolder
                        )
                        hlsTempFile = null
                        val thumbUri = extractPrivateVideoThumbnail(vaultResult.file, recordId)
                        addSavedRecord(
                            SavedPhoneFile(
                                id = recordId,
                                serverTaskId = null,
                                serverPath = null,
                                fileName = finalFileName,
                                title = displayTitle,
                                channel = finalChannel,
                                group = "X Videos",
                                category = "video",
                                mimeType = downloaded.mimeType,
                                sizeBytes = vaultResult.bytesWritten,
                                savedAt = System.currentTimeMillis(),
                                contentUri = vaultResult.uri.toString(),
                                relativePath = vaultResult.displayPath,
                                thumbnailUri = thumbUri
                            )
                        )
                        updateTransfer(
                            PhoneTransferState(
                                key = transferKey,
                                title = displayTitle,
                                progress = 1f,
                                bytesDownloaded = vaultResult.bytesWritten,
                                totalBytes = vaultResult.bytesWritten,
                                isCompleted = true,
                                savedUri = vaultResult.uri.toString(),
                                relativePath = vaultResult.displayPath,
                                statusText = "Saved privately in app"
                            )
                        )
                        return@withPermit
                    }

                    val directPart = File(tempPartsRoot, "${UUID.randomUUID()}.part")
                    partFile = directPart
                    ParallelRangeDownloader.downloadDirectToPartFile(
                        sourceUrl = picked.url,
                        fallbackSourceUrl = RetrofitClient.browserStreamUrl(url, effReferer),
                        referer = effReferer,
                        partFile = directPart
                    ) { downloaded, total, speedBps ->
                        val pct = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                        updateTransfer(
                            PhoneTransferState(
                                key = transferKey,
                                title = displayTitle,
                                progress = pct,
                                bytesDownloaded = downloaded,
                                totalBytes = total,
                                statusText = formatTransferStatus(pct, downloaded, total, speedBps),
                                speedBytesPerSec = speedBps
                            )
                        )
                    }

                    val baseName = sanitizeFileComponent(displayTitle, "kv_x_${resolved.tweetId}")
                    val finalFileName = ensureExtension(baseName.substringBeforeLast('.', baseName), "mp4")
                    val vaultResult = moveFileToPrivateVault(
                        srcFile = directPart,
                        fileName = finalFileName,
                        category = "video",
                        subfolder = subfolder
                    )
                    partFile = null
                    val thumbUri = extractPrivateVideoThumbnail(vaultResult.file, recordId)
                    addSavedRecord(
                        SavedPhoneFile(
                            id = recordId,
                            serverTaskId = null,
                            serverPath = null,
                            fileName = finalFileName,
                            title = displayTitle,
                            channel = finalChannel,
                            group = "X Videos",
                            category = "video",
                            mimeType = "video/mp4",
                            sizeBytes = vaultResult.bytesWritten,
                            savedAt = System.currentTimeMillis(),
                            contentUri = vaultResult.uri.toString(),
                            relativePath = vaultResult.displayPath,
                            thumbnailUri = thumbUri
                        )
                    )
                    updateTransfer(
                        PhoneTransferState(
                            key = transferKey,
                            title = displayTitle,
                            progress = 1f,
                            bytesDownloaded = vaultResult.bytesWritten,
                            totalBytes = vaultResult.bytesWritten,
                            isCompleted = true,
                            savedUri = vaultResult.uri.toString(),
                            relativePath = vaultResult.displayPath,
                            statusText = "Saved privately in app"
                        )
                    )
                }
            } catch (e: CancellationException) {
                _transfers.update { it - transferKey }
                throw e
            } catch (e: Exception) {
                updateTransfer(
                    PhoneTransferState(
                        key = transferKey,
                        title = initialTitle,
                        error = e.message ?: "Failed saving X video to phone"
                    )
                )
            } finally {
                partFile?.delete()
                hlsTempFile?.delete()
                activeJobs.remove(transferKey)
            }
        }
        activeJobs[transferKey] = job
    }

    fun saveZipArchiveToPhone(zipUrl: String, archiveLabel: String, channelOrGroup: String? = null) {
        val safeName = sanitizeFileComponent(archiveLabel, "kv_archive") + ".zip"
        enqueueDownload(
            transferKey = "zip:${zipUrl.hashCode()}",
            sourceUrl = zipUrl,
            preferredFileName = safeName,
            title = "$archiveLabel (ZIP Archive)",
            channel = channelOrGroup,
            group = archiveLabel,
            category = "archive",
            serverTaskId = null,
            serverPath = null
        )
    }

    private fun enqueueDownload(
        transferKey: String,
        sourceUrl: String,
        fallbackSourceUrl: String? = null,
        referer: String? = null,
        preferredFileName: String,
        title: String,
        channel: String?,
        group: String?,
        category: String,
        serverTaskId: String?,
        serverPath: String?
    ) {
        if (_transfers.value[transferKey]?.let { !it.isCompleted && it.error == null } == true) {
            return
        }

        updateTransfer(
            PhoneTransferState(
                key = transferKey,
                title = title,
                progress = 0f,
                statusText = "Queued..."
            )
        )
        DownloadForegroundService.sync(context)

        val job = scope.launch {
            var partFile: File? = File(tempPartsRoot, "${UUID.randomUUID()}.part")
            var hlsTempFile: File? = null
            try {
                transferSemaphore.withPermit {
                    updateTransfer(
                        PhoneTransferState(
                            key = transferKey,
                            title = title,
                            progress = 0f,
                            statusText = "Connecting..."
                        )
                    )

                    val directPart = partFile!!
                    val dlMeta = ParallelRangeDownloader.downloadDirectToPartFile(
                        sourceUrl = sourceUrl,
                        fallbackSourceUrl = fallbackSourceUrl,
                        referer = referer,
                        partFile = directPart
                    ) { downloaded, total, speedBps ->
                        val pct = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                        updateTransfer(
                            PhoneTransferState(
                                key = transferKey,
                                title = title,
                                progress = pct,
                                bytesDownloaded = downloaded,
                                totalBytes = total,
                                statusText = formatTransferStatus(pct, downloaded, total, speedBps),
                                speedBytesPerSec = speedBps
                            )
                        )
                    }

                    val rawCt = dlMeta.contentType?.lowercase().orEmpty()
                    if (rawCt.contains("mpegurl") || (dlMeta.totalBytes < 0L && HlsSegmentDownloader.looksLikeHlsUrl(dlMeta.finalUrl))) {
                        directPart.delete()
                        partFile = null
                        val hlsOut = HlsSegmentDownloader.downloadHlsToTempFile(
                            context = context,
                            playlistUrl = dlMeta.finalUrl,
                            referer = referer,
                            preferredFormat = "highest",
                            qualityLabel = null
                        ) { progress, bytesNow, speedBps, status ->
                            val label = if (speedBps > 0L) "$status · ${formatSpeed(speedBps)}" else status
                            updateTransfer(
                                PhoneTransferState(
                                    key = transferKey,
                                    title = title,
                                    progress = progress,
                                    bytesDownloaded = bytesNow,
                                    totalBytes = -1L,
                                    statusText = label,
                                    speedBytesPerSec = speedBps
                                )
                            )
                        }
                        hlsTempFile = hlsOut.file
                        val finalFileName = ensureExtension(
                            preferredFileName.substringBeforeLast('.', preferredFileName),
                            hlsOut.extension
                        )
                        val subfolder = buildRelativeSubfolder(channel, group)
                        val recordId = UUID.randomUUID().toString()
                        val vaultResult = moveFileToPrivateVault(
                            srcFile = hlsOut.file,
                            fileName = finalFileName,
                            category = "video",
                            subfolder = subfolder
                        )
                        hlsTempFile = null
                        val thumbUri = extractPrivateVideoThumbnail(vaultResult.file, recordId)
                        addSavedRecord(
                            SavedPhoneFile(
                                id = recordId,
                                serverTaskId = serverTaskId,
                                serverPath = serverPath,
                                fileName = finalFileName,
                                title = title,
                                channel = channel,
                                group = group,
                                category = "video",
                                mimeType = hlsOut.mimeType,
                                sizeBytes = vaultResult.bytesWritten,
                                savedAt = System.currentTimeMillis(),
                                contentUri = vaultResult.uri.toString(),
                                relativePath = vaultResult.displayPath,
                                thumbnailUri = thumbUri
                            )
                        )
                        updateTransfer(
                            PhoneTransferState(
                                key = transferKey,
                                title = title,
                                progress = 1f,
                                bytesDownloaded = vaultResult.bytesWritten,
                                totalBytes = vaultResult.bytesWritten,
                                isCompleted = true,
                                savedUri = vaultResult.uri.toString(),
                                relativePath = vaultResult.displayPath,
                                statusText = "Saved privately in app"
                            )
                        )
                        return@withPermit
                    }

                    val headerFileName = parseFileNameFromDisposition(dlMeta.contentDisposition)
                    val finalFileName = sanitizeFileComponent(
                        headerFileName ?: preferredFileName,
                        preferredFileName
                    )
                    val mimeType = dlMeta.contentType
                        ?.substringBefore(';')
                        ?.trim()
                        ?.takeIf { it.contains('/') && it != "application/octet-stream" }
                        ?: resolveMimeType(finalFileName, category)

                    val resolvedCategory = resolveCategoryFromMime(mimeType, category)
                    val subfolder = buildRelativeSubfolder(channel, group)
                    val recordId = UUID.randomUUID().toString()

                    val vaultResult = moveFileToPrivateVault(
                        srcFile = directPart,
                        fileName = finalFileName,
                        category = resolvedCategory,
                        subfolder = subfolder
                    )
                    partFile = null
                    val thumbUri = if (resolvedCategory == "video") {
                        extractPrivateVideoThumbnail(vaultResult.file, recordId)
                    } else null

                    val record = SavedPhoneFile(
                        id = recordId,
                        serverTaskId = serverTaskId,
                        serverPath = serverPath,
                        fileName = finalFileName,
                        title = title,
                        channel = channel,
                        group = group,
                        category = resolvedCategory,
                        mimeType = mimeType,
                        sizeBytes = vaultResult.bytesWritten,
                        savedAt = System.currentTimeMillis(),
                        contentUri = vaultResult.uri.toString(),
                        relativePath = vaultResult.displayPath,
                        thumbnailUri = thumbUri
                    )
                    addSavedRecord(record)

                    updateTransfer(
                        PhoneTransferState(
                            key = transferKey,
                            title = title,
                            progress = 1f,
                            bytesDownloaded = vaultResult.bytesWritten,
                            totalBytes = vaultResult.bytesWritten,
                            isCompleted = true,
                            savedUri = vaultResult.uri.toString(),
                            relativePath = vaultResult.displayPath,
                            statusText = "Saved privately in app"
                        )
                    )
                }
            } catch (e: CancellationException) {
                _transfers.update { it - transferKey }
                throw e
            } catch (e: Exception) {
                updateTransfer(
                    PhoneTransferState(
                        key = transferKey,
                        title = title,
                        error = e.message ?: "Failed saving file to phone"
                    )
                )
            } finally {
                partFile?.delete()
                hlsTempFile?.delete()
                activeJobs.remove(transferKey)
            }
        }
        activeJobs[transferKey] = job
    }

    private fun resolveVaultDir(category: String, subfolder: String): Pair<String, File> {
        val baseDirName = when {
            category == "archive" -> "Archives"
            !_organizeByMediaType.value -> "Files"
            category == "audio" -> "Audio"
            category == "image" || category == "photo" -> "Photos"
            category == "video" -> "Videos"
            else -> "Files"
        }
        val typeDir = File(vaultRoot, baseDirName)
        val targetDir = if (subfolder.isNotBlank()) File(typeDir, subfolder) else typeDir
        if (!targetDir.exists()) targetDir.mkdirs()
        return baseDirName to targetDir
    }

    private fun moveFileToPrivateVault(
        srcFile: File,
        fileName: String,
        category: String,
        subfolder: String
    ): PrivateVaultWriteResult {
        val (baseDirName, targetDir) = resolveVaultDir(category, subfolder)
        val destFile = uniqueTargetFile(targetDir, fileName)
        val bytesLen = srcFile.length()
        if (bytesLen <= 0L) {
            srcFile.delete()
            throw IllegalStateException("Downloaded file is empty")
        }
        if (!srcFile.renameTo(destFile)) {
            srcFile.copyTo(destFile, overwrite = true)
            srcFile.delete()
        }
        val displayRel = if (subfolder.isNotBlank()) {
            "Private Vault/$baseDirName/$subfolder/${destFile.name}"
        } else {
            "Private Vault/$baseDirName/${destFile.name}"
        }
        return PrivateVaultWriteResult(destFile, Uri.fromFile(destFile), displayRel, destFile.length())
    }

    private data class PrivateVaultWriteResult(
        val file: File,
        val uri: Uri,
        val displayPath: String,
        val bytesWritten: Long
    )

    private fun writeBytesToPrivateVault(
        fileName: String,
        category: String,
        subfolder: String,
        totalBytes: Long,
        inputStream: InputStream,
        onProgress: (Long, Long) -> Unit
    ): PrivateVaultWriteResult {
        val (baseDirName, targetDir) = resolveVaultDir(category, subfolder)

        val destFile = uniqueTargetFile(targetDir, fileName)
        val partFile = File(targetDir, "${destFile.name}.${UUID.randomUUID()}.part")
        var written = 0L
        try {
            FileOutputStream(partFile).use { out ->
                val buffer = ByteArray(256 * 1024)
                var read: Int
                var lastEmit = 0L
                while (inputStream.read(buffer).also { read = it } != -1) {
                    out.write(buffer, 0, read)
                    written += read
                    val now = System.currentTimeMillis()
                    if (now - lastEmit > 150) {
                        onProgress(written, totalBytes)
                        lastEmit = now
                    }
                }
                out.flush()
            }
            if (written <= 0L) {
                partFile.delete()
                throw IllegalStateException("Downloaded file is empty")
            }
            if (!partFile.renameTo(destFile)) {
                partFile.copyTo(destFile, overwrite = true)
                partFile.delete()
            }
        } catch (e: Exception) {
            partFile.delete()
            if (destFile.exists() && destFile.length() == 0L) destFile.delete()
            throw e
        }

        val displayRel = if (subfolder.isNotBlank()) {
            "Private Vault/$baseDirName/$subfolder/${destFile.name}"
        } else {
            "Private Vault/$baseDirName/${destFile.name}"
        }
        return PrivateVaultWriteResult(destFile, Uri.fromFile(destFile), displayRel, written)
    }

    private fun extractPrivateVideoThumbnail(videoFile: File, recordId: String): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val rawBmp = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: return null
            val maxDim = 480
            val w = rawBmp.width
            val h = rawBmp.height
            val scaled = if (w > maxDim && h > 0) {
                val targetH = ((h.toFloat() / w.toFloat()) * maxDim).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rawBmp, maxDim, targetH, true).also {
                    if (it !== rawBmp) rawBmp.recycle()
                }
            } else {
                rawBmp
            }
            val thumbDir = File(vaultRoot, ".thumbs")
            if (!thumbDir.exists()) thumbDir.mkdirs()
            val thumbFile = File(thumbDir, "$recordId.jpg")
            FileOutputStream(thumbFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                out.flush()
            }
            scaled.recycle()
            Uri.fromFile(thumbFile).toString()
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }

    fun deleteSavedPhoneFile(record: SavedPhoneFile) {
        scope.launch {
            try {
                val uri = Uri.parse(record.contentUri)
                if (uri.scheme == "file") {
                    uri.path?.let { File(it).delete() }
                } else {
                    context.contentResolver.delete(uri, null, null)
                }
            } catch (_: Exception) {
                // Remove catalog entry even if user already deleted it externally.
            }
            record.thumbnailUri?.let { thumb ->
                runCatching {
                    val tUri = Uri.parse(thumb)
                    if (tUri.scheme == "file") tUri.path?.let { File(it).delete() }
                }
            }
            _savedFiles.update { list ->
                val updated = list.filterNot { it.id == record.id }
                persistCatalog(updated)
                updated
            }
        }
    }

    /** Absolute location of the app-only vault (not reachable from file managers / other apps). */
    fun vaultLocationHint(): String = vaultRoot.absolutePath

    /** Folder label shown in the gallery, e.g. "Videos/Channel" for "Private Vault/Videos/Channel/a.mp4". */
    fun vaultFolderOf(record: SavedPhoneFile): String {
        val rel = record.relativePath.removePrefix("Private Vault/").trim('/')
        return rel.substringBeforeLast('/', "").ifBlank { "General" }
    }

    /** Deletes many saved files (a whole folder, or everything) and prunes emptied vault directories. */
    fun deleteSavedPhoneFiles(records: List<SavedPhoneFile>) {
        if (records.isEmpty()) return
        scope.launch {
            val ids = records.map { it.id }.toSet()
            records.forEach { record ->
                runCatching {
                    val uri = Uri.parse(record.contentUri)
                    if (uri.scheme == "file") uri.path?.let { File(it).delete() }
                    else context.contentResolver.delete(uri, null, null)
                }
                record.thumbnailUri?.let { thumb ->
                    runCatching {
                        val tUri = Uri.parse(thumb)
                        if (tUri.scheme == "file") tUri.path?.let { File(it).delete() }
                    }
                }
            }
            _savedFiles.update { list ->
                val updated = list.filterNot { it.id in ids }
                persistCatalog(updated)
                updated
            }
            runCatching {
                vaultRoot.walkBottomUp().filter { it.isDirectory && it != vaultRoot }.forEach { dir ->
                    if (dir.list().isNullOrEmpty()) dir.delete()
                }
            }
        }
    }

    fun cancelTransfer(transferKey: String) {
        activeJobs.remove(transferKey)?.cancel()
        _transfers.update { it - transferKey }
    }

    fun cancelAllTransfers() {
        val keys = activeJobs.keys.toList()
        keys.forEach { k -> activeJobs.remove(k)?.cancel() }
        _transfers.update { map -> map.filterValues { it.isCompleted || it.error != null } }
    }

    fun clearCompletedTransferBadges() {
        _transfers.update { map -> map.filterValues { !it.isCompleted && it.error == null } }
    }

    private fun buildRelativeSubfolder(channel: String?, group: String?): String {
        if (!_organizeByChannel.value) return ""
        val parts = mutableListOf<String>()
        val cleanChannel = sanitizeFolderComponent(channel)
        val cleanGroup = sanitizeFolderComponent(group)
        if (cleanChannel.isNotBlank()) parts.add(cleanChannel)
        if (cleanGroup.isNotBlank() && !cleanGroup.equals(cleanChannel, ignoreCase = true)) {
            parts.add(cleanGroup)
        }
        return parts.joinToString("/")
    }

    private fun updateTransfer(state: PhoneTransferState) {
        _transfers.update { current ->
            current.toMutableMap().apply { put(state.key, state) }
        }
    }

    fun findSavedByIds(ids: List<String>): List<SavedPhoneFile> {
        if (ids.isEmpty()) return emptyList()
        val idSet = ids.toSet()
        return _savedFiles.value.filter { it.id in idSet }
    }

    /** Resolves a shareable content:// URI (via FileProvider for Private Vault files). */
    fun resolveShareableUri(record: SavedPhoneFile): Uri? {
        val parsed = runCatching { Uri.parse(record.contentUri) }.getOrNull() ?: return null
        if (parsed.scheme == "content") return parsed
        val file = parsed.path?.let { File(it) } ?: return null
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    fun buildShareIntent(record: SavedPhoneFile): Intent? {
        val uri = resolveShareableUri(record) ?: return null
        val mime = computeSharedMimeType(listOf(record))
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, record.title)
            clipData = ClipData.newRawUri(record.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share ${record.title}")
    }

    fun buildShareMultipleIntent(records: List<SavedPhoneFile>): Intent? {
        val resolved = records.mapNotNull { record ->
            resolveShareableUri(record)?.let { uri -> record to uri }
        }
        if (resolved.isEmpty()) return null
        if (resolved.size == 1) return buildShareIntent(resolved.first().first)

        val uris = ArrayList<Uri>(resolved.size)
        var clip: ClipData? = null
        resolved.forEach { (record, uri) ->
            uris.add(uri)
            val item = ClipData.Item(uri)
            clip = clip?.also { it.addItem(item) } ?: ClipData.newRawUri(record.fileName, uri)
        }
        val mime = computeSharedMimeType(resolved.map { it.first })
        val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mime
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share ${resolved.size} files")
    }

    fun shareSavedFile(record: SavedPhoneFile, launcherContext: Context = context): Boolean =
        launchShareIntent(buildShareIntent(record), launcherContext)

    fun shareSavedFiles(records: List<SavedPhoneFile>, launcherContext: Context = context): Boolean =
        launchShareIntent(buildShareMultipleIntent(records), launcherContext)

    private fun launchShareIntent(chooserIntent: Intent?, launcherContext: Context): Boolean {
        val intent = chooserIntent ?: return false
        if (launcherContext !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            launcherContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun addSavedRecord(record: SavedPhoneFile) {
        _savedFiles.update { current ->
            val updated = listOf(record) + current.filterNot {
                (record.serverTaskId != null && it.serverTaskId == record.serverTaskId) ||
                    (record.serverPath != null && it.serverPath == record.serverPath)
            }
            persistCatalog(updated)
            updated
        }
        _completedDownloads.tryEmit(record)
    }

    private fun loadSavedCatalog(): List<SavedPhoneFile> {
        val raw = prefs.getString(KEY_SAVED_CATALOG, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<SavedPhoneFile>>() {}.type
            val parsed = gson.fromJson<List<SavedPhoneFile>>(raw, type) ?: emptyList()
            parsed.filter { item ->
                val uri = Uri.parse(item.contentUri)
                if (uri.scheme == "file") {
                    uri.path?.let { File(it).exists() && File(it).length() > 0L } == true
                } else {
                    true
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistCatalog(items: List<SavedPhoneFile>) {
        prefs.edit().putString(KEY_SAVED_CATALOG, gson.toJson(items)).apply()
    }

    private fun loadStringSet(key: String): Set<String> =
        prefs.getStringSet(key, emptySet()) ?: emptySet()

    private fun persistStringSet(key: String, values: Set<String>) {
        prefs.edit().putStringSet(key, values).apply()
    }

    private class CollectionsSafeSet(initial: Set<String>) {
        private val set = initial.toMutableSet()
        @Synchronized fun contains(v: String) = set.contains(v)
        @Synchronized fun add(v: String) = set.add(v)
        @Synchronized fun snapshot(): Set<String> = set.toSet()
    }

    companion object {
        private const val MAX_CONCURRENT_FILE_DOWNLOADS = 3
        private const val PREFS_NAME = "kv_download_phone_storage"
        private const val KEY_SAVED_CATALOG = "saved_catalog_v1"
        private const val KEY_AUTO_SAVE = "auto_save_completed"
        private const val KEY_ORG_CHANNEL = "organize_by_channel"
        private const val KEY_ORG_TYPE = "organize_by_type"
        private const val KEY_AUTO_SAVED_IDS = "auto_saved_task_ids"

        @Volatile
        private var instance: PhoneDownloadManager? = null

        fun getInstance(context: Context): PhoneDownloadManager =
            instance ?: synchronized(this) {
                instance ?: PhoneDownloadManager(context.applicationContext).also { instance = it }
            }

        fun formatSpeed(bytesPerSec: Long): String {
            if (bytesPerSec <= 0L) return ""
            return "${formatFileSize(bytesPerSec)}/s"
        }

        private fun formatTransferStatus(pct: Float, downloaded: Long, total: Long, speedBps: Long): String {
            val speed = if (speedBps > 0L) formatSpeed(speedBps) else null
            return if (total > 0L) {
                listOfNotNull(
                    "${(pct * 100f).toInt()}%",
                    speed,
                    "${formatFileSize(downloaded)} / ${formatFileSize(total)}"
                ).joinToString(" · ")
            } else {
                listOfNotNull(speed, formatFileSize(downloaded)).joinToString(" · ")
            }
        }

        fun isDirectMediaLink(url: String): Boolean {
            val trimmed = url.trim()
            if (trimmed.isBlank()) return false
            val lower = trimmed.lowercase()
            if (lower.contains("/download?id=") || lower.contains("/download?file=") ||
                lower.contains("/download/zip") || lower.contains("/api/browser/stream")
            ) {
                return true
            }
            val cleanPath = lower.substringBefore('?').substringBefore('#')
            val mediaExts = listOf(
                ".mp4", ".m4v", ".webm", ".mkv", ".mov", ".avi", ".flv",
                ".m3u8", ".mpd", ".mp3", ".m4a", ".aac", ".flac", ".ogg", ".wav",
                ".jpg", ".jpeg", ".png", ".webp", ".gif", ".zip"
            )
            if (mediaExts.any { cleanPath.endsWith(it) }) return true
            if (lower.contains("tiktokcdn") && lower.contains("mime_type=video")) return true
            if (lower.contains("googlevideo.com/videoplayback")) return true
            return false
        }

        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            var v = bytes.toDouble()
            var idx = 0
            while (v >= 1024.0 && idx < units.lastIndex) {
                v /= 1024.0
                idx++
            }
            return if (idx == 0) "${bytes} B" else String.format(Locale.US, "%.1f %s", v, units[idx])
        }

        private fun parseFileNameFromDisposition(header: String?): String? {
            if (header.isNullOrBlank()) return null
            val utf8Match = Regex("""filename\*\s*=\s*(?:UTF-8''|)([^;]+)""", RegexOption.IGNORE_CASE)
                .find(header)
            if (utf8Match != null) {
                val raw = utf8Match.groupValues[1].trim().trim('"')
                return try {
                    URLDecoder.decode(raw, "UTF-8")
                } catch (_: Exception) {
                    raw
                }
            }
            val stdMatch = Regex("""filename\s*=\s*"?([^";]+)"?""", RegexOption.IGNORE_CASE)
                .find(header)
            return stdMatch?.groupValues?.getOrNull(1)?.trim()
        }

        private fun sanitizeFileComponent(raw: String?, fallback: String): String {
            val cleaned = (raw ?: "")
                .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_")
                .trim()
                .take(110)
            return cleaned.ifBlank { fallback }
        }

        private fun sanitizeFolderComponent(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            val cleaned = raw
                .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_")
                .trim('.', ' ')
                .take(48)
            return cleaned
        }

        private fun ensureExtension(fileName: String, fallbackExt: String): String {
            val dot = fileName.lastIndexOf('.')
            return if (dot > 0 && fileName.length - dot in 2..6) fileName else "$fileName.$fallbackExt"
        }

        private fun guessCategoryFromFileName(name: String): String {
            val lower = name.lowercase()
            return when {
                lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".flac") ||
                    lower.endsWith(".wav") || lower.endsWith(".ogg") || lower.endsWith(".opus") -> "audio"
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") ||
                    lower.endsWith(".webp") || lower.endsWith(".gif") -> "image"
                lower.endsWith(".zip") -> "archive"
                else -> "video"
            }
        }

        internal fun computeSharedMimeType(records: List<SavedPhoneFile>): String {
            if (records.isEmpty()) return "*/*"
            if (records.size == 1) {
                val single = records.first()
                return single.mimeType.takeIf { it.contains("/") }
                    ?: resolveMimeType(single.fileName, single.category)
            }
            val mimes = records.map { record ->
                record.mimeType.takeIf { it.contains("/") }
                    ?: resolveMimeType(record.fileName, record.category)
            }
            val prefixes = mimes.map { it.substringBefore('/') }.distinct()
            return if (prefixes.size == 1 && prefixes.first() in setOf("video", "image", "audio")) {
                "${prefixes.first()}/*"
            } else {
                "*/*"
            }
        }

        private fun resolveMimeType(fileName: String, category: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it }
            return when (category) {
                "audio" -> "audio/mpeg"
                "image", "photo" -> "image/jpeg"
                "archive" -> "application/zip"
                else -> "video/mp4"
            }
        }

        private fun resolveCategoryFromMime(mimeType: String, fallback: String): String =
            when {
                mimeType.startsWith("audio/") -> "audio"
                mimeType.startsWith("image/") -> "photo"
                mimeType == "application/zip" -> "archive"
                mimeType.startsWith("video/") -> "video"
                else -> fallback
            }

        private fun uniqueTargetFile(dir: File, fileName: String): File {
            var candidate = File(dir, fileName)
            if (!candidate.exists()) return candidate
            val stem = fileName.substringBeforeLast('.', fileName)
            val ext = fileName.substringAfterLast('.', "")
            var index = 1
            while (candidate.exists()) {
                val nextName = if (ext.isNotBlank()) "${stem}_$index.$ext" else "${stem}_$index"
                candidate = File(dir, nextName)
                index++
            }
            return candidate
        }
    }
}
