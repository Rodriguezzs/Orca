package com.junkfood.seal.ui.page.downloadv2

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.util.UUID
import com.junkfood.seal.R

/** Queue only the published direct audio asset with the Android background downloader. */
internal object OrcaAuthorizedDownload {
    @Suppress("DEPRECATION")
    fun enqueue(context: Context, result: OpenAudioResult, file: OrcaDirectFile): Long {
        require(OrcaAuthorizedFile.plan(result) == file)
        val name = OrcaAuthorizedFile.fileName(result.title, file.extension, UUID.randomUUID().toString().take(8))
        val request = DownloadManager.Request(Uri.parse(file.url))
            .setTitle(result.title.take(120))
            .setDescription(context.getString(R.string.orca_direct_notification, result.license.uppercase()))
            .setMimeType(file.mime)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_MUSIC, "Orca/$name")
        request.allowScanningByMediaScanner()
        return requireNotNull(context.getSystemService(DownloadManager::class.java)).enqueue(request)
    }
}
