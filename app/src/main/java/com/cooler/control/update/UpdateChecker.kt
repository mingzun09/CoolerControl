package com.cooler.control.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class UpdateInfo(
    val version: String,
    val notes: String,
    val apkUrl: String?,
    val pageUrl: String,
)

sealed interface UpdateResult {
    data object Checking : UpdateResult
    data class Available(val info: UpdateInfo) : UpdateResult
    data class UpToDate(val latest: String) : UpdateResult
    data class Failed(val reason: String) : UpdateResult
}

/** 通过 GitHub Releases API 检查更新（带连接回收、响应体上限与安全 URL 校验） */
object UpdateChecker {

    private const val API = "https://api.github.com/repos/mingzun09/CoolerControl/releases/latest"
    private const val MAX_RESPONSE_BYTES = 512 * 1024 // 512 KB 上限，防止异常大响应 OOM

    suspend fun check(currentVersion: String): UpdateResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CoolerControl")
            }
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateResult.Failed("HTTP $code")
            }

            val body = readBoundedUtf8(conn)
            val json = JSONObject(body)
            val tag = json.optString("tag_name").removePrefix("v").removePrefix("V").trim()
            if (tag.isBlank()) return@withContext UpdateResult.Failed("响应缺少 tag_name")

            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name")
                    val candidateUrl = a.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && isTrustedReleaseUrl(candidateUrl)) {
                        apkUrl = candidateUrl
                        break
                    }
                }
            }

            val pageUrl = json.optString("html_url").takeIf { isTrustedReleaseUrl(it) }
                ?: "https://github.com/mingzun09/CoolerControl/releases"

            if (VersionUtil.isNewer(tag, currentVersion)) {
                UpdateResult.Available(
                    UpdateInfo(
                        version = tag,
                        notes = json.optString("body").trim(),
                        apkUrl = apkUrl,
                        pageUrl = pageUrl,
                    ),
                )
            } else {
                UpdateResult.UpToDate(tag)
            }
        } catch (t: Throwable) {
            UpdateResult.Failed(t.message ?: t.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    private fun readBoundedUtf8(conn: HttpURLConnection): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        conn.inputStream.use { input ->
            while (true) {
                val n = input.read(buffer)
                if (n <= 0) break
                total += n
                if (total > MAX_RESPONSE_BYTES) {
                    throw IllegalStateException("更新响应体超出大小限制")
                }
                out.write(buffer, 0, n)
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /** 仅允许 HTTPS 且域名属于 GitHub 官方域的下载/发布页链接，防止恶意 Scheme 或重定向劫持 */
    fun isTrustedReleaseUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host == "github.com" ||
            host == "www.github.com" ||
            host == "objects.githubusercontent.com" ||
            host == "release-assets.githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    fun openTrustedUrl(context: Context, url: String): Boolean {
        if (!isTrustedReleaseUrl(url)) return false
        return runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrDefault(false)
    }
}
