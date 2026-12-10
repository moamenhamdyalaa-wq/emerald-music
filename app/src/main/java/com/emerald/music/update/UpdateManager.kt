package com.emerald.music.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app updates, same idea as the series app: ask GitHub for the newest release,
 * compare it with the installed version, then download and hand the APK to the
 * system installer without leaving the app.
 */
object UpdateManager {

    private const val OWNER_REPO = "moamenhamdyalaa-wq/emerald-music"
    private const val LATEST_API = "https://api.github.com/repos/$OWNER_REPO/releases/latest"

    data class Release(
        val version: String,
        val tag: String,
        val notes: String,
        val downloadUrl: String,
        val sizeBytes: Long
    )

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data class Available(val release: Release) : State
        data class Downloading(val percent: Int) : State
        data class ReadyToInstall(val file: File) : State
        data class Failed(val message: String) : State
        data object UpToDate : State
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state

    fun reset() {
        _state.value = State.Idle
    }

    /** Returns the newest release when it is newer than [currentVersion], otherwise null. */
    suspend fun check(currentVersion: String): Release? = withContext(Dispatchers.IO) {
        _state.value = State.Checking
        try {
            val conn = (URL(LATEST_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "EmeraldMusic")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val code = conn.responseCode
            conn.disconnect()
            if (code != 200) {
                _state.value = State.Failed("HTTP $code")
                return@withContext null
            }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "")
            val version = tag.removePrefix("v").trim()
            val notes = json.optString("body", "")
            val assets = json.optJSONArray("assets")
            var url = ""
            var size = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk")) {
                        url = a.optString("browser_download_url", "")
                        size = a.optLong("size", 0L)
                        break
                    }
                }
            }
            if (version.isEmpty() || url.isEmpty()) {
                _state.value = State.Failed("no apk in release")
                return@withContext null
            }
            val release = Release(version, tag, notes, url, size)
            if (isNewer(version, currentVersion)) {
                _state.value = State.Available(release)
                release
            } else {
                _state.value = State.UpToDate
                null
            }
        } catch (t: Throwable) {
            _state.value = State.Failed(t.message ?: "network error")
            null
        }
    }

    suspend fun download(context: Context, release: Release): File? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val out = File(dir, "EmeraldMusic-${release.version}.apk")
            if (out.exists() && out.length() > 0L && (release.sizeBytes == 0L || out.length() == release.sizeBytes)) {
                _state.value = State.ReadyToInstall(out)
                return@withContext out
            }
            val conn = (URL(release.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 30000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "EmeraldMusic")
            }
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.sizeBytes
            conn.inputStream.use { input ->
                out.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    var written = 0L
                    var lastPercent = -1
                    while (input.read(buffer).also { read = it } > 0) {
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0) {
                            val percent = ((written * 100) / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                _state.value = State.Downloading(percent)
                            }
                        }
                    }
                }
            }
            conn.disconnect()
            _state.value = State.ReadyToInstall(out)
            out
        } catch (t: Throwable) {
            _state.value = State.Failed(t.message ?: "download failed")
            null
        }
    }

    /** Opens the system installer for a downloaded APK. */
    fun install(context: Context, file: File) {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                .setData(Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settings)
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun isNewer(candidate: String, current: String): Boolean {
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun parts(v: String): List<Int> =
        v.split(".", "-", "+").mapNotNull { it.toIntOrNull() }
}
