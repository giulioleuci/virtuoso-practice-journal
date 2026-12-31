package com.virtuoso.practicejournal.core.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

/** Where the pages of a score come from: `photograph` takes one with the camera app, `choose` opens photos and PDFs. */
class Pages(val photograph: () -> Unit, val choose: () -> Unit, val loading: Boolean)
/** Passes on the pages as JPEG, at most `most` of a file; one that cannot be read is told as `invalid`. */
@Composable
fun rememberPages(most: Int, invalid: String, onPages: (List<ByteArray>) -> Unit): Pages {
    val context = LocalContext.current; val feedback = LocalFeedback.current; val scope = rememberCoroutineScope(); val pass by rememberUpdatedState(onPages); var loading by remember { mutableStateOf(false) }
    val photo = remember { context.exports.resolve("page.jpg") }; fun uri() = FileProvider.getUriForFile(context, "${context.packageName}.files", photo.apply { parentFile!!.mkdirs() })
    fun open(files: List<Uri>) { if (files.isNotEmpty()) scope.launch {
        loading = true; val pages = try { withContext(Dispatchers.IO) { runCatching { files.flatMap { context.pagesOf(it, most) } } } } finally { loading = false; photo.delete() }
        // Without memory for it, it is one more file that cannot be read.
        feedback.attempt(invalid) { pass(pages.getOrElse { throw IOException(it) }) }
    } }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken -> if (taken) open(listOf(uri())) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments(), ::open)
    return Pages({ feedback.attempt { camera.launch(uri()) } }, { feedback.attempt { files.launch(arrayOf("image/*", "application/pdf")) } }, loading)
}
/** The longest side of a page as it is sent: staves stay readable, and every provider takes it. */
private const val SIDE = 1800
/** The pages of a PDF, or the one page of a photo, upright and without what a photo tells of itself (place, day, phone). */
internal fun Context.pagesOf(file: Uri, most: Int): List<ByteArray> {
    fun Bitmap.jpeg() = ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.JPEG, 75, it) }.toByteArray().also { recycle() }
    if (contentResolver.getType(file) == "application/pdf") return PdfRenderer(contentResolver.openFileDescriptor(file, "r")!!).use { pdf -> List(minOf(pdf.pageCount, most)) { i -> pdf.openPage(i).use { page ->
        val scale = SIDE.toFloat() / maxOf(page.width, page.height); val paper = createBitmap((page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1)).apply { eraseColor(Color.WHITE) }
        page.render(paper, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); paper.jpeg()
    } } }
    fun sample(width: Int, height: Int) = (maxOf(width, height) / SIDE).coerceAtLeast(1).takeHighestOneBit()
    val photo = if (Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, file)) { to, info, _ -> to.allocator = ImageDecoder.ALLOCATOR_SOFTWARE; to.setTargetSampleSize(sample(info.size.width, info.size.height)) }
    // shortcut: on Android 8 a photo taken with the phone on its side stays so; androidx.exifinterface when someone there needs it.
    else { val bytes = contentResolver.openInputStream(file)!!.use { it.readBytes() }; val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(bytes, 0, bytes.size, size)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample(size.outWidth, size.outHeight) }) ?: throw IOException("not an image") }
    val scale = minOf(1f, SIDE.toFloat() / maxOf(photo.width, photo.height)); return listOf(photo.scale((photo.width * scale).toInt().coerceAtLeast(1), (photo.height * scale).toInt().coerceAtLeast(1)).jpeg())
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
