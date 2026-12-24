package com.virtuoso.practicejournal.core.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.launch

/** Files on their way to another app: only for the one they were shared with to read, so emptied at every start. */
val Context.exports get() = cacheDir.resolve("exports")

/** Hands the file `name`, once written, to another app (files, mail, a cloud drive). */
fun Context.share(name: String, type: String, write: (File) -> Unit) {
    val file = exports.apply { mkdirs() }.resolve(name).also(write); val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
    val send = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(send.apply { clipData = ClipData.newRawUri(name, uri) }, name))
}
fun Context.share(name: String, text: String) = share(name, if (name.endsWith(".csv")) "text/csv" else "application/json") { it.writeText(text) }
/** Shares a PDF of A4 pages: `title` and `lines`, then `picture` over the whole width, cut where a page ends. */
suspend fun Context.sharePicture(name: String, title: String, lines: List<String>, picture: GraphicsLayer, slice: GraphicsLayer, density: Density) {
    val pdf = PdfDocument(); val w = 595; val h = 842; val edge = 34f; val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF39301F.toInt() }
    val scale = (w - 2 * edge) / picture.size.width
    try {
        var from = 0; var number = 1
        while (from < picture.size.height) {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, number).create()); var y = edge
            if (number == 1) { y += 22; page.canvas.drawText(title, edge, y, ink.apply { textSize = 22f; typeface = Typeface.SERIF }); y += 6; ink.apply { textSize = 11f; typeface = Typeface.SANS_SERIF }; lines.forEach { y += 15; page.canvas.drawText(it, edge, y, ink) }; y += 12 }
            val height = minOf(((h - edge - y) / scale).toInt(), picture.size.height - from)
            val top = -from.toFloat(); slice.record(density, LayoutDirection.Ltr, IntSize(picture.size.width, height)) { translate(top = top) { drawLayer(picture) } }
            val bitmap = slice.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false); page.canvas.drawBitmap(bitmap, null, RectF(edge, y, w - edge, y + height * scale), Paint(Paint.FILTER_BITMAP_FLAG)); pdf.finishPage(page); from += height; number += 1
        }
        share(name, "application/pdf") { file -> file.outputStream().use(pdf::writeTo) }
    } finally { pdf.close() }
}

/** Asks for a file and passes on its text; what `onText` throws is told as `invalid`. */
@Composable
fun rememberPicker(invalid: String, onText: (String) -> Unit): () -> Unit {
    val context = LocalContext.current; val feedback = LocalFeedback.current; val read by rememberUpdatedState(onText)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) feedback.attempt(invalid) { try { read(context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }) } catch (e: OutOfMemoryError) { throw IOException(e) } }
    }
    // Android's file providers often report .json as a generic type; the text itself is checked by the caller.
    return { feedback.attempt { launcher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) } }
}
