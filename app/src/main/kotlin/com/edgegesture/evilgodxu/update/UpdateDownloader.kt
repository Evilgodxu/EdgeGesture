package com.edgegesture.evilgodxu.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.log.CrashLogManager
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// APK 下载与安装：复用已校验的同版本安装包，下载到独立临时文件后校验 SHA-256 再拉起系统安装界面
class UpdateDownloader(
    private val context: Context,
) {

    /**
     * 下载 APK 并引导安装
     *
     * @param onProgress 进度回调，-1f 表示失败
     * @return true 表示已启动安装界面
     */
    suspend fun downloadAndInstall(
        updateInfo: UpdateInfo,
        onProgress: (Float) -> Unit = {},
    ): Boolean {
        val fileName = apkFileName(updateInfo.latestVersion)
        val outDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val finalFile = File(outDir, fileName)

        // 下载、轮询、文件操作全部在 IO 线程执行，避免 DownloadManager IPC 阻塞主线程
        return withContext(Dispatchers.IO) {
            // 复用上次已下载但未安装的同一版本安装包，避免重复下载
            if (finalFile.exists()) {
                if (verifyApkHash(finalFile, updateInfo.sha256)) {
                    onProgress(1f)
                    installApk(finalFile)
                    return@withContext true
                }
                finalFile.delete()
            }

            val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            // 进程被杀后旧下载可能仍在写同一目录：先取消本应用的残留任务并清掉旧更新包，
            // 避免与新任务并发写同一目标文件
            cancelStaleDownloads(downloadManager, updateInfo.downloadUrl, outDir)
            pruneUpdateApks(outDir, keepName = null)

            // 每次尝试写入独立临时文件，杜绝断点续传半截文件与进度口径错位
            val downloadFile = File(
                outDir,
                "EdgeGesture_${updateInfo.latestVersion}_${System.currentTimeMillis()}.apk",
            )
            val request = DownloadManager.Request(requireHttps(updateInfo.downloadUrl).toUri())
                .setTitle(context.getString(R.string.update_notification_title))
                .setDescription(context.getString(R.string.update_notification_downloading, updateInfo.latestVersion))
                .setDestinationUri(Uri.fromFile(downloadFile))
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadId = downloadManager.enqueue(request)
            try {
                var lastProgressBytes = -1L
                var stallCount = 0

                // 轮询下载进度
                while (true) {
                    val (status, done, total) = queryProgress(downloadManager, downloadId) ?: break

                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            // 完整性校验：与 GitHub 提供的 SHA-256 比对，不符或不可校验一律拒绝安装
                            if (!verifyApkHash(downloadFile, updateInfo.sha256)) {
                                downloadFile.delete()
                                onProgress(-1f)
                                return@withContext false
                            }
                            onProgress(1f)
                            val installFile = promoteDownloadedPackage(downloadFile, finalFile)
                            installApk(installFile)
                            return@withContext true
                        }

                        DownloadManager.STATUS_FAILED -> {
                            downloadFile.delete()
                            onProgress(-1f)
                            return@withContext false
                        }

                        else -> {
                            if (total > 0) {
                                onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                            }

                            // 进度停滞超过阈值判定失败，避免无限等待
                            if (done == lastProgressBytes) {
                                stallCount++
                                if (stallCount >= STALL_POLLS) {
                                    downloadManager.remove(downloadId)
                                    downloadFile.delete()
                                    onProgress(-1f)
                                    return@withContext false
                                }
                            } else {
                                lastProgressBytes = done
                                stallCount = 0
                            }
                            delay(POLL_INTERVAL_MS)
                        }
                    }
                }
            } catch (e: CancellationException) {
                downloadManager.remove(downloadId)
                throw e
            } finally {
                if (downloadFile.exists()) downloadFile.delete()
            }
            onProgress(-1f)
            false
        }
    }

    private fun apkFileName(version: String): String = "EdgeGesture_$version.apk"

    // 只停本应用发起的更新下载：同下载地址或目标落在应用专属下载目录
    private fun cancelStaleDownloads(dm: DownloadManager, url: String, dir: File) {
        val dirUri = Uri.fromFile(dir).toString().trimEnd('/') + '/'
        try {
            val staleIds = mutableListOf<Long>()
            dm.query(DownloadManager.Query()).use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
                val uriCol = cursor.getColumnIndex(DownloadManager.COLUMN_URI)
                val localCol = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                while (cursor.moveToNext()) {
                    val uri = if (uriCol >= 0) cursor.getString(uriCol) else null
                    val local = if (localCol >= 0) cursor.getString(localCol) else null
                    if (uri == url || local?.startsWith(dirUri) == true) {
                        staleIds += cursor.getLong(idCol)
                    }
                }
            }
            staleIds.forEach { dm.remove(it) }
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "清理旧下载任务失败", e)
        }
    }

    // 只清理更新器自身命名（EdgeGesture_ 前缀）的 APK，不动用户其它下载文件
    private fun pruneUpdateApks(dir: File, keepName: String?) {
        dir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("EdgeGesture_") && it.extension.equals("apk", ignoreCase = true) }
            ?.filterNot { it.name == keepName }
            ?.forEach { it.delete() }
    }

    // 校验通过后归正为固定文件名，便于下次直接复用；改名失败直接用临时文件安装
    private fun promoteDownloadedPackage(downloadFile: File, finalFile: File): File {
        finalFile.delete()
        return if (downloadFile.renameTo(finalFile)) finalFile else downloadFile
    }

    private fun queryProgress(
        downloadManager: DownloadManager,
        downloadId: Long,
    ): Triple<Int, Long, Long>? {
        return downloadManager.query(DownloadManager.Query().setFilterById(downloadId)).use { cursor ->
            if (!cursor.moveToFirst()) return null
            Triple(
                cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
                cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
            )
        }
    }

    // 通过 FileProvider 打开系统安装界面
    private fun installApk(apkFile: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }

    // 校验已下载 APK 的 SHA-256：期望哈希缺失视为不可校验，与不符一律判失败
    private fun verifyApkHash(file: File, expected: String): Boolean {
        if (expected.isBlank()) {
            CrashLogManager.logException(TAG, "APK 缺少期望哈希，拒绝安装: ${file.name}")
            return false
        }
        val actual = runCatching { sha256Hex(file) }.getOrElse { e ->
            CrashLogManager.logException(TAG, "计算 APK 哈希失败: ${file.name}", e)
            return false
        }
        if (!actual.equals(expected, ignoreCase = true)) {
            CrashLogManager.logException(TAG, "APK 哈希不匹配（期望 $expected，实际 $actual），拒绝安装")
            return false
        }
        return true
    }

    // 流式计算文件 SHA-256（小写十六进制），避免整包读入内存
    private fun sha256Hex(file: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    // 仅允许 HTTPS 下载地址，防止下载降级到明文传输
    private fun requireHttps(url: String): String {
        if (!url.startsWith("https://")) {
            throw IllegalArgumentException("不安全的下载地址: $url")
        }
        return url
    }

    private companion object {
        const val TAG = "UpdateDownloader"

        const val POLL_INTERVAL_MS = 500L

        // 30 次无进度 * 500ms = 15 秒
        const val STALL_POLLS = 30
    }
}
