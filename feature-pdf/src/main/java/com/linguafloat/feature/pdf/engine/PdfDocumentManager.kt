package com.linguafloat.feature.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import com.linguafloat.core.common.model.PdfAnnotation
import com.linguafloat.core.common.model.PdfAnnotationCategory
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PdfDocumentManager(private val context: Context) {

  private val bitmapCache = object : LruCache<String, Bitmap>(16) {}

  fun openInputStream(uriString: String): InputStream? {
    val uri = Uri.parse(uriString)
    return if (uri.scheme == "file") {
      File(uri.path!!).takeIf { it.exists() }?.inputStream()
    } else {
      context.contentResolver.openInputStream(uri)
    }
  }

  fun resolveDisplayName(uri: Uri): String {
    if (uri.scheme == "file") return File(uri.path ?: "document.pdf").name
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) return cursor.getString(idx)
        }
      }
    return uri.lastPathSegment ?: "Imported Document.pdf"
  }

  suspend fun getPageCount(uriString: String): Int = withContext(Dispatchers.IO) {
    runCatching {
      openDescriptor(uriString)?.use { pfd ->
        PdfRenderer(pfd).use { renderer -> renderer.pageCount }
      }
    }.getOrNull() ?: runCatching {
      openInputStream(uriString)?.use { stream ->
        com.tom_roush.pdfbox.pdmodel.PDDocument.load(stream).use { it.numberOfPages }
      }
    }.getOrNull() ?: 0
  }

  suspend fun renderPage(
    uriString: String,
    pageIndex: Int,
    targetWidthPx: Int = 1240,
  ): Bitmap? = withContext(Dispatchers.IO) {
    val cacheKey = "${uriString}#${pageIndex}#${targetWidthPx}"
    bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }

    val bitmap = runCatching {
      openDescriptor(uriString)?.use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@use null
          renderer.openPage(pageIndex).use { page ->
            val scale = targetWidthPx.toFloat() / page.width.coerceAtLeast(1)
            val w = targetWidthPx.coerceAtLeast(300)
            val h = (page.height * scale).toInt().coerceAtLeast(400)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bmp
          }
        }
      }
    }.getOrNull()
    if (bitmap != null) {
      bitmapCache.put(cacheKey, bitmap)
    }
    bitmap
  }

  /**
   * Generates a real, multi-page British English study lesson PDF using PDFBox
   * so embedded text coordinates and rendering work reliably across devices and JVM tests.
   */
  suspend fun ensureSampleLessonPdfUri(): Uri = withContext(Dispatchers.IO) {
    val file = File(context.filesDir, "sample_british_lesson.pdf")
    if (!file.exists()) {
      com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(context.applicationContext)
      com.tom_roush.pdfbox.pdmodel.PDDocument().use { doc ->
        addLessonPagePdfBox(
          doc = doc,
          title = "LinguaFloat AI - British English Lesson 1",
          subtitle = "Everyday UK Vocabulary, Spelling and Pronunciation",
          paragraphs = listOf(
            "Good morning from London! Today we check the university timetable before taking the lift to the third floor library.",
            "Notice how British English uses colour instead of color, flat instead of apartment, and pavement instead of sidewalk.",
            "Please queue politely at the chemist to collect your prescription, and remember that the letter t in listen is silent.",
            "Practice tip: read this paragraph aloud carefully, paying attention to water, schedule, autumn, and biscuit.",
          ),
        )
        addLessonPagePdfBox(
          doc = doc,
          title = "Lesson 2 - Medical and Academic Contexts",
          subtitle = "Clear Communication for Arabic Learners",
          paragraphs = listOf(
            "An early diagnosis helps the doctor evaluate every symptom and reduce joint inflammation.",
            "Inside the operating theatre, comprehensive methodology and strong evidence support the medical hypothesis.",
            "Furthermore, regular walking supports cardiovascular health. Nevertheless, a persistent cough requires thorough analysis.",
          ),
        )
        doc.save(file)
      }
    }
    Uri.fromFile(file)
  }

  private fun addLessonPagePdfBox(
    doc: com.tom_roush.pdfbox.pdmodel.PDDocument,
    title: String,
    subtitle: String,
    paragraphs: List<String>,
  ) {
    val page = com.tom_roush.pdfbox.pdmodel.PDPage(com.tom_roush.pdfbox.pdmodel.common.PDRectangle.A4)
    doc.addPage(page)
    val fontBold = com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA_BOLD
    val fontRegular = com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA
    com.tom_roush.pdfbox.pdmodel.PDPageContentStream(doc, page).use { cs ->
      var y = 760f
      cs.beginText()
      cs.setFont(fontBold, 18f)
      cs.newLineAtOffset(48f, y)
      cs.showText(title)
      cs.endText()

      y -= 26f
      cs.beginText()
      cs.setFont(fontRegular, 12f)
      cs.newLineAtOffset(48f, y)
      cs.showText(subtitle)
      cs.endText()

      y -= 38f
      for (para in paragraphs) {
        val words = para.split(" ")
        var line = StringBuilder()
        for (w in words) {
          val candidate = if (line.isEmpty()) w else "$line $w"
          if (candidate.length > 68) {
            cs.beginText()
            cs.setFont(fontRegular, 12f)
            cs.newLineAtOffset(48f, y)
            cs.showText(line.toString())
            cs.endText()
            y -= 20f
            line = StringBuilder(w)
          } else {
            line = StringBuilder(candidate)
          }
        }
        if (line.isNotEmpty()) {
          cs.beginText()
          cs.setFont(fontRegular, 12f)
          cs.newLineAtOffset(48f, y)
          cs.showText(line.toString())
          cs.endText()
          y -= 32f
        }
      }
    }
  }

  /**
   * Exports a non-destructive Review Copy PDF with word-level color highlights + summary page.
   */
  suspend fun exportAnnotatedReviewPdf(
    sourceUriString: String,
    outputUri: Uri,
    annotations: List<PdfAnnotation>,
  ): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val pageCount = getPageCount(sourceUriString)
      val outDoc = PdfDocument()
      val byPage = annotations.groupBy { it.pageNumber }

      for (p in 0 until pageCount) {
        val bmp = renderPage(sourceUriString, p, 1190) ?: continue
        val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, p + 1).create()
        val page = outDoc.startPage(info)
        val canvas = page.canvas
        canvas.drawBitmap(bmp, 0f, 0f, null)

        val pageAnnots = byPage[p].orEmpty()
        for (ann in pageAnnots) {
          val paint = Paint().apply {
            style = Paint.Style.FILL
            color = when (ann.category) {
              PdfAnnotationCategory.ERROR_RED -> Color.argb(85, 211, 47, 47)
              PdfAnnotationCategory.REVIEW_ORANGE -> Color.argb(85, 239, 108, 0)
              PdfAnnotationCategory.CORRECTED_GREEN -> Color.argb(85, 46, 125, 50)
              PdfAnnotationCategory.VOCAB_BLUE -> Color.argb(85, 21, 101, 192)
            }
          }
          val rect = RectF(
            ann.normLeft * bmp.width,
            ann.normTop * bmp.height,
            ann.normRight * bmp.width,
            ann.normBottom * bmp.height,
          )
          canvas.drawRoundRect(rect, 6f, 6f, paint)
        }
        outDoc.finishPage(page)
      }

      // Summary review sheet
      val summaryInfo = PdfDocument.PageInfo.Builder(595, 842, pageCount + 1).create()
      val summaryPage = outDoc.startPage(summaryInfo)
      val c = summaryPage.canvas
      c.drawColor(Color.WHITE)
      val titlePaint = Paint().apply {
        color = Color.rgb(11, 83, 77)
        textSize = 20f
        isFakeBoldText = true
      }
      val bodyPaint = Paint().apply {
        color = Color.DKGRAY
        textSize = 12f
      }
      c.drawText("LinguaFloat AI — Annotated Review Summary", 40f, 56f, titlePaint)
      var y = 96f
      for (ann in annotations.take(28)) {
        val line = "P.${ann.pageNumber + 1} [${ann.category.name}] ${ann.wordText} ${ann.ipa} ${ann.note.take(45)}"
        c.drawText(line, 40f, y, bodyPaint)
        y += 24f
      }
      outDoc.finishPage(summaryPage)

      context.contentResolver.openOutputStream(outputUri)?.use { out ->
        outDoc.writeTo(out)
      } ?: error("Unable to open destination file.")
      outDoc.close()
    }
  }

  private fun drawLessonPage(
    canvas: Canvas,
    title: String,
    subtitle: String,
    paragraphs: List<String>,
  ) {
    canvas.drawColor(Color.WHITE)
    val headerPaint = Paint().apply {
      color = Color.rgb(11, 83, 77)
      textSize = 22f
      isFakeBoldText = true
      isAntiAlias = true
    }
    val subPaint = Paint().apply {
      color = Color.rgb(181, 124, 20)
      textSize = 14f
      isAntiAlias = true
    }
    val textPaint = Paint().apply {
      color = Color.rgb(24, 34, 32)
      textSize = 14f
      isAntiAlias = true
    }
    canvas.drawText(title, 48f, 68f, headerPaint)
    canvas.drawText(subtitle, 48f, 96f, subPaint)

    var y = 146f
    for (para in paragraphs) {
      val words = para.split(" ")
      var line = StringBuilder()
      for (w in words) {
        val test = if (line.isEmpty()) w else "${line} $w"
        if (textPaint.measureText(test) > 498f) {
          canvas.drawText(line.toString(), 48f, y, textPaint)
          y += 24f
          line = StringBuilder(w)
        } else {
          line = StringBuilder(test)
        }
      }
      if (line.isNotEmpty()) {
        canvas.drawText(line.toString(), 48f, y, textPaint)
        y += 38f
      }
    }
  }

  private fun openDescriptor(uriString: String): ParcelFileDescriptor? {
    val uri = Uri.parse(uriString)
    return if (uri.scheme == "file") {
      ParcelFileDescriptor.open(File(uri.path!!), ParcelFileDescriptor.MODE_READ_ONLY)
    } else {
      context.contentResolver.openFileDescriptor(uri, "r")
    }
  }
}
