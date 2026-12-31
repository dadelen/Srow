package com.dalean.everthing.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.EOFException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.ProtocolException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlin.coroutines.coroutineContext
import kotlin.math.ceil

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

    private class UpdateFailureException(message: String) : IOException(message)

    @Serializable
    private data class GitHubErrorDto(
        val message: String = "",
    )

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
                        val errorBody = readErrorBody(conn)
                        return@withContext CheckUpdateResult.Error(
                            formatHttpError(
                                code = code,
                                errorBody = errorBody,
                                rateLimitRemaining = conn.getHeaderField("X-RateLimit-Remaining"),
                                rateLimitReset = conn.getHeaderField("X-RateLimit-Reset"),
                                retryAfter = conn.getHeaderField("Retry-After"),
                            ),
                        )
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    if (body.isBlank()) {
                        return@withContext CheckUpdateResult.Error("GitHub 返回内容为空，无法读取版本信息")
                    }
                    if (body.trimStart().startsWith("<")) {
                        return@withContext CheckUpdateResult.Error("返回内容为网页而非版本数据，可能需要先完成网络认证")
                    }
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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CheckUpdateResult.Error(formatExceptionError(e))
            }
        }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val downloadUrl = release.apkDownloadUrl
            ?: throw UpdateFailureException("该版本未提供 APK 安装包")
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
                throw UpdateFailureException(
                    formatHttpError(
                        code = code,
                        errorBody = readErrorBody(conn),
                        rateLimitRemaining = conn.getHeaderField("X-RateLimit-Remaining"),
                        rateLimitReset = conn.getHeaderField("X-RateLimit-Reset"),
                        retryAfter = conn.getHeaderField("Retry-After"),
                    ),
                )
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
                if (location.isNullOrBlank()) throw UpdateFailureException("重定向地址为空")
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw UpdateFailureException("重定向次数过多")
    }

    private fun readErrorBody(conn: HttpURLConnection): String {
        return runCatching {
            conn.errorStream?.bufferedReader()?.use { reader ->
                val buffer = CharArray(4096)
                val count = reader.read(buffer)
                if (count > 0) String(buffer, 0, count) else ""
            }.orEmpty()
        }.getOrDefault("")
    }

    internal fun formatHttpError(
        code: Int,
        errorBody: String? = null,
        rateLimitRemaining: String? = null,
        rateLimitReset: String? = null,
        retryAfter: String? = null,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
    ): String {
        val apiMessage = errorBody
            ?.takeIf { it.isNotBlank() }
            ?.let { raw ->
                runCatching { json.decodeFromString<GitHubErrorDto>(raw).message.trim() }.getOrDefault("")
            }
            .orEmpty()
        val isRateLimited = (code == HttpURLConnection.HTTP_FORBIDDEN || code == 429) && (
            rateLimitRemaining?.trim() == "0" ||
                apiMessage.contains("rate limit", ignoreCase = true) ||
                errorBody.orEmpty().contains("rate limit", ignoreCase = true)
            )
        if (isRateLimited) {
            val waitMinutes = resolveRateLimitWaitMinutes(
                rateLimitReset = rateLimitReset,
                retryAfter = retryAfter,
                nowEpochSeconds = nowEpochSeconds,
            )
            return if (waitMinutes != null) {
                "GitHub 接口请求已达上限，请约 ${waitMinutes} 分钟后或切换网络重试（HTTP $code）"
            } else {
                "GitHub 接口请求已达上限，请稍后或切换网络重试（HTTP $code）"
            }
        }
        val compactApiDetail = apiMessage
            .replace(Regex("\\s+"), " ")
            .take(60)
        return when (code) {
            HttpURLConnection.HTTP_UNAUTHORIZED -> "GitHub 接口鉴权失败（HTTP 401）"
            HttpURLConnection.HTTP_FORBIDDEN -> {
                if (compactApiDetail.isNotBlank()) {
                    "GitHub 拒绝访问（HTTP 403：$compactApiDetail）"
                } else {
                    "GitHub 拒绝访问（HTTP 403）"
                }
            }
            HttpURLConnection.HTTP_CLIENT_TIMEOUT -> "请求 GitHub 超时（HTTP 408），请稍后重试"
            429 -> "请求过于频繁，请稍后重试（HTTP 429）"
            in 500..599 -> "GitHub 服务暂时异常（HTTP $code），请稍后重试"
            else -> {
                if (compactApiDetail.isNotBlank()) {
                    "GitHub 接口返回异常（HTTP $code：$compactApiDetail）"
                } else {
                    "GitHub 接口返回异常（HTTP $code）"
                }
            }
        }
    }

    private fun resolveRateLimitWaitMinutes(
        rateLimitReset: String?,
        retryAfter: String?,
        nowEpochSeconds: Long,
    ): Long? {
        val resetEpoch = rateLimitReset?.trim()?.toLongOrNull()
        if (resetEpoch != null && resetEpoch > nowEpochSeconds) {
            val mins = ceil((resetEpoch - nowEpochSeconds) / 60.0).toLong().coerceAtLeast(1L)
            if (mins <= 180L) return mins
        }
        val retrySecs = retryAfter?.trim()?.toLongOrNull()
        if (retrySecs != null && retrySecs > 0L) {
            val mins = ceil(retrySecs / 60.0).toLong().coerceAtLeast(1L)
            if (mins <= 180L) return mins
        }
        return null
    }

    internal fun formatExceptionError(e: Throwable): String {
        val cause = findMostSpecificCause(e)
        val rawMsg = cause.message.orEmpty().trim()
        val lower = rawMsg.lowercase()
        val compactDetail = rawMsg.replace(Regex("\\s+"), " ").take(80)
        return when (cause) {
            is UpdateFailureException -> compactDetail.ifBlank { "更新请求异常" }
            is SerializationException -> "版本信息解析失败（接口返回格式异常）"
            is UnknownHostException -> "无法解析 GitHub 域名，请检查网络连接或 DNS"
            is SocketTimeoutException -> {
                if (lower.contains("connect")) {
                    "连接 GitHub 超时，当前网络可能无法直连 GitHub"
                } else {
                    "等待 GitHub 响应超时，网络较慢或不稳定"
                }
            }
            is ConnectException -> {
                when {
                    lower.contains("unreachable") || lower.contains("enetunreach") ->
                        "当前无可用网络连接，请检查网络设置"
                    lower.contains("refused") || lower.contains("econnrefused") ->
                        "连接被拒绝，请检查代理或网络设置"
                    else -> "无法连接到 GitHub 服务器，请检查网络或代理设置"
                }
            }
            is SSLException -> {
                if (
                    lower.contains("reset") ||
                    lower.contains("closed by peer") ||
                    lower.contains("eof") ||
                    lower.contains("abort")
                ) {
                    "与 GitHub 建立安全连接时被中断，请检查网络或代理"
                } else {
                    "安全连接（SSL/TLS）校验失败，请检查系统时间或网络代理"
                }
            }
            is EOFException, is ProtocolException ->
                "与 GitHub 的连接异常中断，请检查网络或代理后重试"
            is SocketException -> {
                when {
                    lower.contains("unreachable") || lower.contains("enetunreach") ->
                        "当前无可用网络连接，请检查网络设置"
                    lower.contains("reset") ||
                        lower.contains("abort") ||
                        lower.contains("broken pipe") ||
                        lower.contains("closed") ->
                        "与 GitHub 的连接被中断，请检查网络波动或代理设置"
                    compactDetail.isNotBlank() -> "网络连接异常（$compactDetail）"
                    else -> "网络连接异常，请检查网络设置"
                }
            }
            is SecurityException -> "缺少网络访问权限"
            is IOException -> {
                if (compactDetail.isNotBlank()) {
                    "网络读取失败（$compactDetail）"
                } else {
                    "网络读取失败，请检查网络后重试"
                }
            }
            else -> {
                val detail = compactDetail.ifBlank { cause.javaClass.simpleName }
                "未知错误（$detail）"
            }
        }
    }

    private fun findMostSpecificCause(e: Throwable): Throwable {
        var current: Throwable? = e
        var best: Throwable = e
        repeat(6) {
            val node = current ?: return best
            if (
                node is UpdateFailureException ||
                node is SerializationException ||
                node is UnknownHostException ||
                node is SocketTimeoutException ||
                node is ConnectException ||
                node is SSLException ||
                node is EOFException ||
                node is ProtocolException ||
                node is SocketException ||
                node is SecurityException
            ) {
                return node
            }
            best = node
            current = node.cause?.takeIf { it !== node }
        }
        return best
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
