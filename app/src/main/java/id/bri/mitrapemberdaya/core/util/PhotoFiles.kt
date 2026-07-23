package id.bri.mitrapemberdaya.core.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Utilitas foto kunjungan: simpan ke filesDir/photos, path masuk Room (docs/02 §1). */
object PhotoFiles {

    private fun photoDir(context: Context): File =
        File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }

    /** Buat file foto baru + content Uri (FileProvider) untuk TakePicture. */
    fun createPhoto(context: Context): Pair<File, Uri> {
        val file = File(photoDir(context), "visit_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return file to uri
    }
}
