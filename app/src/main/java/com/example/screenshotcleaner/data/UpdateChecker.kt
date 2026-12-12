package com.example.screenshotcleaner.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.screenshotcleaner.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Тихая проверка обновлений.
 *
 * Ожидаемый JSON на сервере:
 * {
 *   "versionCode": 6,
 *   "versionName": "1.5",
 *   "apkUrl": "https://example.com/ScreenshotCleaner-1.5.apk"
 * }
 *
 * Замените UPDATE_CHECK_URL на свой адрес.
 */
object UpdateChecker {

    private const val UPDATE_CHECK_URL =
        "https://raw.githubusercontent.com/Xteroden/my-apps-updates/main/screenshotcleaner-update.json"

    data class UpdateInfo(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
    )

    sealed class CheckResult {
        data class Available(val info: UpdateInfo) : CheckResult()
        object UpToDate : CheckResult()
        data class Error(val message: String) : CheckResult()
    }

    suspend fun check(): CheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(UPDATE_CHECK_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                instanceFollowRedirects = true
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext CheckResult.Error("HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val remoteCode = json.getInt("versionCode")
            val remoteName = json.optString("versionName", remoteCode.toString())
            val apkUrl = json.getString("apkUrl")

            if (remoteCode > BuildConfig.VERSION_CODE) {
                CheckResult.Available(UpdateInfo(remoteCode, remoteName, apkUrl))
            } else {
                CheckResult.UpToDate
            }
        } catch (e: Exception) {
            CheckResult.Error(e.message ?: "unknown")
        }
    }

    /**
     * Скачивает APK во внутренний кэш и возвращает File.
     * onProgress: 0f..1f
     */
    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val dest = File(context.cacheDir, "update.apk")
        if (dest.exists()) dest.delete()

        val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 60_000
            requestMethod = "GET"
            instanceFollowRedirects = true
        }
        val total = conn.contentLengthLong.coerceAtLeast(0)
        var downloaded = 0L

        conn.inputStream.use { input ->
            FileOutputStream(dest).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (total > 0) {
                        onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        }
        conn.disconnect()
        onProgress(1f)
        dest
    }

    /** Открывает системный экран установки APK. */
    fun installApk(context: Context, apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                // already using FileProvider
            }
        }
        context.startActivity(intent)
    }
}
