package com.kvdownload.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kvdownload.app.api.DownloadTask
import com.kvdownload.app.api.RetrofitClient
import com.kvdownload.app.player.AppPlayerController
import com.kvdownload.app.player.MediaKind
import com.kvdownload.app.player.MediaPlayRequest
import com.kvdownload.app.storage.DownloadForegroundService
import com.kvdownload.app.storage.PhoneDownloadManager
import com.kvdownload.app.ui.adaptive.LocalBottomChromePadding
import com.kvdownload.app.ui.adaptive.LocalWindowState
import com.kvdownload.app.ui.adaptive.NavigationLayout
import com.kvdownload.app.ui.adaptive.ProvideWindowState
import com.kvdownload.app.ui.components.AppUpdateDialog
import com.kvdownload.app.ui.components.AstryxBrandMark
import com.kvdownload.app.ui.player.IntegratedPlayerOverlay
import com.kvdownload.app.ui.player.PersistentMiniPlayer
import com.kvdownload.app.ui.player.PhotoLightboxOverlay
import com.kvdownload.app.ui.screens.DownloadCenterScreen
import com.kvdownload.app.ui.screens.InAppBrowserScreen
import com.kvdownload.app.ui.screens.MediaGalleryScreen
import com.kvdownload.app.ui.screens.SettingsScreen
import com.kvdownload.app.ui.theme.KVDownloadTheme
import com.kvdownload.app.ui.theme.LocalAstryxPalette
import com.kvdownload.app.ui.theme.tabular
import com.kvdownload.app.update.AppUpdateInfo
import com.kvdownload.app.update.AppUpdateManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val sharedUrlState = mutableStateOf<String?>(null)
    private val pendingShareIdsState = mutableStateOf<List<String>>(emptyList())
    private val isInPipModeState = mutableStateOf(false)
    private var attachedController: AppPlayerController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE) }

            var serverUrl by remember {
                val initial = prefs.getString(KEY_SERVER_URL, RetrofitClient.DEFAULT_SERVER_URL)
                    ?: RetrofitClient.DEFAULT_SERVER_URL
                RetrofitClient.configure(initial)
                mutableStateOf(initial)
            }
            var themeMode by remember {
                mutableStateOf(prefs.getString(KEY_THEME_MODE, "system") ?: "system")
            }

            val phoneDownloadManager = remember {
                DownloadForegroundService.ensureChannels(context.applicationContext)
                PhoneDownloadManager.getInstance(context.applicationContext)
            }
            val incomingUrl by sharedUrlState
            val pendingShareIds by pendingShareIdsState
            val isInPipMode by isInPipModeState

            ProvideWindowState(activity = this@MainActivity) {
                KVDownloadTheme(themeMode = themeMode) {
                    KVDownloadApp(
                        serverUrl = serverUrl,
                        onServerUrlChanged = { next ->
                            val normalized = RetrofitClient.normalizeUrl(next)
                            serverUrl = normalized
                            prefs.edit().putString(KEY_SERVER_URL, normalized).apply()
                            RetrofitClient.configure(normalized)
                        },
                        themeMode = themeMode,
                        onThemeModeChanged = { next ->
                            themeMode = next
                            prefs.edit().putString(KEY_THEME_MODE, next).apply()
                        },
                        initialSharedUrl = incomingUrl,
                        onSharedUrlConsumed = { sharedUrlState.value = null },
                        pendingShareIds = pendingShareIds,
                        onPendingShareConsumed = { pendingShareIdsState.value = emptyList() },
                        phoneDownloadManager = phoneDownloadManager,
                        isInPipMode = isInPipMode,
                        onAttachController = { attachedController = it }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val ctrl = attachedController
        if (ctrl != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            ctrl.isExpanded.value &&
            ctrl.isPlaying.value &&
            ctrl.currentRequest.value?.kind == MediaKind.VIDEO
        ) {
            val w = ctrl.videoWidth.value.coerceAtLeast(16)
            val h = ctrl.videoHeight.value.coerceAtLeast(9)
            try {
                enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(w, h))
                        .build()
                )
            } catch (_: Exception) {}
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState.value = isInPictureInPictureMode
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == DownloadForegroundService.ACTION_SHARE_VAULT_FILES) {
            val ids = intent.getStringArrayListExtra(DownloadForegroundService.EXTRA_SHARE_FILE_IDS)
                ?.filter { it.isNotBlank() }
                .orEmpty()
            if (ids.isNotEmpty()) {
                pendingShareIdsState.value = ids
            }
            return
        }
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim() ?: return
            val urlMatch = Regex("""https?://\S+""").find(sharedText)?.value ?: sharedText
            sharedUrlState.value = urlMatch
        }
    }

    companion object {
        private const val APP_PREFS = "kv_download_app_prefs"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}

private data class NavDestination(
    val key: String,
    val label: String,
    val section: String,
    val icon: ImageVector
)

@Composable
private fun KVDownloadApp(
    serverUrl: String,
    onServerUrlChanged: (String) -> Unit,
    themeMode: String,
    onThemeModeChanged: (String) -> Unit,
    initialSharedUrl: String?,
    onSharedUrlConsumed: () -> Unit,
    pendingShareIds: List<String>,
    onPendingShareConsumed: () -> Unit,
    phoneDownloadManager: PhoneDownloadManager,
    isInPipMode: Boolean,
    onAttachController: (AppPlayerController) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val windowState = LocalWindowState.current
    val palette = LocalAstryxPalette.current

    val playerController = remember { AppPlayerController(context.applicationContext) }
    DisposableEffect(playerController) {
        onAttachController(playerController)
        onDispose {
            playerController.release()
        }
    }

    var activeTab by rememberSaveable { mutableStateOf("queue") }
    var tasks by remember { mutableStateOf<List<DownloadTask>>(emptyList()) }
    var serverOnline by remember { mutableStateOf<Boolean?>(null) }

    val appUpdateManager = remember { AppUpdateManager(context.applicationContext) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var dialogUpdateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val savedFiles by phoneDownloadManager.savedFiles.collectAsState()
    val currentMediaReq by playerController.currentRequest.collectAsState()
    val playerExpanded by playerController.isExpanded.collectAsState()
    val miniPlayerVisible = currentMediaReq != null && !playerExpanded

    var sidebarExpanded by remember(windowState.defaultSidebarExpanded) {
        mutableStateOf(windowState.defaultSidebarExpanded)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_VIDEO)
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.READ_MEDIA_IMAGES)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }.filter { perm ->
            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    LaunchedEffect(initialSharedUrl) {
        if (!initialSharedUrl.isNullOrBlank()) {
            activeTab = "queue"
        }
    }

    LaunchedEffect(pendingShareIds) {
        if (pendingShareIds.isNotEmpty()) {
            val idsToShare = pendingShareIds
            onPendingShareConsumed()
            val records = phoneDownloadManager.findSavedByIds(idsToShare)
            if (records.isEmpty() || !phoneDownloadManager.shareSavedFiles(records, context)) {
                snackbarHostState.showSnackbar("Unable to share downloaded Vault file(s)")
            }
        }
    }

    LaunchedEffect(phoneDownloadManager) {
        var snackbarJob: Job? = null
        phoneDownloadManager.completedDownloads.collect { saved ->
            snackbarJob?.cancel()
            snackbarJob = launch {
                val result = snackbarHostState.showSnackbar(
                    message = "Saved \"${saved.title}\" to Private Vault",
                    actionLabel = "Share",
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    if (!phoneDownloadManager.shareSavedFile(saved, context)) {
                        snackbarHostState.showSnackbar("Unable to share \"${saved.title}\"")
                    }
                }
            }
        }
    }

    fun refreshQueueNow() {
        scope.launch {
            try {
                val res = RetrofitClient.getApi().getQueue()
                tasks = res.tasks
                serverOnline = true
                phoneDownloadManager.autoSaveIfNeeded(res.tasks)
            } catch (_: Exception) {
                serverOnline = false
            }
        }
    }

    LaunchedEffect(serverUrl) {
        launch {
            appUpdateManager.checkForUpdate().onSuccess { info ->
                availableUpdate = info
            }
        }
        while (isActive) {
            try {
                val res = RetrofitClient.getApi().getQueue()
                tasks = res.tasks
                serverOnline = true
                phoneDownloadManager.autoSaveIfNeeded(res.tasks)
            } catch (_: Exception) {
                serverOnline = false
            }
            delay(3000)
        }
    }

    val activeQueueCount = tasks.count { it.status == "downloading" || it.status == "queued" }

    val recentPlayable = remember(tasks, savedFiles) {
        tasks.filter { it.status == "completed" }
            .sortedByDescending { it.createdAt }
            .take(15)
            .map { t ->
                val saved = savedFiles.firstOrNull { it.serverTaskId == t.id }
                val lowerName = (t.mediaName ?: "").lowercase()
                val kind = when {
                    t.format?.contains("audio", ignoreCase = true) == true ||
                        lowerName.endsWith(".mp3") || lowerName.endsWith(".m4a") ||
                        lowerName.endsWith(".flac") || lowerName.endsWith(".wav") -> MediaKind.AUDIO
                    lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
                        lowerName.endsWith(".png") || lowerName.endsWith(".webp") -> MediaKind.IMAGE
                    else -> MediaKind.VIDEO
                }
                val serverStream = RetrofitClient.downloadTaskUrl(t.id, inline = true, mediaId = t.mediaId)
                MediaPlayRequest(
                    id = "task:${t.id}",
                    title = t.displayTitle(),
                    subtitle = t.displayChannel(),
                    thumbnailUrl = RetrofitClient.taskThumbnailUrl(t),
                    primaryUrl = saved?.contentUri ?: serverStream,
                    fallbackUrl = "$serverStream&compat=1",
                    kind = kind,
                    isLocalUri = saved != null,
                    onSaveToPhone = {
                        phoneDownloadManager.saveTaskToPhone(t)
                        scope.launch { snackbarHostState.showSnackbar("Saving \"${t.displayTitle()}\" to Private Vault...") }
                    },
                    onShare = saved?.let { savedFile ->
                        {
                            if (!phoneDownloadManager.shareSavedFile(savedFile, context)) {
                                scope.launch { snackbarHostState.showSnackbar("Unable to share \"${savedFile.title}\"") }
                            }
                        }
                    }
                )
            }
    }

    val destinations = remember {
        listOf(
            NavDestination("queue", "Queue", "Workspace", Icons.Default.Download),
            NavDestination("browser", "Browser", "Workspace", Icons.Default.TravelExplore),
            NavDestination("gallery", "Library", "Workspace", Icons.Default.VideoLibrary),
            NavDestination("settings", "Settings", "System", Icons.Default.Settings)
        )
    }

    @Composable
    fun ScreenContent(modifier: Modifier = Modifier) {
        Box(modifier = modifier.background(palette.body)) {
            when (activeTab) {
                "queue" -> DownloadCenterScreen(
                    tasks = tasks,
                    initialSharedUrl = initialSharedUrl,
                    onSharedUrlConsumed = onSharedUrlConsumed,
                    phoneDownloadManager = phoneDownloadManager,
                    onRefreshQueue = ::refreshQueueNow,
                    onPlayMedia = { playerController.open(it) },
                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
                "browser" -> InAppBrowserScreen(
                    phoneDownloadManager = phoneDownloadManager,
                    onRefreshQueue = ::refreshQueueNow,
                    onPlayMedia = { playerController.open(it) },
                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
                "gallery" -> MediaGalleryScreen(
                    phoneDownloadManager = phoneDownloadManager,
                    onPlayMedia = { playerController.open(it) },
                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
                "settings" -> SettingsScreen(
                    serverUrl = serverUrl,
                    onServerUrlChanged = onServerUrlChanged,
                    themeMode = themeMode,
                    onThemeModeChanged = onThemeModeChanged,
                    phoneDownloadManager = phoneDownloadManager,
                    appUpdateManager = appUpdateManager,
                    availableUpdate = availableUpdate,
                    onUpdateChecked = { info -> availableUpdate = info },
                    onOpenUpdateDialog = { info ->
                        availableUpdate = info
                        dialogUpdateInfo = info
                    },
                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
            }
        }
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomChromePadding = when (windowState.navigationLayout) {
        NavigationLayout.BottomTabBar -> navBottomInset + if (miniPlayerVisible) 166.dp else 92.dp
        NavigationLayout.NavigationRail -> if (miniPlayerVisible) 92.dp else 18.dp
        NavigationLayout.CollapsibleSidebar -> 20.dp
    }

    CompositionLocalProvider(LocalBottomChromePadding provides bottomChromePadding) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.body)
        ) {
            when (windowState.navigationLayout) {
                NavigationLayout.CollapsibleSidebar -> {
                    val sidebarWidth by animateDpAsState(
                        targetValue = if (sidebarExpanded) 248.dp else 78.dp,
                        label = "sidebarWidth"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        AppleCollapsibleSidebar(
                            width = sidebarWidth,
                            expanded = sidebarExpanded,
                            onToggleExpand = { sidebarExpanded = !sidebarExpanded },
                            destinations = destinations,
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            queueBadge = activeQueueCount.takeIf { it > 0 } ?: tasks.size,
                            hasUpdate = availableUpdate?.hasUpdate == true,
                            updateVersion = availableUpdate?.latestVersion,
                            onClickUpdate = { availableUpdate?.let { dialogUpdateInfo = it } },
                            serverOnline = serverOnline,
                            serverHost = serverUrl.removePrefix("https://").removePrefix("http://"),
                            playerController = playerController
                        )
                        VerticalDivider(thickness = 0.5.dp, color = palette.divider)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            ScreenContent(modifier = Modifier.fillMaxSize())
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(20.dp)
                                    .widthIn(max = 420.dp)
                            )
                        }
                    }
                }

                NavigationLayout.NavigationRail -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        AppleNavigationRail(
                            destinations = destinations,
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            queueBadge = activeQueueCount.takeIf { it > 0 } ?: tasks.size,
                            hasUpdate = availableUpdate?.hasUpdate == true,
                            serverOnline = serverOnline
                        )
                        VerticalDivider(thickness = 0.5.dp, color = palette.divider)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            ScreenContent(modifier = Modifier.fillMaxSize())
                            PersistentMiniPlayer(
                                controller = playerController,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .widthIn(max = 420.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = if (miniPlayerVisible) 88.dp else 16.dp)
                                    .widthIn(max = 420.dp)
                            )
                        }
                    }
                }

                NavigationLayout.BottomTabBar -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ScreenContent(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        )

                        // Functional Floating Chrome (Mini-Player + Frosted Capsule Tab Bar)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SnackbarHost(hostState = snackbarHostState)
                            PersistentMiniPlayer(
                                controller = playerController,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AppleFloatingCapsuleTabBar(
                                destinations = destinations,
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it },
                                queueBadge = activeQueueCount.takeIf { it > 0 } ?: tasks.size,
                                hasUpdate = availableUpdate?.hasUpdate == true
                            )
                        }
                    }
                }
            }

            IntegratedPlayerOverlay(
                controller = playerController,
                recentPlayable = recentPlayable,
                isInPipMode = isInPipMode
            )

            PhotoLightboxOverlay(controller = playerController)

            dialogUpdateInfo?.let { info ->
                AppUpdateDialog(
                    updateInfo = info,
                    updateManager = appUpdateManager,
                    onDismiss = { dialogUpdateInfo = null },
                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
            }
        }
    }
}

@Composable
private fun AppleFloatingCapsuleTabBar(
    destinations: List<NavDestination>,
    activeTab: String,
    onSelectTab: (String) -> Unit,
    queueBadge: Int,
    hasUpdate: Boolean
) {
    val palette = LocalAstryxPalette.current
    Surface(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .height(64.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.12f)
            ),
        shape = RoundedCornerShape(999.dp),
        color = palette.glassChrome,
        border = BorderStroke(0.75.dp, palette.glassRim)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = activeTab == dest.key
                val bgColor by animateColorAsState(
                    targetValue = if (selected) palette.accentContainer else Color.Transparent,
                    label = "tabPillBg"
                )
                val tintColor by animateColorAsState(
                    targetValue = if (selected) palette.accentText else palette.textSecondary,
                    label = "tabPillTint"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(bgColor)
                        .clickable { onSelectTab(dest.key) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = dest.label,
                                tint = tintColor,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(21.dp)
                            )
                            if (dest.key == "queue" && queueBadge > 0) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 2.dp, y = (-4).dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (queueBadge > 99) "99" else "$queueBadge",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else if (dest.key == "settings" && hasUpdate) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = (-2).dp, y = (-2).dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(palette.warning)
                                )
                            }
                        }
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = tintColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleNavigationRail(
    destinations: List<NavDestination>,
    activeTab: String,
    onSelectTab: (String) -> Unit,
    queueBadge: Int,
    hasUpdate: Boolean,
    serverOnline: Boolean?
) {
    val palette = LocalAstryxPalette.current
    Column(
        modifier = Modifier
            .width(82.dp)
            .fillMaxHeight()
            .background(palette.surface)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AstryxBrandMark(size = 38.dp)
        Spacer(Modifier.height(6.dp))

        destinations.forEach { dest ->
            val selected = activeTab == dest.key
            val bgColor by animateColorAsState(
                targetValue = if (selected) palette.accentContainer else Color.Transparent,
                label = "railPillBg"
            )
            val tint by animateColorAsState(
                targetValue = if (selected) palette.accentText else palette.textSecondary,
                label = "railPillTint"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .clickable { onSelectTab(dest.key) }
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        tint = tint,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .size(22.dp)
                    )
                    if (dest.key == "queue" && queueBadge > 0) {
                        Box(
                            modifier = Modifier
                                .offset(x = 2.dp, y = (-4).dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (queueBadge > 99) "99" else "$queueBadge",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (dest.key == "settings" && hasUpdate) {
                        Box(
                            modifier = Modifier
                                .offset(x = (-2).dp, y = (-2).dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette.warning)
                        )
                    }
                }
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = tint,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Surface(
            shape = CircleShape,
            color = palette.muted,
            border = BorderStroke(0.5.dp, palette.borderSubtle)
        ) {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(
                            when (serverOnline) {
                                true -> palette.success
                                false -> palette.error
                                null -> palette.warning
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun AppleCollapsibleSidebar(
    width: androidx.compose.ui.unit.Dp,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    destinations: List<NavDestination>,
    activeTab: String,
    onSelectTab: (String) -> Unit,
    queueBadge: Int,
    hasUpdate: Boolean,
    updateVersion: String?,
    onClickUpdate: () -> Unit,
    serverOnline: Boolean?,
    serverHost: String,
    playerController: AppPlayerController
) {
    val palette = LocalAstryxPalette.current
    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(palette.surface)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Brand & Collapse Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center
        ) {
            if (expanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AstryxBrandMark(size = 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KV Download",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (serverOnline) {
                                            true -> palette.success
                                            false -> palette.error
                                            null -> palette.warning
                                        }
                                    )
                            )
                            Text(
                                text = when (serverOnline) {
                                    true -> serverHost.ifBlank { "Online" }
                                    false -> "NAS Offline"
                                    null -> "Connecting..."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
            ) {
                Icon(
                    imageVector = if (expanded) Icons.AutoMirrored.Filled.MenuOpen else Icons.Default.Menu,
                    contentDescription = if (expanded) "Collapse sidebar" else "Expand sidebar",
                    tint = palette.textSecondary
                )
            }
        }

        if (!expanded) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AstryxBrandMark(size = 36.dp)
            }
        }

        val workspaceItems = destinations.filter { it.section == "Workspace" }
        val systemItems = destinations.filter { it.section == "System" }

        if (expanded) {
            Text(
                text = "WORKSPACE",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        workspaceItems.forEach { dest ->
            SidebarItemRow(
                dest = dest,
                expanded = expanded,
                selected = activeTab == dest.key,
                badgeText = if (dest.key == "queue" && queueBadge > 0) queueBadge.toString() else null,
                showDot = false,
                onClick = { onSelectTab(dest.key) }
            )
        }

        if (expanded) {
            Text(
                text = "SYSTEM",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = palette.textMuted,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 2.dp)
            )
        }

        systemItems.forEach { dest ->
            SidebarItemRow(
                dest = dest,
                expanded = expanded,
                selected = activeTab == dest.key,
                badgeText = null,
                showDot = dest.key == "settings" && hasUpdate,
                onClick = { onSelectTab(dest.key) }
            )
        }

        Spacer(Modifier.weight(1f))

        if (expanded && hasUpdate && !updateVersion.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClickUpdate),
                shape = RoundedCornerShape(12.dp),
                color = palette.warning.copy(alpha = if (palette.isDark) 0.16f else 0.10f),
                border = BorderStroke(0.5.dp, palette.warning.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdateAlt,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Update v$updateVersion",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.warning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (expanded) {
            PersistentMiniPlayer(
                controller = playerController,
                dockedInSidebar = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SidebarItemRow(
    dest: NavDestination,
    expanded: Boolean,
    selected: Boolean,
    badgeText: String?,
    showDot: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAstryxPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> palette.accentContainer
            isHovered -> palette.surfacePressed
            else -> Color.Transparent
        },
        label = "sidebarRowBg"
    )
    val fgColor = if (selected) palette.accentText else palette.textSecondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bgColor)
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(horizontal = if (expanded) 10.dp else 0.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
    ) {
        Icon(
            imageVector = dest.icon,
            contentDescription = dest.label,
            tint = fgColor,
            modifier = Modifier.size(20.dp)
        )
        if (expanded) {
            Text(
                text = dest.label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) palette.textPrimary else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) palette.accent else palette.muted
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = if (selected) Color.White else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            } else if (showDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.warning)
                )
            }
        }
    }
}
