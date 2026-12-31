package com.dalean.everthing.update

import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.EOFException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class GitHubUpdaterTest {

    @Test
    fun formatHttpError_explainsGitHubRateLimitWithWaitMinutes() {
        val msg = GitHubUpdater.formatHttpError(
            code = 403,
            errorBody = """{"message":"API rate limit exceeded for 1.2.3.4."}""",
            rateLimitRemaining = "0",
            rateLimitReset = "1000720",
            nowEpochSeconds = 1000000L,
        )
        assertEquals("GitHub 接口请求已达上限，请约 12 分钟后或切换网络重试（HTTP 403）", msg)
    }

    @Test
    fun formatHttpError_explainsForbiddenAndServerErrors() {
        val forbidden = GitHubUpdater.formatHttpError(
            code = 403,
            errorBody = """{"message":"Repository access blocked"}""",
        )
        assertEquals("GitHub 拒绝访问（HTTP 403：Repository access blocked）", forbidden)

        val gateway = GitHubUpdater.formatHttpError(code = 502)
        assertEquals("GitHub 服务暂时异常（HTTP 502），请稍后重试", gateway)

        val tooMany = GitHubUpdater.formatHttpError(code = 429)
        assertEquals("请求过于频繁，请稍后重试（HTTP 429）", tooMany)
    }

    @Test
    fun formatExceptionError_distinguishesCommonNetworkFailures() {
        assertEquals(
            "无法解析 GitHub 域名，请检查网络连接或 DNS",
            GitHubUpdater.formatExceptionError(
                UnknownHostException("Unable to resolve host \"api.github.com\""),
            ),
        )
        assertEquals(
            "连接 GitHub 超时，当前网络可能无法直连 GitHub",
            GitHubUpdater.formatExceptionError(
                SocketTimeoutException("failed to connect to api.github.com/20.205.243.168 after 12000ms"),
            ),
        )
        assertEquals(
            "等待 GitHub 响应超时，网络较慢或不稳定",
            GitHubUpdater.formatExceptionError(SocketTimeoutException("Read timed out")),
        )
        assertEquals(
            "当前无可用网络连接，请检查网络设置",
            GitHubUpdater.formatExceptionError(ConnectException("Network is unreachable")),
        )
        assertEquals(
            "与 GitHub 建立安全连接时被中断，请检查网络或代理",
            GitHubUpdater.formatExceptionError(SSLHandshakeException("Connection reset by peer")),
        )
        assertEquals(
            "安全连接（SSL/TLS）校验失败，请检查系统时间或网络代理",
            GitHubUpdater.formatExceptionError(SSLHandshakeException("Chain validation failed")),
        )
        assertEquals(
            "与 GitHub 的连接被中断，请检查网络波动或代理设置",
            GitHubUpdater.formatExceptionError(SocketException("Software caused connection abort")),
        )
        assertEquals(
            "与 GitHub 的连接异常中断，请检查网络或代理后重试",
            GitHubUpdater.formatExceptionError(EOFException("unexpected end of stream")),
        )
        assertEquals(
            "版本信息解析失败（接口返回格式异常）",
            GitHubUpdater.formatExceptionError(SerializationException("Unexpected JSON token")),
        )
    }

    @Test
    fun formatExceptionError_unwrapsNestedCause() {
        val wrapped = RuntimeException("wrapper", UnknownHostException("api.github.com"))
        val msg = GitHubUpdater.formatExceptionError(wrapped)
        assertTrue(msg.contains("无法解析 GitHub 域名"))
    }
}
