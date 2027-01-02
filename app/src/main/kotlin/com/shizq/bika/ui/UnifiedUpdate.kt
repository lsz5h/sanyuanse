package com.shizq.bika.ui

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.shizq.bika.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

/** User-visible Sanyuanse version; the upstream versionName stays 1.11.28 for package compatibility. */
const val SANYUANSE_VERSION = "v0.15.1-beta.1"

const val SANYUANSE_GITHUB_RELEASES_URL = "https://github.com/lsz5h/sanyuanse/releases"

private const val GITHUB_RELEASES_API =
    "https://api.github.com/repos/lsz5h/sanyuanse/releases?per_page=50"

private const val GITHUB_RELEASE_DOWNLOAD_PREFIX =
    "https://github.com/lsz5h/sanyuanse/releases/"

/** Only GitHub release downloads from this project may be installed in-app. */
internal fun isTrustedUpdateAssetUrl(url: String): Boolean =
    url.startsWith(GITHUB_RELEASE_DOWNLOAD_PREFIX, ignoreCase = true)

internal enum class UnifiedReleaseStage(val rank: Int) {
    ALPHA(0),
    BETA(1),
    RC(2),
    STABLE(3),
}

internal data class UnifiedSemver(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val stage: UnifiedReleaseStage = UnifiedReleaseStage.STABLE,
    val stageNumber: Int = 0,
) : Comparable<UnifiedSemver> {
    override fun compareTo(other: UnifiedSemver): Int =
        compareValuesBy(
            this,
            other,
            { it.major },
            { it.minor },
            { it.patch },
            { it.stage.rank },
            { it.stageNumber },
        )
}

private val SANYUAN_VERSION_PATTERN = Regex(
    """^v?(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)(?:\.(\d+))?)?$""",
    RegexOption.IGNORE_CASE,
)

/**
 * Parses release tags such as v0.13.0-beta.1 and 0.13.0. Within the same
 * major.minor.patch, alpha < beta < rc < stable; numbered pre-releases sort
 * numerically, so beta.2 < beta.10 < the final v0.13.0.
 */
internal fun parseSanyuanVersion(raw: String): UnifiedSemver? {
    val match = SANYUAN_VERSION_PATTERN.matchEntire(raw.trim()) ?: return null
    val stage = when (match.groupValues[4].lowercase()) {
        "alpha" -> UnifiedReleaseStage.ALPHA
        "beta" -> UnifiedReleaseStage.BETA
        "rc" -> UnifiedReleaseStage.RC
        else -> UnifiedReleaseStage.STABLE
    }
    return UnifiedSemver(
        major = match.groupValues[1].toIntOrNull() ?: return null,
        minor = match.groupValues[2].toIntOrNull() ?: return null,
        patch = match.groupValues[3].toIntOrNull() ?: return null,
        stage = stage,
        stageNumber = match.groupValues[5].toIntOrNull() ?: 0,
    )
}

data class UnifiedUpdateAsset(
    val name: String,
    val url: String,
    val size: Long,
    val digest: String? = null,
)

data class UnifiedUpdateRelease(
    val tag: String,
    val title: String,
    val url: String,
    val notes: String,
    val assets: List<UnifiedUpdateAsset>,
)

data class UnifiedUpdateCheck(
    val currentVersion: String,
    val latest: UnifiedUpdateRelease?,
    val updateAvailable: Boolean,
    val asset: UnifiedUpdateAsset?,
    val deviceAbi: String?,
)

/** Process-wide result shared by the silent launch check and the Settings update entry. */
object UnifiedUpdateMonitor {
    var result by mutableStateOf<UnifiedUpdateCheck?>(null)
        private set
    private var inFlight = false

    suspend fun refreshSilently() {
        if (inFlight) return
        inFlight = true
        try {
            result = GitHubUpdateChecker().check()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A silent startup check must never interrupt or pop up anything.
        } finally {
            inFlight = false
        }
    }

    fun publish(check: UnifiedUpdateCheck) {
        result = check
    }
}

/**
 * Tiny GitHub Releases client for the in-app update card. It only reads the
 * public release list — no token. The update card downloads an asset only
 * after the user taps the download button and hands the verified APK to the
 * Android package installer.
 */
internal class GitHubUpdateChecker(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    suspend fun check(): UnifiedUpdateCheck = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(GITHUB_RELEASES_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Sanyuanse/$SANYUANSE_VERSION (Android)")
            .get()
            .build()
        val body = http.newCall(request).execute().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) {
                val detail = apiMessage(text)
                throw IOException("GitHub API 返回 HTTP ${response.code}" + (detail?.let { "：$it" } ?: ""))
            }
            text
        }
        val array = Json.parseToJsonElement(body) as? JsonArray ?: throw IOException("GitHub Release 返回格式异常")
        val releases = array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            if (obj["draft"]?.jsonPrimitive?.contentOrNull == "true") return@mapNotNull null
            val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val version = parseSanyuanVersion(tag) ?: return@mapNotNull null
            val assets = (obj["assets"] as? JsonArray).orEmpty().mapNotNull { assetElement ->
                val asset = assetElement as? JsonObject ?: return@mapNotNull null
                val name = asset["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                UnifiedUpdateAsset(
                    name = name,
                    url = url,
                    size = asset["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L,
                    digest = asset["digest"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                )
            }
            version to UnifiedUpdateRelease(
                tag = tag,
                title = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                url = obj["html_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: SANYUANSE_GITHUB_RELEASES_URL,
                notes = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                assets = assets,
            )
        }
        val latestPair = releases.maxByOrNull { it.first }
        val current = parseSanyuanVersion(SANYUANSE_VERSION) ?: UnifiedSemver(0, 0, 0)
        val updateAvailable = latestPair != null && latestPair.first > current
        val abi = supportedDeviceAbi()
        val latest = latestPair?.second
        UnifiedUpdateCheck(
            currentVersion = SANYUANSE_VERSION,
            latest = latest,
            updateAvailable = updateAvailable,
            asset = if (updateAvailable && latest != null) selectAsset(latest.assets, abi) else null,
            deviceAbi = abi,
        )
    }

    private fun apiMessage(body: String): String? = runCatching {
        Json.parseToJsonElement(body).jsonObject["message"]?.jsonPrimitive?.contentOrNull
    }.getOrNull()?.takeIf { it.isNotBlank() }?.take(160)

    private fun supportedDeviceAbi(): String? {
        val supported = Build.SUPPORTED_ABIS.orEmpty()
        return supported.firstOrNull { abi ->
            abi == "arm64-v8a" || abi == "armeabi-v7a" || abi == "x86_64"
        }
    }

    private fun selectAsset(assets: List<UnifiedUpdateAsset>, abi: String?): UnifiedUpdateAsset? {
        val apkAssets = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (abi != null) {
            apkAssets.firstOrNull { it.name.endsWith("-$abi.apk", ignoreCase = true) }?.let { return it }
        }
        return apkAssets.firstOrNull { it.name.contains("universal", ignoreCase = true) }
    }
}

@Composable
fun UnifiedUpdateCard(viewModel: UnifiedUpdateViewModel = hiltViewModel()) {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val checker = remember { GitHubUpdateChecker() }
    var checking by remember { mutableStateOf(false) }
    val result = UnifiedUpdateMonitor.result
    val downloadState = viewModel.state
    var error by remember { mutableStateOf<String?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onHostResumed() }

    fun open(url: String) {
        runCatching { uriHandler.openUri(url) }
    }

    fun check() {
        if (checking) return
        checking = true
        error = null
        scope.launch {
            try {
                UnifiedUpdateMonitor.publish(checker.check())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message?.takeIf { it.isNotBlank() }?.take(180) ?: "无法连接 GitHub，请稍后重试"
            } finally {
                checking = false
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("应用更新", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "当前 $SANYUANSE_VERSION · 检查 GitHub Releases",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { check() }, enabled = !checking) {
                    if (checking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        when {
                            checking -> "检查中…"
                            result != null || error != null -> "重新检查"
                            else -> "检查更新"
                        },
                    )
                }
            }

            if (result == null && error == null && !checking) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "从 GitHub Releases 检查新版本；确认后可在应用内下载，完成后自动调起系统安装器。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            error?.let { message ->
                Spacer(Modifier.height(8.dp))
                Text(
                    "检查更新失败：$message",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { check() }) { Text("重试") }
                    TextButton(onClick = { open(SANYUANSE_GITHUB_RELEASES_URL) }) { Text("在浏览器打开 GitHub Releases") }
                }
            }

            result?.let { checked ->
                val latest = checked.latest
                Spacer(Modifier.height(8.dp))
                if (checked.updateAvailable && latest != null) {
                    Text(
                        "发现新版本 ${latest.tag}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (latest.title.isNotBlank() && latest.title != latest.tag) {
                        Spacer(Modifier.height(2.dp))
                        Text(latest.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "当前 ${checked.currentVersion} → ${latest.tag} · 设备 ABI：${checked.deviceAbi ?: "未知"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val download = downloadState.takeIf { it.releaseTag == latest.tag }
                    val downloadedFile = download?.downloadedFile?.let { path ->
                        File(path).takeIf { it.exists() }
                    }
                    val hasDownloaded = download != null && !download.downloading && downloadedFile != null
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                if (hasDownloaded) {
                                    viewModel.installDownloaded()
                                } else {
                                    viewModel.startDownload(checked)
                                }
                            },
                            enabled = if (hasDownloaded) {
                                true
                            } else {
                                !downloadState.downloading && checked.asset != null
                            }
                        ) {
                            Text(
                                when {
                                    hasDownloaded -> "安装"
                                    download?.downloading == true ->
                                        "下载中 ${(download.progress * 100).toInt().coerceIn(0, 100)}%"
                                    else -> "下载更新"
                                },
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        TextButton(onClick = { open(latest.url) }) { Text("打开发布页") }
                    }
                    if (download?.downloading == true) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { download.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            buildString {
                                append("正在下载更新包：${(download.progress * 100).toInt().coerceIn(0, 100)}%")
                                if (download.totalBytes > 0L) {
                                    append(" · ${formatUpdateBytes(download.downloadedBytes)} / ")
                                    append(formatUpdateBytes(download.totalBytes))
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (hasDownloaded && download != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            when {
                                download.installStarted -> "已调起系统安装器；如安装未完成，可点“安装”重试。"
                                download.waitingForPermission ->
                                    "需要允许“安装未知应用”，已打开系统设置；授权后返回会自动继续。"
                                else -> "下载完成，正在调起系统安装器…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    (download?.error ?: downloadState.error?.takeIf { downloadState.releaseTag == null })
                        ?.let { message ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "更新包处理失败：$message",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    if (checked.asset == null) {
                        Text(
                            "这一版没有找到与当前设备架构匹配的 APK 直链，请到发布页手动选择对应文件。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (BuildConfig.DEBUG) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "当前是开发版。系统安装器可能因签名与正式发布包不同而拒绝覆盖安装，请先备份数据。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (latest != null) {
                    Text(
                        "已是最新版本（${checked.currentVersion}）",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "GitHub 最新：${latest.tag}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { open(latest.url) }) { Text("查看本次 Release") }
                } else {
                    Text(
                        "GitHub 上暂时没有可比较的 Release。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { open(SANYUANSE_GITHUB_RELEASES_URL) }) { Text("打开发布页") }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "更新日志",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val highlights = releaseNotesHighlights(result?.latest?.notes, maxLines = 3)
                .ifEmpty { CURRENT_RELEASE_HIGHLIGHTS }
            highlights.forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        "·",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        line,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private val CURRENT_RELEASE_HIGHLIGHTS = listOf(
    "应用内更新：进度条、SHA-256 校验与自动调起系统安装器",
    "修复首次开启“安装未知应用”重启后下载状态丢失，自动继续安装",
    "作品代号搜索：纯数字同查 JM/Pixiv，Bika 用 24 位十六进制；支持前缀和链接",
    "设置 → 应用与关于：反馈与支持入口、复制诊断信息",
)

private fun formatUpdateBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / kb)
        else -> String.format(Locale.US, "%.2f MB", bytes / (kb * kb))
    }
}

/** A compact 2-4 line digest, never the full changelog. */
internal fun releaseNotesHighlights(notes: String?, maxLines: Int = 3): List<String> {
    if (notes.isNullOrBlank()) return emptyList()
    return notes.lineSequence()
        .map { it.trim() }
        .filter { it.startsWith("- ") || it.startsWith("* ") }
        .map { line ->
            line.removePrefix("- ").removePrefix("* ")
                .replace("**", "")
                .replace("`", "")
                .trim()
        }
        .filter { it.isNotEmpty() }
        .take(maxLines)
        .toList()
}
