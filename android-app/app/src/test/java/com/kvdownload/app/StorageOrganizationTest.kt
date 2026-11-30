package com.kvdownload.app

import com.kvdownload.app.api.RetrofitClient
import com.kvdownload.app.api.SavedPhoneFile
import com.kvdownload.app.storage.ParallelRangeDownloader
import com.kvdownload.app.storage.PhoneDownloadManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageOrganizationTest {
    @Test
    fun normalizeUrlHandlesTrailingSlashAndScheme() {
        assertEquals("https://dl.khoavo.myds.me", RetrofitClient.normalizeUrl("https://dl.khoavo.myds.me/"))
        assertEquals("http://192.168.1.50:9292", RetrofitClient.normalizeUrl("http://192.168.1.50:9292/"))
        assertEquals("https://example.com", RetrofitClient.normalizeUrl("example.com/"))
        assertEquals(RetrofitClient.DEFAULT_SERVER_URL, RetrofitClient.normalizeUrl("   "))
    }

    @Test
    fun formatFileSizeFormatsReadableUnits() {
        assertEquals("0 B", PhoneDownloadManager.formatFileSize(0L))
        assertEquals("512 B", PhoneDownloadManager.formatFileSize(512L))
        assertEquals("2.0 KB", PhoneDownloadManager.formatFileSize(2048L))
        assertEquals("1.5 MB", PhoneDownloadManager.formatFileSize(1572864L))
    }

    @Test
    fun directMediaLinkRoutingSeparatesWebPagesFromStreams() {
        assertFalse(PhoneDownloadManager.isDirectMediaLink("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(PhoneDownloadManager.isDirectMediaLink("https://www.tiktok.com/@creator/video/7400000000000000001"))
        assertFalse(PhoneDownloadManager.isDirectMediaLink("https://tinhte.vn/thread/123"))

        assertTrue(PhoneDownloadManager.isDirectMediaLink("https://cdn.example.com/video/clip.mp4?token=abc"))
        assertTrue(PhoneDownloadManager.isDirectMediaLink("https://cdn.example.com/hls/master.m3u8"))
        assertTrue(PhoneDownloadManager.isDirectMediaLink("https://v16-webapp-prime.tiktokcdn.com/video/tos/123?mime_type=video_mp4"))
        assertTrue(PhoneDownloadManager.isDirectMediaLink("https://dl.khoavo.myds.me/download?id=abc"))
        assertTrue(PhoneDownloadManager.isDirectMediaLink("https://dl.khoavo.myds.me/api/browser/stream?url=https%3A%2F%2Fyoutube.com"))
    }

    @Test
    fun formatSpeedFormatsReadableRates() {
        assertEquals("", PhoneDownloadManager.formatSpeed(0L))
        assertEquals("512 B/s", PhoneDownloadManager.formatSpeed(512L))
        assertEquals("2.0 KB/s", PhoneDownloadManager.formatSpeed(2048L))
        assertEquals("1.5 MB/s", PhoneDownloadManager.formatSpeed(1572864L))
    }

    @Test
    fun parallelRangePlanChunksCoversFullSizeWithoutGaps() {
        assertTrue(ParallelRangeDownloader.planChunks(0L).isEmpty())

        val small = ParallelRangeDownloader.planChunks(2_000_000L)
        assertEquals(1, small.size)
        assertEquals(0L, small[0].start)
        assertEquals(1_999_999L, small[0].endInclusive)

        val medium = ParallelRangeDownloader.planChunks(50_000_000L)
        assertTrue(medium.size >= 6)
        assertEquals(0L, medium.first().start)
        assertEquals(49_999_999L, medium.last().endInclusive)
        for (i in 1 until medium.size) {
            assertEquals(medium[i - 1].endInclusive + 1L, medium[i].start)
        }
        assertEquals(50_000_000L, medium.sumOf { it.size })
    }

    @Test
    fun computeSharedMimeTypeResolvesSingleMultiAndMixed() {
        fun sample(id: String, name: String, category: String, mime: String) = SavedPhoneFile(
            id = id,
            fileName = name,
            title = id,
            category = category,
            mimeType = mime,
            sizeBytes = 1024L,
            savedAt = 1L,
            contentUri = "file:///private_vault/$name",
            relativePath = "Movies/KV Download/General/$name"
        )

        val video1 = sample("v1", "clip1.mp4", "video", "video/mp4")
        val video2 = sample("v2", "clip2.webm", "video", "video/webm")
        val photo1 = sample("p1", "pic1.jpg", "photo", "image/jpeg")
        val photo2 = sample("p2", "pic2.png", "photo", "image/png")
        val audio1 = sample("a1", "track1.mp3", "audio", "audio/mpeg")
        val audio2 = sample("a2", "track2.m4a", "audio", "audio/mp4")

        assertEquals("*/*", PhoneDownloadManager.computeSharedMimeType(emptyList()))
        assertEquals("video/mp4", PhoneDownloadManager.computeSharedMimeType(listOf(video1)))
        assertEquals("video/*", PhoneDownloadManager.computeSharedMimeType(listOf(video1, video2)))
        assertEquals("image/*", PhoneDownloadManager.computeSharedMimeType(listOf(photo1, photo2)))
        assertEquals("audio/*", PhoneDownloadManager.computeSharedMimeType(listOf(audio1, audio2)))
        assertEquals("*/*", PhoneDownloadManager.computeSharedMimeType(listOf(video1, photo1)))
    }
}
