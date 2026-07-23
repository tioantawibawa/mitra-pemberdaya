package id.bri.mitrapemberdaya.feature.debtor

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

/**
 * Thumbnail foto kunjungan dari file lokal (downsampled). Tanpa library eksternal.
 * Gagal decode → tidak menampilkan apa-apa (tidak crash).
 */
@Composable
fun VisitPhotoThumbnail(
    path: String,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(path) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Foto kunjungan",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp)),
        )
    }
}
