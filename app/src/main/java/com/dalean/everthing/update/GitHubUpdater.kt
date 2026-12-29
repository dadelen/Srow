package com.dalean.everthing.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkName: String?,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
)

sealed interface CheckUpdateResult {
    data class UpdateAvailable(val release: ReleaseInfo) : CheckUpdateResult
    data class UpToDate(val currentVersion: String) : CheckUpdateResult
    data class Error(val message: String) : CheckUpdateResult
}

sealed interface InstallResult {
    data object Started : InstallResult
    data object NeedUnknownSourcesPermission : InstallResult
    data class Error(val message: String) : InstallResult
}

object GitHubUpdater {
    private const val REPO_OWNER = "dadelen"
    private const val REPO_NAME = "Srow"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class GitHubReleaseDto(
        @SerialName("tag_name") val tagName: String = "",
        val name: String = "",
        val body: String = "",
        @SerialName("html_url") val htmlUrl: String = "",
        val assets: List<GitHubAssetDto> = emptyList(),
    )

    @Serializable
    private data class GitHubAssetDto(
        val name: String = "",
        @SerialName("browser_download_url") val browserDownloadUrl: String = "",
        val size: Long = 0L,
    )

    suspend fun checkLatestRelease(currentVersion: String): CheckUpdateResult =
        withContext(Dispatchers.IO) {
            try {
                val conn = openConnection(LATEST_RELEASE_API, READ_TIMEOUT_MS)
                try {
                    val code = conn.responseCode
                    if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                        return@withContext CheckUpdateResult.UpToDate(currentVersion)
                    }
                    if (code !in 200..299) {
                        return@withContext CheckUpdateResult.Error("GitHub 接口返回 HTTP $code")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val dto = json.decodeFromString<GitHubReleaseDto>(body)
                    val remoteVersion = normalizeVersion(dto.tagName)
                    if (remoteVersion.isBlank()) {
                        return@withContext CheckUpdateResult.Error("未解析到有效版本号")
                    }
                    if (compareVersions(remoteVersion, normalizeVersion(currentVersion)) <= 0) {
                        return@withContext CheckUpdateResult.UpToDate(currentVersion)
                    }
                    val apkAsset = dto.assets.firstOrNull {
                        it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.isNotBlank()
                    }
                    CheckUpdateResult.UpdateAvailable(
                        ReleaseInfo(
                            tagName = dto.tagName,
                            versionName = remoteVersion,
                            title = dto.name.ifBlank { dto.tagName },
                            notes = dto.body.trim(),
                            htmlUrl = dto.htmlUrl.ifBlank {
                                "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"
                            },
                            apkName = apkAsset?.name,
                            apkDownloadUrl = apkAsset?.browserDownloadUrl,
                            apkSizeBytes = apkAsset?.size ?: 0L,
                        ),
                    )
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                CheckUpdateResult.Error(e.localizedMessage ?: "网络连接失败")
            }
        }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val downloadUrl = release.apkDownloadUrl
            ?: error("该版本未提供 APK 安装包")
        val fileName = (release.apkName ?: "Stow-${release.versionName}.apk")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name != fileName) old.delete()
        }
        val tempFile = File(updatesDir, "$fileName.part")
        val targetFile = File(updatesDir, fileName)
        if (tempFile.exists()) tempFile.delete()

        val conn = openConnectionWithRedirects(downloadUrl, DOWNLOAD_READ_TIMEOUT_MS)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("下载失败（HTTP $code）")
            }
            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastReported = 0f
                    var lastReportTimeNs = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val progress = (downloaded.toFloat() / totalBytes.toFloat())
                                .coerceIn(lastReported, 1f)
                            val nowNs = System.nanoTime()
                            val elapsedMs = (nowNs - lastReportTimeNs) / 1_000_000L
                            if ((progress - lastReported >= 0.005f && elapsedMs >= 50L) || progress >= 1f) {
                                lastReported = progress
                                lastReportTimeNs = nowNs
                                withContext(Dispatchers.Main.immediate) {
                                    onProgress(progress)
                                }
                            }
                        }
                    }
                    output.flush()
                }
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            withContext(Dispatchers.Main.immediate) {
                onProgress(1f)
            }
            targetFile
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): InstallResult {
        if (!apkFile.exists()) {
            return InstallResult.Error("安装包文件不存在")
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            return InstallResult.NeedUnknownSourcesPermission
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallResult.Started
        }.getOrElse { e ->
            InstallResult.Error(e.localizedMessage ?: "无法启动系统安装程序")
        }
    }

    fun openUnknownSourcesSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format("%.1f MB", mb) else "${bytes / 1024} KB"
    }

    private fun openConnection(url: String, readTimeoutMs: Int): HttpURLConnection {
        return (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Stow-Android")
        }
    }

    private fun openConnectionWithRedirects(
        startUrl: String,
        readTimeoutMs: Int,
        maxRedirects: Int = 5,
    ): HttpURLConnection {
        var currentUrl = startUrl
        repeat(maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Stow-Android")
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) error("重定向地址为空")
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        error("重定向次数过多")
    }

    internal fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")

    internal fun compareVersions(a: String, b: String): Int {
        val pa = a.split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
