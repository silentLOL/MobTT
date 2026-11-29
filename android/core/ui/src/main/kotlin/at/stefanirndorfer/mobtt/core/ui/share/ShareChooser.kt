package at.stefanirndorfer.mobtt.core.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Opens the system share sheet: [withImage] (a short caption) next to [image], or [textOnly] (everything as text) when
 * there is no image or it cannot be saved.
 */
suspend fun Context.shareViaChooser(textOnly: ShareContent, withImage: ShareContent, image: ImageBitmap?, chooserTitle: String) {
    val imageUri = image?.let {
        try {
            saveShareImage(it)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.withTag("Share").e(e) { "Could not save the share image; sharing text only" }
            null
        }
    }
    val content = if (imageUri != null) {
        withImage
    } else {
        textOnly
    }
    val send = Intent(Intent.ACTION_SEND)
        .putExtra(Intent.EXTRA_SUBJECT, content.subject)
        .putExtra(Intent.EXTRA_TEXT, content.text)
    if (imageUri == null) {
        send.setType("text/plain")
    } else {
        send.setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, imageUri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, imageUri)
    }
    startActivity(Intent.createChooser(send, chooserTitle))
}

/** One file, replaced by every share, in the cache folder the share FileProvider serves. */
private suspend fun Context.saveShareImage(image: ImageBitmap): Uri = withContext(Dispatchers.IO) {
    val file = File(File(cacheDir, "share").apply { mkdirs() }, "share.png")
    file.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    FileProvider.getUriForFile(this@saveShareImage, "$packageName.share", file)
}
