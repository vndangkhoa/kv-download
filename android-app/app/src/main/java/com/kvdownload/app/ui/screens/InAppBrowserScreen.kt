package com.kvdownload.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WifiOff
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.kvdownload.app.api.AV01ResolvedMedia
import com.kvdownload.app.api.AV01Resolver
import com.kvdownload.app.api.EnqueueItemInput
import com.kvdownload.app.api.QueueAddRequest
import com.kvdownload.app.api.RetrofitClient
import com.kvdownload.app.api.SniffedMedia
import com.kvdownload.app.api.XResolvedTweet
import com.kvdownload.app.api.XTwitterResolver
import com.kvdownload.app.player.MediaKind
import com.kvdownload.app.player.MediaPlayRequest
import com.kvdownload.app.storage.HlsSegmentDownloader
import com.kvdownload.app.storage.PhoneDownloadManager
import com.kvdownload.app.ui.adaptive.LocalBottomChromePadding
import com.kvdownload.app.ui.adaptive.LocalWindowState
import com.kvdownload.app.ui.adaptive.NavigationLayout
import com.kvdownload.app.ui.components.AppleIconPillButton
import com.kvdownload.app.ui.components.ApplePrimaryButton
import com.kvdownload.app.ui.components.AppleScreenHeader
import com.kvdownload.app.ui.components.AppleSegmentedControl
import com.kvdownload.app.ui.components.AppleSquircleIcon
import com.kvdownload.app.ui.components.AppleTonalButton
import com.kvdownload.app.ui.components.AstryxCard
import com.kvdownload.app.ui.components.AstryxStatusBadge
import com.kvdownload.app.ui.components.AstryxTone
import com.kvdownload.app.ui.theme.LocalAstryxPalette
import com.kvdownload.app.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Collections
import java.util.concurrent.TimeUnit

internal fun normalizeBrowserOmniboxUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return "https://www.google.com"
    val lower = trimmed.lowercase()
    if (lower.startsWith("http://") || lower.startsWith("https://")) return trimmed
    if (trimmed.contains(" ") || (!trimmed.contains(".") && !lower.startsWith("localhost"))) {
        return "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
    }
    return "https://$trimmed"
}

internal fun normalizeAv01QuickInput(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    if (AV01Resolver.isAV01Url(trimmed)) return trimmed
    if (trimmed.all { it.isDigit() } && trimmed.length >= 3) {
        return "https://av01.media/jp/video/$trimmed"
    }
    return null
}

internal fun resolveSafeWebNavigationUrl(rawUrl: String?): String? {
    val u = rawUrl?.trim().orEmpty()
    if (u.isEmpty()) return ""
    val lower = u.lowercase()
    if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("about:blank")) {
        return null
    }
    if (lower.startsWith("intent://")) {
        val marker = "S.browser_fallback_url="
        val idx = u.indexOf(marker)
        if (idx >= 0) {
            val encoded = u.substring(idx + marker.length).substringBefore(";")
            val decoded = runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrDefault("")
            if (decoded.startsWith("http://") || decoded.startsWith("https://")) {
                return decoded
            }
        }
    }
    return ""
}

private val ANDROID_YT_RE = Regex("""(?:youtube\.com/watch\?[^#]*v=|youtu\.be/|youtube\.com/shorts/)([a-zA-Z0-9_-]{11})""")
private val ANDROID_TT_RE = Regex("""tiktok\.com/(?:@[^/?#]+/video/\d+|t/[a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)

internal fun detectPlayablePageItem(rawUrl: String, pageTitle: String?): SniffedMedia? {
    val trimmed = rawUrl.trim()
    if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return null
    val ytMatch = ANDROID_YT_RE.find(trimmed)
    if (ytMatch != null) {
        val vid = ytMatch.groupValues[1]
        val title = pageTitle?.takeIf { it.isNotBlank() && !it.equals("YouTube", ignoreCase = true) }
            ?: "YouTube Video $vid"
        return SniffedMedia(
            id = "yt_$vid",
            url = "https://www.youtube.com/watch?v=$vid",
            type = "video",
            format = "YOUTUBE",
            title = title,
            thumbnail = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
            source = "webview_page",
            channel = "YouTube"
        )
    }
    if (ANDROID_TT_RE.containsMatchIn(trimmed)) {
        return SniffedMedia(
            id = "tt_${trimmed.hashCode()}",
            url = trimmed,
            type = "video",
            format = "TIKTOK",
            title = pageTitle?.takeIf { it.isNotBlank() } ?: "TikTok Video",
            source = "webview_page",
            channel = "TikTok"
        )
    }
    if (XTwitterResolver.isXStatusUrl(trimmed)) {
        return SniffedMedia(
            id = "x_${trimmed.hashCode()}",
            url = trimmed,
            type = "video",
            format = "X VIDEO",
            title = pageTitle?.takeIf { it.isNotBlank() } ?: "X / Twitter Video",
            source = "webview_page",
            channel = "X / Twitter"
        )
    }
    return null
}

private const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

private const val INJECTED_SNIFFER_JS = """
(function() {
  if (window.__kvAndroidSnifferInstalled) return;
  window.__kvAndroidSnifferInstalled = true;

  try {
    var origOpenWin = window.open;
    window.open = function(u) {
      if (u && typeof u === 'string' && /^https?:/i.test(u)) {
        location.href = u;
        return window;
      }
      return origOpenWin ? origOpenWin.apply(this, arguments) : null;
    };
  } catch (e) {}

  function emit(url, type, fmt, thumb, title) {
    if (!url || typeof url !== 'string') return;
    if (url.indexOf('data:application/vnd.apple.mpegurl;base64,') === 0 || url.indexOf('data:audio/mpegurl;base64,') === 0) {
      try {
        var b64 = url.split(',')[1] || '';
        var decoded = atob(b64);
        var urls = decoded.match(/https?:\/\/[^\s"'<>]+/g) || [];
        urls.forEach(function(m) { emit(m, 'video', 'M3U8 HLS', thumb, title); });
      } catch (e) {}
      return;
    }
    if (url.startsWith('data:') || url.startsWith('blob:')) return;
    try {
      window.KVSniffer.onMediaFound(JSON.stringify({
        url: url,
        type: type || 'video',
        format: fmt || '',
        thumbnail: thumb || '',
        title: title || document.title || '',
        referer: location.href || ''
      }));
    } catch (e) {}
  }

  function scanDom() {
    var title = document.title || '';
    document.querySelectorAll('video, audio').forEach(function(el) {
      var kind = el.tagName === 'AUDIO' ? 'audio' : 'video';
      var poster = el.getAttribute('poster') || '';
      if (el.currentSrc) emit(el.currentSrc, kind, '', poster, title);
      if (el.src) emit(el.src, kind, '', poster, title);
      el.querySelectorAll('source').forEach(function(s) {
        if (s.src) emit(s.src, kind, s.type || '', poster, title);
      });
    });

    document.querySelectorAll('img').forEach(function(img) {
      var w = img.naturalWidth || 0;
      var h = img.naturalHeight || 0;
      if (w >= 360 && h >= 240 && img.src) {
        emit(img.src, 'image', 'IMAGE', img.src, img.alt || title);
      }
    });
  }

  var origFetch = window.fetch;
  window.fetch = function() {
    try {
      var reqUrl = typeof arguments[0] === 'string' ? arguments[0] : (arguments[0] && arguments[0].url);
      if (reqUrl && /\.(m3u8|mpd|mp4|webm|mp3|m4a|aac)(\?|$)/i.test(reqUrl)) {
        emit(reqUrl, /\.(mp3|m4a|aac)/i.test(reqUrl) ? 'audio' : 'video', /\.m3u8/i.test(reqUrl) ? 'M3U8 HLS' : 'STREAM', '', document.title);
      }
    } catch (e) {}
    return origFetch.apply(this, arguments);
  };

  var origOpen = XMLHttpRequest.prototype.open;
  XMLHttpRequest.prototype.open = function(method, url) {
    try {
      if (typeof url === 'string' && /\.(m3u8|mpd|mp4|webm|mp3|m4a|aac)(\?|$)/i.test(url)) {
        emit(url, /\.(mp3|m4a|aac)/i.test(url) ? 'audio' : 'video', /\.m3u8/i.test(url) ? 'M3U8 HLS' : 'STREAM', '', document.title);
      }
    } catch (e) {}
    return origOpen.apply(this, arguments);
  };

  setTimeout(scanDom, 800);
  setInterval(scanDom, 3000);
})();
"""

private data class PendingBrowserDownload(
    val label: String,
    val items: List<SniffedMedia>,
    val canonicalServerUrl: String? = null,
    val isBatch: Boolean = false
)

private data class QuickBookmark(
    val title: String,
    val url: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val badge: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppBrowserScreen(
    phoneDownloadManager: PhoneDownloadManager,
    onRefreshQueue: () -> Unit,
    onPlayMedia: (MediaPlayRequest) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val windowState = LocalWindowState.current
    val bottomChromePadding = LocalBottomChromePadding.current
    val palette = LocalAstryxPalette.current
    val hPad = windowState.contentHorizontalPaddingDp.dp

    var addressInput by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf("") }
    var useServerProxy by remember { mutableStateOf(false) }
    var desktopMode by remember { mutableStateOf(windowState.isDesktop) }
    var defaultMobileUa by remember { mutableStateOf<String?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    var isLoadingPage by remember { mutableStateOf(false) }
    var pageLoadProgress by remember { mutableIntStateOf(0) }
    var pageCommitted by remember { mutableStateOf(false) }
    var pageErrorText by remember { mutableStateOf<String?>(null) }
    var pageLoadTimedOut by remember { mutableStateOf(false) }
    var loadNonce by remember { mutableIntStateOf(0) }

    var isSniffingServer by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customFullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    val dohFallbackHosts = remember { Collections.synchronizedSet(mutableSetOf<String>()) }

    val sniffedItems = remember { mutableStateListOf<SniffedMedia>() }
    var resolvedAV01 by remember { mutableStateOf<AV01ResolvedMedia?>(null) }
    var resolvedX by remember { mutableStateOf<XResolvedTweet?>(null) }
    var av01QuickInput by remember { mutableStateOf("") }
    var isResolvingQuickAv01 by remember { mutableStateOf(false) }

    var showSnifferSheet by remember { mutableStateOf(false) }
    var sniffTab by remember { mutableStateOf("video") }
    var selectedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    var formatQuality by remember { mutableStateOf("highest") }
    var pendingDownload by remember { mutableStateOf<PendingBrowserDownload?>(null) }

    fun mergeSniffed(incoming: List<SniffedMedia>) {
        incoming.forEach { item ->
            if (item.url.isNotBlank() && sniffedItems.none { it.url == item.url }) {
                sniffedItems.add(item)
            }
        }
        sniffedItems.sortBy {
            when (it.type) {
                "video" -> if (it.isStream == true) 0 else 1
                "audio" -> 2
                else -> 3
            }
        }
    }

    fun resolveAV01DirectOnPhone(target: String, onResolvedCallback: ((AV01ResolvedMedia) -> Unit)? = null) {
        if (!AV01Resolver.isAV01Url(target)) return
        isSniffingServer = true
        scope.launch {
            try {
                val av = AV01Resolver.resolve(target)
                resolvedAV01 = av
                val avItems = av.variants.map { variant ->
                    SniffedMedia(
                        id = "av01_${av.videoId}_${variant.label}",
                        url = variant.url,
                        type = "video",
                        format = "${variant.label} M3U8 HLS",
                        title = "${av.title} (${variant.label})",
                        thumbnail = av.thumbnail,
                        source = "av01_phone",
                        resolution = variant.label,
                        channel = "AV01",
                        isStream = true,
                        referer = av.referer,
                        variants = av.variants
                    )
                }
                mergeSniffed(avItems)
                onResolvedCallback?.invoke(av)
            } catch (e: Exception) {
                if (onResolvedCallback != null) {
                    onShowMessage(e.message ?: "Unable to resolve AV01 stream")
                }
            } finally {
                isSniffingServer = false
            }
        }
    }

    fun resolveXDirectOnPhone(target: String, onResolvedCallback: ((XResolvedTweet) -> Unit)? = null) {
        if (!XTwitterResolver.isXStatusUrl(target)) return
        isSniffingServer = true
        scope.launch {
            try {
                val xt = XTwitterResolver.resolve(target)
                resolvedX = xt
                val xItems = xt.videos.map { video ->
                    val picked = if (video.variants.isNotEmpty()) {
                        XTwitterResolver.selectVariant(video.variants, formatQuality)
                    } else {
                        null
                    }
                    val streamUrl = picked?.url ?: video.url
                    SniffedMedia(
                        id = "x_${xt.tweetId}_${video.id}",
                        url = streamUrl,
                        type = "video",
                        format = if (video.isGif) "GIF MP4" else "${picked?.label ?: "MP4"} X",
                        title = video.title.ifBlank { xt.title },
                        thumbnail = video.thumbnail ?: xt.thumbnail,
                        source = "x_phone",
                        resolution = picked?.label,
                        channel = xt.channel,
                        isStream = streamUrl.contains(".m3u8", ignoreCase = true),
                        referer = xt.referer,
                        variants = video.variants
                    )
                }
                mergeSniffed(xItems)
                onResolvedCallback?.invoke(xt)
            } catch (e: Exception) {
                if (onResolvedCallback != null) {
                    onShowMessage(e.message ?: "Unable to resolve X video")
                }
            } finally {
                isSniffingServer = false
            }
        }
    }

    fun triggerServerSniff(target: String) {
        if (target.isBlank()) return
        isSniffingServer = true
        scope.launch {
            try {
                val res = RetrofitClient.getApi().browserSniff(target)
                val skipOverride = (AV01Resolver.isAV01Url(target) && resolvedAV01 != null) ||
                    (XTwitterResolver.isXStatusUrl(target) && resolvedX != null)
                if (!skipOverride) {
                    mergeSniffed(res.items.map {
                        it.copy(referer = it.referer ?: target)
                    })
                }
            } catch (_: Exception) {
            } finally {
                isSniffingServer = false
            }
        }
    }

    fun resetToHome() {
        currentUrl = ""
        addressInput = ""
        webViewRef = null
        canGoBack = false
        canGoForward = false
        isLoadingPage = false
        pageCommitted = false
        pageErrorText = null
        pageLoadTimedOut = false
        sniffedItems.clear()
        resolvedAV01 = null
        resolvedX = null
    }

    fun loadTarget(raw: String, forceProxy: Boolean = useServerProxy) {
        val clean = normalizeBrowserOmniboxUrl(raw)
        addressInput = clean
        currentUrl = clean
        isLoadingPage = true
        pageLoadProgress = 8
        pageCommitted = false
        pageErrorText = null
        pageLoadTimedOut = false
        loadNonce++
        sniffedItems.clear()
        resolvedAV01 = null
        resolvedX = null
        selectedUrls = emptySet()

        detectPlayablePageItem(clean, null)?.let { mergeSniffed(listOf(it)) }
        when {
            AV01Resolver.isAV01Url(clean) -> resolveAV01DirectOnPhone(clean)
            XTwitterResolver.isXStatusUrl(clean) -> resolveXDirectOnPhone(clean)
            else -> triggerServerSniff(clean)
        }

        val loadUrl = if (forceProxy) RetrofitClient.browserProxyUrl(clean) else clean
        webViewRef?.loadUrl(loadUrl)
    }

    LaunchedEffect(currentUrl, loadNonce, pageCommitted, pageErrorText) {
        if (currentUrl.isBlank() || pageCommitted || pageErrorText != null) return@LaunchedEffect
        delay(12_000L)
        if (!pageCommitted && pageErrorText == null) {
            isLoadingPage = false
            pageLoadTimedOut = true
        }
    }

    fun openCurrentPageDownloadPicker() {
        val av = resolvedAV01
        if (av != null && av.variants.isNotEmpty()) {
            val picked = AV01Resolver.selectVariant(av.variants, formatQuality)
            pendingDownload = PendingBrowserDownload(
                label = av.title,
                items = listOf(
                    SniffedMedia(
                        id = "av01:${av.videoId}",
                        url = picked.url,
                        type = "video",
                        format = "${picked.label} M3U8 HLS",
                        title = av.title,
                        thumbnail = av.thumbnail,
                        source = "av01_phone",
                        resolution = picked.label,
                        channel = "AV01",
                        isStream = true,
                        referer = av.referer,
                        variants = av.variants
                    )
                ),
                canonicalServerUrl = currentUrl.ifBlank { "https://av01.media/jp/video/${av.videoId}" }
            )
            return
        }

        val xt = resolvedX
        if (xt != null && xt.videos.isNotEmpty()) {
            val ref = XTwitterResolver.parseStatusUrl(currentUrl)
            val vid = XTwitterResolver.selectVideo(xt, ref?.videoIndex ?: 0) ?: xt.videos.first()
            val picked = if (vid.variants.isNotEmpty()) {
                XTwitterResolver.selectVariant(vid.variants, formatQuality)
            } else {
                null
            }
            val bestUrl = picked?.url ?: vid.url
            pendingDownload = PendingBrowserDownload(
                label = vid.title.ifBlank { xt.title },
                items = listOf(
                    SniffedMedia(
                        id = "x:${xt.tweetId}:${vid.id}",
                        url = bestUrl,
                        type = "video",
                        format = if (vid.isGif) "GIF MP4" else "${picked?.label ?: "MP4"} X",
                        title = vid.title.ifBlank { xt.title },
                        thumbnail = vid.thumbnail ?: xt.thumbnail,
                        source = "x_phone",
                        resolution = picked?.label,
                        channel = xt.channel,
                        isStream = bestUrl.contains(".m3u8", ignoreCase = true),
                        referer = xt.referer,
                        variants = vid.variants
                    )
                ),
                canonicalServerUrl = currentUrl.ifBlank { xt.canonicalUrl }
            )
            return
        }

        val detectedVideo = sniffedItems.firstOrNull { it.type == "video" }
        if (detectedVideo != null) {
            pendingDownload = PendingBrowserDownload(
                label = detectedVideo.title.ifBlank { currentUrl },
                items = listOf(detectedVideo),
                canonicalServerUrl = when {
                    AV01Resolver.isAV01Url(currentUrl) -> currentUrl
                    XTwitterResolver.isXStatusUrl(currentUrl) -> currentUrl
                    else -> detectedVideo.url
                }
            )
            return
        }

        val pageUrl = currentUrl.ifBlank { return }
        pendingDownload = PendingBrowserDownload(
            label = webViewRef?.title?.takeIf { it.isNotBlank() } ?: pageUrl,
            items = listOf(
                SniffedMedia(
                    id = "page:${pageUrl.hashCode()}",
                    url = pageUrl,
                    type = "video",
                    format = "PAGE",
                    title = webViewRef?.title?.takeIf { it.isNotBlank() } ?: pageUrl,
                    referer = pageUrl
                )
            ),
            canonicalServerUrl = pageUrl
        )
    }

    fun executePendingDownloadToNas(req: PendingBrowserDownload) {
        pendingDownload = null
        scope.launch {
            try {
                if (req.isBatch && req.items.size > 1) {
                    RetrofitClient.getApi().addQueue(
                        QueueAddRequest(
                            items = req.items.map {
                                EnqueueItemInput(
                                    url = it.url,
                                    title = it.title,
                                    thumbnail = it.thumbnail,
                                    channel = it.channel,
                                    duration = it.duration,
                                    referer = it.referer ?: currentUrl.ifBlank { null }
                                )
                            },
                            format = formatQuality,
                            groupTitle = req.label,
                            groupType = "batch"
                        )
                    )
                    selectedUrls = emptySet()
                    showSnifferSheet = false
                    onRefreshQueue()
                    onShowMessage("Queued ${req.items.size} items to NAS server")
                } else {
                    val item = req.items.firstOrNull()
                    val serverUrl = req.canonicalServerUrl?.takeIf { it.isNotBlank() } ?: item?.url ?: return@launch
                    val serverFmt = item?.resolution?.lowercase()?.takeIf {
                        it in setOf("1080p", "720p", "480p", "360p")
                    } ?: formatQuality
                    RetrofitClient.getApi().addQueue(
                        QueueAddRequest(
                            items = listOf(
                                EnqueueItemInput(
                                    url = serverUrl,
                                    title = item?.title ?: req.label,
                                    thumbnail = item?.thumbnail,
                                    channel = item?.channel,
                                    duration = item?.duration,
                                    referer = item?.referer ?: currentUrl.ifBlank { null }
                                )
                            ),
                            format = serverFmt
                        )
                    )
                    onRefreshQueue()
                    onShowMessage("Queued on NAS: ${req.label}")
                }
            } catch (e: Exception) {
                onShowMessage(e.message ?: "Failed to queue on NAS server")
            }
        }
    }

    fun executePendingDownloadToPhone(req: PendingBrowserDownload) {
        pendingDownload = null
        if (req.isBatch && req.items.size > 1) {
            phoneDownloadManager.saveBatchToPhone(
                items = req.items,
                formatPref = formatQuality,
                defaultReferer = currentUrl.ifBlank { null },
                groupName = req.label
            )
            selectedUrls = emptySet()
            showSnifferSheet = false
            onShowMessage("Saving ${req.items.size} items to Private Vault...")
        } else {
            val item = req.items.firstOrNull() ?: return
            val effReferer = item.referer ?: currentUrl.ifBlank { null }
            val avPage = req.canonicalServerUrl?.takeIf { AV01Resolver.isAV01Url(it) }
            val xPage = req.canonicalServerUrl?.takeIf { XTwitterResolver.isXStatusUrl(it) }
            if (avPage != null) {
                phoneDownloadManager.saveHlsOrAV01ToPhone(
                    url = avPage,
                    title = item.title.ifBlank { req.label },
                    formatPref = item.resolution ?: formatQuality,
                    channel = "AV01",
                    referer = effReferer ?: AV01Resolver.REFERER
                )
            } else if (xPage != null) {
                phoneDownloadManager.saveXVideoToPhone(
                    url = xPage,
                    title = item.title.ifBlank { req.label },
                    formatPref = item.resolution ?: formatQuality,
                    channel = item.channel ?: "X / Twitter",
                    referer = effReferer ?: XTwitterResolver.REFERER
                )
            } else {
                phoneDownloadManager.saveDirectMediaToPhone(
                    mediaUrl = item.url,
                    title = item.title.ifBlank { req.label },
                    type = item.type,
                    channel = item.channel,
                    referer = effReferer,
                    formatPref = item.resolution ?: formatQuality
                )
            }
            onShowMessage("Saving privately inside KV Download...")
        }
    }

    @Composable
    fun SafariOmniboxPill(modifier: Modifier = Modifier) {
        Surface(
            modifier = modifier.heightIn(min = 42.dp),
            shape = RoundedCornerShape(999.dp),
            color = palette.muted,
            border = BorderStroke(0.5.dp, palette.borderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (useServerProxy) Icons.Default.Shield else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (useServerProxy) palette.accentText else palette.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (addressInput.isEmpty()) {
                        Text(
                            text = "Search or enter website URL",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = { if (addressInput.isNotBlank()) loadTarget(addressInput) }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (addressInput.isNotEmpty()) {
                    IconButton(
                        onClick = { addressInput = "" },
                        modifier = Modifier.sizeIn(minWidth = 36.dp, minHeight = 36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear address",
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        val target = addressInput.ifBlank { currentUrl }
                        if (target.isNotBlank()) loadTarget(target)
                    },
                    modifier = Modifier.sizeIn(minWidth = 38.dp, minHeight = 38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Go or Reload",
                        tint = if (addressInput.isNotBlank()) palette.accentText else palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    @Composable
    fun SnifferPanelContent(modifier: Modifier = Modifier, compactSheet: Boolean = false) {
        val visibleItems = sniffedItems.filter { sniffTab == "all" || it.type == sniffTab }
        val sniffKeys = listOf("video", "audio", "image", "all")

        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val isNarrowPane = maxWidth < 340.dp
            val sniffLabels = if (isNarrowPane) {
                listOf("Video", "Audio", "Photo", "All")
            } else {
                listOf(
                    "Video (${sniffedItems.count { it.type == "video" }})",
                    "Audio (${sniffedItems.count { it.type == "audio" }})",
                    "Photo (${sniffedItems.count { it.type == "image" }})",
                    "All (${sniffedItems.size})"
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compactSheet) 16.dp else 14.dp)
                    .padding(bottom = if (compactSheet) 24.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                @Composable
                fun QualityPills() {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("highest" to "Best", "1080p" to "1080p", "audio" to "MP3").forEach { (q, lbl) ->
                            val active = formatQuality == q
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) palette.accentContainer else palette.muted,
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { formatQuality = q }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) palette.accentText else palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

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
                        AppleSquircleIcon(
                            icon = Icons.Default.Radar,
                            backgroundColor = palette.accent,
                            size = 30.dp
                        )
                        Column {
                            Text(
                                text = "Live Sniffer",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "${sniffedItems.size} captured stream(s)",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }

                    if (!isNarrowPane) {
                        QualityPills()
                    }
                }

                if (isNarrowPane) {
                    QualityPills()
                }

            AppleSegmentedControl(
                items = sniffLabels,
                selectedIndex = sniffKeys.indexOf(sniffTab).coerceAtLeast(0),
                onSelect = { idx -> sniffTab = sniffKeys[idx] },
                modifier = Modifier.fillMaxWidth()
            )

            if (visibleItems.isEmpty()) {
                AstryxCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = if (isSniffingServer) {
                            "Resolving M3U8 streams and page media..."
                        } else {
                            "No streams captured yet. Open any webpage or paste an AV01 video URL."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = if (compactSheet) {
                        Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    } else {
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleItems, key = { it.url }) { item ->
                        val isSelected = selectedUrls.contains(item.url)
                        val isImage = item.type == "image" || item.type == "photo"
                        val effReferer = item.referer ?: currentUrl.ifBlank { null }
                        val itemIsHls = item.isStream == true || HlsSegmentDownloader.looksLikeHlsUrl(item.url)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.card,
                            border = BorderStroke(if (isSelected) 1.dp else 0.5.dp, if (isSelected) palette.accent else palette.borderSubtle)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            selectedUrls = if (isSelected) selectedUrls - item.url else selectedUrls + item.url
                                        }
                                    )
                                    if (!item.thumbnail.isNullOrBlank()) {
                                        AsyncImage(
                                            model = item.thumbnail,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(64.dp, 40.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            item.resolution?.let { AstryxStatusBadge(it, AstryxTone.Accent) }
                                            if (itemIsHls) AstryxStatusBadge("M3U8 HLS", AstryxTone.Info, showDot = true)
                                            else item.format?.let { AstryxStatusBadge(it, AstryxTone.Neutral) }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppleTonalButton(
                                        text = if (isImage) "View" else "Preview",
                                        icon = if (isImage) Icons.Default.Image else Icons.Default.PlayArrow,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val kind = when {
                                                isImage -> MediaKind.IMAGE
                                                item.type == "audio" -> MediaKind.AUDIO
                                                else -> MediaKind.VIDEO
                                            }
                                            onPlayMedia(
                                                MediaPlayRequest(
                                                    id = "sniff:${item.url.hashCode()}",
                                                    title = item.title,
                                                    subtitle = item.channel ?: item.format,
                                                    thumbnailUrl = item.thumbnail,
                                                    primaryUrl = item.url,
                                                    fallbackUrl = if (isImage) null else RetrofitClient.browserStreamUrl(item.url, effReferer),
                                                    kind = kind,
                                                    isHls = itemIsHls,
                                                    referer = effReferer,
                                                    variants = item.variants.orEmpty(),
                                                    onSaveToPhone = {
                                                        phoneDownloadManager.saveDirectMediaToPhone(
                                                            mediaUrl = item.url,
                                                            title = item.title,
                                                            type = item.type,
                                                            channel = item.channel,
                                                            referer = effReferer,
                                                            formatPref = item.resolution ?: formatQuality
                                                        )
                                                        onShowMessage("Saving privately inside KV Download...")
                                                    }
                                                )
                                            )
                                        }
                                    )

                                    ApplePrimaryButton(
                                        text = "Download",
                                        icon = Icons.Default.Download,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val canonicalUrl = when {
                                                AV01Resolver.isAV01Url(currentUrl) -> currentUrl
                                                XTwitterResolver.isXStatusUrl(currentUrl) -> currentUrl
                                                else -> item.url
                                            }
                                            pendingDownload = PendingBrowserDownload(
                                                label = item.title.ifBlank { canonicalUrl },
                                                items = listOf(item),
                                                canonicalServerUrl = canonicalUrl
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedUrls.isNotEmpty()) {
                    ApplePrimaryButton(
                        text = "Download Selected (${selectedUrls.size})",
                        icon = Icons.Default.Download,
                        onClick = {
                            val chosen = sniffedItems.filter { selectedUrls.contains(it.url) }
                            if (chosen.isNotEmpty()) {
                                pendingDownload = PendingBrowserDownload(
                                    label = "Browser Batch (${chosen.size})",
                                    items = chosen,
                                    isBatch = true
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        }
    }

    @Composable
    fun BrowserViewportPane(modifier: Modifier = Modifier) {
        val webBottomPad = if (currentUrl.isNotBlank() &&
            customFullscreenView == null &&
            windowState.navigationLayout == NavigationLayout.BottomTabBar
        ) {
            bottomChromePadding
        } else {
            0.dp
        }

        Column(modifier = modifier.fillMaxSize()) {
            // Safari-inspired unified toolbar
            Surface(color = palette.surface) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (windowState.isTwoPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppleIconPillButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                enabled = canGoBack,
                                onClick = { webViewRef?.goBack() }
                            )
                            AppleIconPillButton(
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward",
                                enabled = canGoForward,
                                onClick = { webViewRef?.goForward() }
                            )
                            AppleIconPillButton(
                                icon = Icons.Default.Home,
                                contentDescription = "Bookmarks Home",
                                onClick = { resetToHome() }
                            )

                            SafariOmniboxPill(modifier = Modifier.weight(1f))

                            if (currentUrl.isNotBlank()) {
                                ApplePrimaryButton(
                                    text = "Download",
                                    icon = Icons.Default.Download,
                                    onClick = { openCurrentPageDownloadPicker() }
                                )
                            }

                            AppleIconPillButton(
                                icon = if (desktopMode) Icons.Default.DesktopWindows else Icons.Default.Smartphone,
                                contentDescription = if (desktopMode) "Desktop UA" else "Mobile UA",
                                active = desktopMode,
                                onClick = {
                                    val next = !desktopMode
                                    desktopMode = next
                                    webViewRef?.let { wv ->
                                        wv.settings.userAgentString = if (next) DESKTOP_CHROME_UA else defaultMobileUa
                                        wv.settings.useWideViewPort = true
                                        wv.settings.loadWithOverviewMode = true
                                        if (currentUrl.isNotBlank()) wv.reload()
                                    }
                                }
                            )

                            AppleIconPillButton(
                                icon = Icons.Default.Shield,
                                contentDescription = if (useServerProxy) "Server Proxy Enabled" else "Direct Mode",
                                active = useServerProxy,
                                onClick = {
                                    val next = !useServerProxy
                                    useServerProxy = next
                                    if (currentUrl.isNotBlank()) loadTarget(currentUrl, forceProxy = next)
                                }
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppleIconPillButton(
                                    icon = if (canGoBack) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Home,
                                    contentDescription = if (canGoBack) "Back" else "Home",
                                    enabled = currentUrl.isNotBlank() || canGoBack,
                                    onClick = {
                                        if (canGoBack) webViewRef?.goBack() else resetToHome()
                                    }
                                )

                                SafariOmniboxPill(modifier = Modifier.weight(1f))

                                Box(contentAlignment = Alignment.TopEnd) {
                                    AppleIconPillButton(
                                        icon = Icons.Default.Radar,
                                        contentDescription = "Open Sniffer",
                                        active = sniffedItems.isNotEmpty() || isSniffingServer,
                                        onClick = {
                                            if (currentUrl.isNotBlank()) {
                                                when {
                                                    AV01Resolver.isAV01Url(currentUrl) -> resolveAV01DirectOnPhone(currentUrl)
                                                    XTwitterResolver.isXStatusUrl(currentUrl) -> resolveXDirectOnPhone(currentUrl)
                                                    else -> triggerServerSniff(currentUrl)
                                                }
                                            }
                                            showSnifferSheet = true
                                        }
                                    )
                                    if (sniffedItems.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${sniffedItems.size}",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Box {
                                    AppleIconPillButton(
                                        icon = Icons.Default.MoreHoriz,
                                        contentDescription = "Browser menu",
                                        onClick = { showOverflowMenu = true }
                                    )
                                    DropdownMenu(
                                        expanded = showOverflowMenu,
                                        onDismissRequest = { showOverflowMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Start Page / Bookmarks") },
                                            onClick = {
                                                showOverflowMenu = false
                                                resetToHome()
                                            }
                                        )
                                        if (canGoForward) {
                                            DropdownMenuItem(
                                                text = { Text("Forward") },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    webViewRef?.goForward()
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(if (desktopMode) "Switch to Mobile Site" else "Request Desktop Site") },
                                            onClick = {
                                                showOverflowMenu = false
                                                val next = !desktopMode
                                                desktopMode = next
                                                webViewRef?.let { wv ->
                                                    wv.settings.userAgentString = if (next) DESKTOP_CHROME_UA else defaultMobileUa
                                                    wv.settings.useWideViewPort = true
                                                    wv.settings.loadWithOverviewMode = true
                                                    if (currentUrl.isNotBlank()) wv.reload()
                                                }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (useServerProxy) "Proxy: On (Tap for Direct)" else "Proxy: Off (Tap for NAS Proxy)") },
                                            onClick = {
                                                showOverflowMenu = false
                                                val next = !useServerProxy
                                                useServerProxy = next
                                                if (currentUrl.isNotBlank()) loadTarget(currentUrl, forceProxy = next)
                                            }
                                        )
                                    }
                                }
                            }

                            if (currentUrl.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ApplePrimaryButton(
                                        text = "Download Page",
                                        icon = Icons.Default.Download,
                                        onClick = { openCurrentPageDownloadPicker() }
                                    )
                                    AppleTonalButton(
                                        text = if (isSniffingServer) "Sniffing..." else "Sniffer (${sniffedItems.size})",
                                        icon = Icons.Default.Radar,
                                        accentTinted = sniffedItems.isNotEmpty(),
                                        onClick = {
                                            when {
                                                AV01Resolver.isAV01Url(currentUrl) -> resolveAV01DirectOnPhone(currentUrl)
                                                XTwitterResolver.isXStatusUrl(currentUrl) -> resolveXDirectOnPhone(currentUrl)
                                                else -> triggerServerSniff(currentUrl)
                                            }
                                            showSnifferSheet = true
                                        }
                                    )
                                    AppleTonalButton(
                                        text = if (useServerProxy) "Proxy On" else "Direct",
                                        icon = Icons.Default.Shield,
                                        accentTinted = useServerProxy,
                                        onClick = {
                                            val next = !useServerProxy
                                            useServerProxy = next
                                            loadTarget(currentUrl, forceProxy = next)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (isLoadingPage && pageLoadProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { pageLoadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = palette.accent,
                            trackColor = Color.Transparent
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.divider)

            resolvedAV01?.let { av ->
                AstryxCard(
                    emphasized = true,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = av.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Extracted ${av.variants.joinToString(", ") { it.label }} M3U8 streams",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        AstryxStatusBadge("M3U8 READY", AstryxTone.Success, showDot = true)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApplePrimaryButton(
                            text = "Play",
                            icon = Icons.Default.PlayArrow,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val picked = AV01Resolver.selectVariant(av.variants, formatQuality)
                                onPlayMedia(
                                    MediaPlayRequest(
                                        id = "av01:${av.videoId}",
                                        title = av.title,
                                        subtitle = "AV01 · ${picked.label}",
                                        thumbnailUrl = av.thumbnail,
                                        primaryUrl = picked.url,
                                        fallbackUrl = RetrofitClient.browserStreamUrl(currentUrl.ifBlank { "https://av01.media/jp/video/${av.videoId}" }, av.referer),
                                        kind = MediaKind.VIDEO,
                                        isHls = true,
                                        referer = av.referer,
                                        variants = av.variants,
                                        onSaveToPhone = {
                                            phoneDownloadManager.saveHlsOrAV01ToPhone(
                                                url = currentUrl.ifBlank { "https://av01.media/jp/video/${av.videoId}" },
                                                title = av.title,
                                                formatPref = formatQuality,
                                                channel = "AV01",
                                                referer = av.referer
                                            )
                                            onShowMessage("Saving AV01 M3U8 privately inside KV Download...")
                                        }
                                    )
                                )
                            }
                        )
                        AppleTonalButton(
                            text = "Download",
                            icon = Icons.Default.Download,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val picked = AV01Resolver.selectVariant(av.variants, formatQuality)
                                val canonical = currentUrl.ifBlank { "https://av01.media/jp/video/${av.videoId}" }
                                pendingDownload = PendingBrowserDownload(
                                    label = av.title,
                                    items = listOf(
                                        SniffedMedia(
                                            id = "av01:${av.videoId}",
                                            url = picked.url,
                                            type = "video",
                                            format = "${picked.label} M3U8 HLS",
                                            title = av.title,
                                            thumbnail = av.thumbnail,
                                            source = "av01_phone",
                                            resolution = picked.label,
                                            channel = "AV01",
                                            isStream = true,
                                            referer = av.referer,
                                            variants = av.variants
                                        )
                                    ),
                                    canonicalServerUrl = canonical
                                )
                            }
                        )
                    }
                }
            }

            resolvedX?.let { xt ->
                val ref = XTwitterResolver.parseStatusUrl(currentUrl)
                val vid = XTwitterResolver.selectVideo(xt, ref?.videoIndex ?: 0)
                if (vid != null) {
                    val picked = if (vid.variants.isNotEmpty()) {
                        XTwitterResolver.selectVariant(vid.variants, formatQuality)
                    } else {
                        null
                    }
                    val streamUrl = picked?.url ?: vid.url
                    val canonical = currentUrl.ifBlank { xt.canonicalUrl }
                    AstryxCard(
                        emphasized = true,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = vid.title.ifBlank { xt.title },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subParts = listOfNotNull(
                                    xt.channel.takeIf { it.isNotBlank() },
                                    picked?.label ?: if (vid.isGif) "GIF MP4" else "MP4"
                                )
                                Text(
                                    text = subParts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            AstryxStatusBadge(
                                if (vid.isGif) "X GIF READY" else "X VIDEO READY",
                                AstryxTone.Success,
                                showDot = true
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ApplePrimaryButton(
                                text = "Play",
                                icon = Icons.Default.PlayArrow,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onPlayMedia(
                                        MediaPlayRequest(
                                            id = "x:${xt.tweetId}:${vid.id}",
                                            title = vid.title.ifBlank { xt.title },
                                            subtitle = xt.channel,
                                            thumbnailUrl = vid.thumbnail ?: xt.thumbnail,
                                            primaryUrl = streamUrl,
                                            fallbackUrl = RetrofitClient.browserStreamUrl(streamUrl, xt.referer),
                                            kind = MediaKind.VIDEO,
                                            isHls = streamUrl.contains(".m3u8", ignoreCase = true),
                                            referer = xt.referer,
                                            variants = vid.variants,
                                            onSaveToPhone = {
                                                phoneDownloadManager.saveXVideoToPhone(
                                                    url = canonical,
                                                    title = vid.title.ifBlank { xt.title },
                                                    formatPref = formatQuality,
                                                    channel = xt.channel,
                                                    referer = xt.referer
                                                )
                                                onShowMessage("Saving X video privately inside KV Download...")
                                            }
                                        )
                                    )
                                }
                            )
                            AppleTonalButton(
                                text = "Download",
                                icon = Icons.Default.Download,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pendingDownload = PendingBrowserDownload(
                                        label = vid.title.ifBlank { xt.title },
                                        items = listOf(
                                            SniffedMedia(
                                                id = "x:${xt.tweetId}:${vid.id}",
                                                url = streamUrl,
                                                type = "video",
                                                format = if (vid.isGif) "GIF MP4" else "${picked?.label ?: "MP4"} X",
                                                title = vid.title.ifBlank { xt.title },
                                                thumbnail = vid.thumbnail ?: xt.thumbnail,
                                                source = "x_phone",
                                                resolution = picked?.label,
                                                channel = xt.channel,
                                                isStream = streamUrl.contains(".m3u8", ignoreCase = true),
                                                referer = xt.referer,
                                                variants = vid.variants
                                            )
                                        ),
                                        canonicalServerUrl = canonical
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (currentUrl.isBlank()) {
                val bookmarks = remember {
                    listOf(
                        QuickBookmark("Google", "https://www.google.com", "Web search", Icons.Default.Search, Color(0xFF2563EB)),
                        QuickBookmark("YouTube", "https://m.youtube.com", "4K & playlists", Icons.Default.PlayArrow, Color(0xFFDC2626)),
                        QuickBookmark("TikTok", "https://www.tiktok.com", "Reels & audio", Icons.Default.VideoLibrary, Color(0xFF1C1C1E)),
                        QuickBookmark("X (Twitter)", "https://x.com", "Videos & GIFs", Icons.Default.PlayArrow, Color(0xFF18181B), badge = "HD"),
                        QuickBookmark("Facebook", "https://m.facebook.com", "Reels & profiles", Icons.Default.Public, Color(0xFF1877F2)),
                        QuickBookmark("AV01 Media", "https://av01.media", "HLS CDN extractor", Icons.Default.Radar, Color(0xFF4F46E5), badge = "HLS"),
                        QuickBookmark("Tinhte.vn", "https://tinhte.vn", "Tech community", Icons.Default.Public, Color(0xFF0284C7)),
                        QuickBookmark("SoundCloud", "https://soundcloud.com", "MP3 & mixes", Icons.Default.Audiotrack, Color(0xFFEA580C))
                    )
                }
                val gridCols = if (windowState.widthDp >= 560) 3 else 2

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 780.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = hPad,
                            end = hPad,
                            top = 12.dp,
                            bottom = bottomChromePadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            AppleScreenHeader(
                                title = "Browser",
                                subtitle = "Sniff HLS streams, extract AV01 CDN, or capture web media"
                            )
                        }

                        item {
                            AstryxCard(emphasized = true) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AppleSquircleIcon(
                                        icon = Icons.Default.Radar,
                                        backgroundColor = palette.accent,
                                        size = 34.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "AV01 Direct Extractor",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Resolves M3U8 directly via CDN even when ISP blocks HTML",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = av01QuickInput,
                                    onValueChange = { av01QuickInput = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = palette.muted.copy(alpha = 0.45f),
                                        unfocusedContainerColor = palette.muted.copy(alpha = 0.45f),
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.borderSubtle
                                    ),
                                    placeholder = {
                                        Text(
                                            "av01.media/jp/video/... or ID (e.g. 226601)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                )

                                ApplePrimaryButton(
                                    text = if (isResolvingQuickAv01) "Resolving CDN..." else "Extract AV01 M3U8",
                                    icon = Icons.Default.Radar,
                                    loading = isResolvingQuickAv01,
                                    enabled = av01QuickInput.isNotBlank() && !isResolvingQuickAv01,
                                    onClick = {
                                        val normalized = normalizeAv01QuickInput(av01QuickInput)
                                        if (normalized == null) {
                                            onShowMessage("Enter an av01.media video URL or numeric ID")
                                        } else {
                                            isResolvingQuickAv01 = true
                                            addressInput = normalized
                                            resolveAV01DirectOnPhone(normalized) { av ->
                                                isResolvingQuickAv01 = false
                                                onShowMessage("Resolved ${av.title} (${av.variants.size} qualities)")
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        item {
                            Text(
                                text = "FAVORITES",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 0.7.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.textMuted,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        items(bookmarks.chunked(gridCols)) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { bm ->
                                    AstryxCard(
                                        onClick = { loadTarget(bm.url, forceProxy = false) },
                                        contentPadding = PaddingValues(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            AppleSquircleIcon(
                                                icon = bm.icon,
                                                backgroundColor = bm.color,
                                                size = 34.dp
                                            )
                                            if (bm.badge != null) {
                                                AstryxStatusBadge(bm.badge, AstryxTone.Accent)
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = bm.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = bm.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                repeat(gridCols - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                val showRecoveryOverlay = pageErrorText != null || pageLoadTimedOut
                val showLoadingOverlay = isLoadingPage && !pageCommitted && !showRecoveryOverlay
                val isAv01Site = currentUrl.contains("av01", ignoreCase = true)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = webBottomPad)
                        .background(palette.surface)
                ) {
                    val bgArgb = palette.surface.toArgb()
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            configureWebView(
                                WebView(ctx),
                                backgroundColorArgb = bgArgb,
                                desktopMode = desktopMode,
                                dohFallbackHosts = dohFallbackHosts,
                                onInitMobileUa = { defaultMobileUa = it },
                                onProgressChanged = { prog ->
                                    pageLoadProgress = prog
                                    if (prog >= 85) isLoadingPage = false
                                },
                                onPageCommitVisible = {
                                    pageCommitted = true
                                    isLoadingPage = false
                                    pageLoadTimedOut = false
                                    pageErrorText = null
                                },
                                onReceivedMainError = { msg ->
                                    isLoadingPage = false
                                    pageErrorText = msg
                                },
                                onEnterCustomFullscreen = { view, callback ->
                                    customFullscreenView = view
                                    customFullscreenCallback = callback
                                },
                                onExitCustomFullscreen = {
                                    customFullscreenView = null
                                    customFullscreenCallback = null
                                },
                                onPageStarted = { pageUrl ->
                                    isLoadingPage = true
                                    pageErrorText = null
                                    pageLoadTimedOut = false
                                    if (!pageUrl.contains("/api/browser/proxy")) {
                                        currentUrl = pageUrl
                                        addressInput = pageUrl
                                        detectPlayablePageItem(pageUrl, null)?.let { mergeSniffed(listOf(it)) }
                                        if (AV01Resolver.isAV01Url(pageUrl) && resolvedAV01?.videoId != AV01Resolver.parseVideoIdAndSlug(pageUrl)?.first) {
                                            resolveAV01DirectOnPhone(pageUrl)
                                        } else if (XTwitterResolver.isXStatusUrl(pageUrl) && resolvedX?.tweetId != XTwitterResolver.parseStatusUrl(pageUrl)?.tweetId) {
                                            resolveXDirectOnPhone(pageUrl)
                                        }
                                    }
                                },
                                onVisitedUrl = { view, updatedUrl ->
                                    canGoBack = view.canGoBack()
                                    canGoForward = view.canGoForward()
                                    if (updatedUrl.startsWith("http") && !updatedUrl.contains("/api/browser/proxy")) {
                                        currentUrl = updatedUrl
                                        addressInput = updatedUrl
                                        detectPlayablePageItem(updatedUrl, view.title)?.let { mergeSniffed(listOf(it)) }
                                        if (XTwitterResolver.isXStatusUrl(updatedUrl) && resolvedX?.tweetId != XTwitterResolver.parseStatusUrl(updatedUrl)?.tweetId) {
                                            resolveXDirectOnPhone(updatedUrl)
                                        }
                                        view.evaluateJavascript(INJECTED_SNIFFER_JS, null)
                                    }
                                },
                                onPageFinished = { view ->
                                    isLoadingPage = false
                                    pageLoadProgress = 100
                                    pageCommitted = true
                                    canGoBack = view.canGoBack()
                                    canGoForward = view.canGoForward()
                                    view.title?.let { t ->
                                        view.url?.let { u ->
                                            detectPlayablePageItem(u, t)?.let { mergeSniffed(listOf(it)) }
                                        }
                                    }
                                    view.evaluateJavascript(INJECTED_SNIFFER_JS, null)
                                },
                                onMediaDetected = { item ->
                                    scope.launch(Dispatchers.Main) {
                                        mergeSniffed(listOf(item))
                                    }
                                }
                            ).also { wv ->
                                webViewRef = wv
                                val loadUrl = if (useServerProxy) RetrofitClient.browserProxyUrl(currentUrl) else currentUrl
                                wv.loadUrl(loadUrl)
                            }
                        }
                    )

                    if (showLoadingOverlay) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.body.copy(alpha = 0.96f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AstryxCard(emphasized = true, modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = palette.accent)
                                    Text(
                                        text = "Loading ${Uri.parse(currentUrl).host ?: currentUrl}...",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (pageLoadProgress in 1..99) {
                                            "Connecting (${pageLoadProgress}%) · ${if (useServerProxy) "Server Proxy" else "Direct DoH"}"
                                        } else {
                                            "Connecting via ${if (useServerProxy) "Server Proxy" else "Direct Mode"}..."
                                        },
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = palette.textSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AppleTonalButton(
                                            text = if (useServerProxy) "Direct Mode" else "Proxy Mode",
                                            onClick = {
                                                val next = !useServerProxy
                                                useServerProxy = next
                                                loadTarget(currentUrl, forceProxy = next)
                                            }
                                        )
                                        AppleTonalButton(
                                            text = "Cancel",
                                            onClick = {
                                                webViewRef?.stopLoading()
                                                isLoadingPage = false
                                                pageLoadTimedOut = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showRecoveryOverlay) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.body)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AstryxCard(emphasized = true, modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.WifiOff, contentDescription = null, tint = palette.warning, modifier = Modifier.size(28.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (pageLoadTimedOut) "Site timed out or blocked" else "Page could not load",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = pageErrorText ?: "No response within 12s from ${Uri.parse(currentUrl).host ?: currentUrl}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ApplePrimaryButton(
                                        text = "Retry",
                                        icon = Icons.Default.Refresh,
                                        modifier = Modifier.weight(1f),
                                        onClick = { loadTarget(currentUrl, forceProxy = useServerProxy) }
                                    )
                                    AppleTonalButton(
                                        text = if (useServerProxy) "Direct" else "Server Proxy",
                                        icon = Icons.Default.Shield,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val next = !useServerProxy
                                            useServerProxy = next
                                            loadTarget(currentUrl, forceProxy = next)
                                        }
                                    )
                                }

                                if (isAv01Site) {
                                    HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                                    Text(
                                        text = "AV01 CDN Extractor",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.accentText
                                    )
                                    Text(
                                        text = "Bypass ISP blocks by resolving M3U8 directly from iw01.xyz CDN.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                    OutlinedTextField(
                                        value = av01QuickInput,
                                        onValueChange = { av01QuickInput = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        placeholder = { Text("av01.media/jp/video/226601 or 226601") }
                                    )
                                    ApplePrimaryButton(
                                        text = "Extract AV01 Video",
                                        icon = Icons.Default.Radar,
                                        enabled = !isResolvingQuickAv01 && (av01QuickInput.isNotBlank() || AV01Resolver.isAV01Url(currentUrl)),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            val candidate = normalizeAv01QuickInput(av01QuickInput)
                                                ?: normalizeAv01QuickInput(currentUrl)
                                            if (candidate == null) {
                                                onShowMessage("Paste an av01.media video URL or numeric ID")
                                            } else {
                                                isResolvingQuickAv01 = true
                                                resolveAV01DirectOnPhone(candidate) { av ->
                                                    isResolvingQuickAv01 = false
                                                    pageErrorText = null
                                                    pageLoadTimedOut = false
                                                    onShowMessage("Resolved ${av.title} — tap Play or Download")
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (customFullscreenView != null) {
                        AndroidView(
                            factory = { customFullscreenView!! },
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black),
                            onRelease = {
                                customFullscreenCallback?.onCustomViewHidden()
                            }
                        )
                    }
                }
            }
        }
    }

    when {
        windowState.isTabletop -> {
            Column(modifier = Modifier.fillMaxSize()) {
                BrowserViewportPane(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(windowState.tabletopTopPaneHeightDp.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(palette.surface)
                        .padding(top = 10.dp)
                ) {
                    SnifferPanelContent(modifier = Modifier.fillMaxSize(), compactSheet = false)
                }
            }
        }

        windowState.isTwoPane -> {
            val leftWeight = if (windowState.isBook) windowState.bookLeadingPaneWeight else 0.62f
            val rightWeight = (1f - leftWeight).coerceAtLeast(0.32f)

            Row(modifier = Modifier.fillMaxSize()) {
                BrowserViewportPane(
                    modifier = Modifier
                        .weight(leftWeight)
                        .fillMaxHeight()
                )
                if (windowState.isBook) {
                    Spacer(Modifier.width(windowState.hingeGapDp.dp))
                } else {
                    VerticalDivider(thickness = 0.5.dp, color = palette.divider)
                }
                Box(
                    modifier = Modifier
                        .weight(rightWeight)
                        .fillMaxHeight()
                        .background(palette.surface)
                        .padding(top = 12.dp)
                ) {
                    SnifferPanelContent(modifier = Modifier.fillMaxSize(), compactSheet = false)
                }
            }
        }

        else -> {
            BrowserViewportPane(modifier = Modifier.fillMaxSize())
        }
    }

    if (showSnifferSheet && !windowState.isTwoPane && !windowState.isTabletop) {
        ModalBottomSheet(
            onDismissRequest = { showSnifferSheet = false },
            containerColor = palette.elevated
        ) {
            Box(modifier = Modifier.navigationBarsPadding()) {
                SnifferPanelContent(compactSheet = true)
            }
        }
    }

    pendingDownload?.let { req ->
        val qualityKeys = listOf("highest", "1080p", "720p", "audio")
        val qualityLabels = listOf("Best", "1080p", "720p", "MP3")
        ModalBottomSheet(
            onDismissRequest = { pendingDownload = null },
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
                Text(
                    text = "Choose Destination",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = req.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                AppleSegmentedControl(
                    items = qualityLabels,
                    selectedIndex = qualityKeys.indexOf(formatQuality).coerceAtLeast(0),
                    onSelect = { idx -> formatQuality = qualityKeys[idx] },
                    modifier = Modifier.fillMaxWidth()
                )

                AstryxCard(
                    emphasized = true,
                    onClick = { executePendingDownloadToNas(req) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppleSquircleIcon(
                            icon = Icons.Default.CloudUpload,
                            backgroundColor = palette.accent,
                            size = 38.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NAS (Server)",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Queue on ${RetrofitClient.getBaseUrl().removePrefix("https://").removePrefix("http://")} with automatic organization",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = palette.textMuted)
                    }
                }

                AstryxCard(
                    onClick = { executePendingDownloadToPhone(req) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppleSquircleIcon(
                            icon = Icons.Default.Lock,
                            backgroundColor = palette.success,
                            size = 38.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phone (Private Vault)",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Save privately inside KV Download — hidden from Gallery and other apps",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = palette.textMuted)
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureWebView(
    webView: WebView,
    backgroundColorArgb: Int,
    desktopMode: Boolean,
    dohFallbackHosts: MutableSet<String>,
    onInitMobileUa: (String) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onPageCommitVisible: () -> Unit,
    onReceivedMainError: (String) -> Unit,
    onEnterCustomFullscreen: (View, WebChromeClient.CustomViewCallback?) -> Unit,
    onExitCustomFullscreen: () -> Unit,
    onPageStarted: (String) -> Unit,
    onVisitedUrl: (WebView, String) -> Unit,
    onPageFinished: (WebView) -> Unit,
    onMediaDetected: (SniffedMedia) -> Unit
): WebView {
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

    webView.setBackgroundColor(backgroundColorArgb)
    webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        javaScriptCanOpenWindowsAutomatically = true
        setSupportMultipleWindows(false)
        cacheMode = WebSettings.LOAD_DEFAULT
        mediaPlaybackRequiresUserGesture = false
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        loadWithOverviewMode = true
        useWideViewPort = true
        val cleanMobileUa = userAgentString.replace("; wv)", ")").replace("; wv", "")
        onInitMobileUa(cleanMobileUa)
        userAgentString = if (desktopMode) DESKTOP_CHROME_UA else cleanMobileUa
    }

    webView.addJavascriptInterface(
        object {
            @JavascriptInterface
            fun onMediaFound(rawJson: String) {
                try {
                    val obj = JSONObject(rawJson)
                    val u = obj.optString("url")
                    if (u.isNotBlank()) {
                        val type = obj.optString("type", "video")
                        val fmt = obj.optString("format", "")
                        val title = obj.optString("title", "Detected Media")
                        val thumb = obj.optString("thumbnail", "").ifBlank { null }
                        val ref = obj.optString("referer", "").ifBlank { null }
                        onMediaDetected(
                            SniffedMedia(
                                id = "wv_${u.hashCode()}",
                                url = u,
                                type = type,
                                format = fmt.ifBlank { type.uppercase() },
                                title = title.ifBlank { "Detected Media" },
                                thumbnail = thumb,
                                source = "dom",
                                isStream = u.contains(".m3u8") || u.contains(".mpd"),
                                referer = ref
                            )
                        )
                    }
                } catch (_: Exception) {}
            }
        },
        "KVSniffer"
    )

    val streamInterceptRe = Regex("""\.(m3u8|mpd|mp4|webm|m4a|mp3|aac|flac)(\?|$)""", RegexOption.IGNORE_CASE)

    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            onProgressChanged(newProgress)
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            if (view != null) {
                view.layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                onEnterCustomFullscreen(view, callback)
            }
        }

        override fun onHideCustomView() {
            onExitCustomFullscreen()
        }
    }

    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val safe = resolveSafeWebNavigationUrl(request?.url?.toString())
            return when {
                safe == null -> false
                safe.isNotEmpty() -> {
                    view?.loadUrl(safe)
                    true
                }
                else -> true
            }
        }

        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
            super.doUpdateVisitedHistory(view, url, isReload)
            if (view != null && url != null) {
                onVisitedUrl(view, url)
            }
        }

        override fun onPageCommitVisible(view: WebView?, url: String?) {
            super.onPageCommitVisible(view, url)
            onPageCommitVisible()
        }

        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
            super.onReceivedError(view, request, error)
            if (request?.isForMainFrame == true) {
                val host = request.url?.host?.lowercase()
                val code = error?.errorCode ?: -1
                if (code == ERROR_HOST_LOOKUP && !host.isNullOrBlank() && dohFallbackHosts.add(host)) {
                    view?.post { view.loadUrl(request.url.toString()) }
                    return
                }
                val desc = error?.description?.toString()?.takeIf { it.isNotBlank() } ?: "Connection error"
                onReceivedMainError("$desc (code $code)")
            }
        }

        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
            val reqUrl = request?.url?.toString()
            if (!reqUrl.isNullOrBlank()) {
                val lowerFull = reqUrl.lowercase()
                val isTikTokMp4 = lowerFull.contains("tiktokcdn") && lowerFull.contains("mime_type=video_mp4")
                if (streamInterceptRe.containsMatchIn(reqUrl) || isTikTokMp4) {
                    val lower = reqUrl.substringBefore('?').lowercase()
                    if (!lower.endsWith(".m4s") && !lower.endsWith(".ts") && !lowerFull.contains("googlevideo.com/videoplayback")) {
                        val isAudio = lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".aac") || lower.endsWith(".flac")
                        val isHls = lower.endsWith(".m3u8") || lower.endsWith(".mpd")
                        val ref = request.requestHeaders?.get("Referer")
                        onMediaDetected(
                            SniffedMedia(
                                id = "net_${reqUrl.hashCode()}",
                                url = reqUrl,
                                type = if (isAudio) "audio" else "video",
                                format = if (isHls) "M3U8 HLS" else if (isAudio) "AUDIO" else "MP4",
                                title = reqUrl.substringBefore('?').substringAfterLast('/').ifBlank { "Captured Stream" },
                                source = "webview_net",
                                isStream = isHls,
                                referer = ref
                            )
                        )
                    }
                }

                val host = request.url?.host?.lowercase()
                if (!host.isNullOrBlank() && dohFallbackHosts.contains(host) && request.method.equals("GET", ignoreCase = true)) {
                    try {
                        val client = RetrofitClient.okHttpClient.newBuilder()
                            .callTimeout(8, TimeUnit.SECONDS)
                            .connectTimeout(6, TimeUnit.SECONDS)
                            .readTimeout(6, TimeUnit.SECONDS)
                            .build()
                        val b = Request.Builder().url(reqUrl)
                        request.requestHeaders?.forEach { (k, v) ->
                            if (!k.equals("Host", ignoreCase = true)) b.header(k, v)
                        }
                        runCatching { CookieManager.getInstance().getCookie(reqUrl) }.getOrNull()?.let { c ->
                            if (c.isNotBlank()) b.header("Cookie", c)
                        }
                        client.newCall(b.build()).execute().use { resp ->
                            val rawCt = resp.header("Content-Type") ?: "text/html; charset=utf-8"
                            val mime = rawCt.substringBefore(';').trim().ifBlank { "text/html" }
                            val charset = Regex("""charset=([^;\s]+)""", RegexOption.IGNORE_CASE)
                                .find(rawCt)?.groupValues?.getOrNull(1) ?: "UTF-8"
                            val bytes = resp.body?.bytes() ?: ByteArray(0)
                            val statusCode = resp.code.takeIf { it in 100..599 } ?: 200
                            return WebResourceResponse(
                                mime,
                                charset,
                                statusCode,
                                resp.message.ifBlank { "OK" },
                                emptyMap(),
                                ByteArrayInputStream(bytes)
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
            }
            return super.shouldInterceptRequest(view, request)
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            if (url != null) onPageStarted(url)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            if (view != null) onPageFinished(view)
        }
    }

    return webView
}
