package com.linguafloat.feature.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.linguafloat.core.common.model.WordCoordinate
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.InputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

data class PageExtractionResult(
  val fullText: String,
  val words: List<WordCoordinate>,
  val isOcr: Boolean,
  val confidenceLabel: String,
)

class PdfCoordinateExtractor(private val context: Context) {

  @Volatile private var pdfBoxInitialized = false

  private fun ensureInit() {
    if (!pdfBoxInitialized) {
      synchronized(this) {
        if (!pdfBoxInitialized) {
          PDFBoxResourceLoader.init(context.applicationContext)
          pdfBoxInitialized = true
        }
      }
    }
  }

  suspend fun extractPageWords(
    documentId: Long,
    pageIndex: Int,
    openInputStream: () -> InputStream?,
    fallbackBitmapProvider: suspend () -> Bitmap?,
  ): PageExtractionResult = withContext(Dispatchers.IO) {
    ensureInit()
    val nativeWords = runCatching {
      openInputStream()?.use { stream ->
        PDDocument.load(stream).use { doc ->
          if (pageIndex < 0 || pageIndex >= doc.numberOfPages) return@use emptyList<WordCoordinate>()
          val page = doc.getPage(pageIndex)
          val mediaBox = page.cropBox ?: page.mediaBox
          val pageW = mediaBox.width.coerceAtLeast(1f)
          val pageH = mediaBox.height.coerceAtLeast(1f)

          val collected = mutableListOf<WordCoordinate>()
          val textBuilder = StringBuilder()
          var order = 0

          val stripper = object : PDFTextStripper() {
            init {
              startPage = pageIndex + 1
              endPage = pageIndex + 1
              sortByPosition = true
            }

            override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
              if (text.isNullOrEmpty() || textPositions.isNullOrEmpty()) return
              var i = 0
              while (i < textPositions.size) {
                while (i < textPositions.size && textPositions[i].unicode.isBlank()) {
                  textBuilder.append(textPositions[i].unicode)
                  i++
                }
                if (i >= textPositions.size) break
                val startIdx = i
                val wordChars = StringBuilder()
                var minX = Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxX = 0f
                var maxY = 0f

                while (i < textPositions.size && !textPositions[i].unicode.isBlank()) {
                  val tp = textPositions[i]
                  wordChars.append(tp.unicode)
                  val x1 = tp.xDirAdj
                  val x2 = tp.xDirAdj + tp.widthDirAdj
                  val yBottom = tp.yDirAdj
                  val yTop = tp.yDirAdj - tp.heightDir.coerceAtLeast(tp.fontSizeInPt * 0.85f)
                  if (x1 < minX) minX = x1
                  if (x2 > maxX) maxX = x2
                  if (yTop < minY) minY = yTop
                  if (yBottom > maxY) maxY = yBottom
                  i++
                }

                val wordStr = wordChars.toString().trim()
                if (wordStr.isNotEmpty()) {
                  val charStart = textBuilder.length
                  textBuilder.append(wordStr)
                  val charEnd = textBuilder.length
                  textBuilder.append(' ')

                  val nL = (minX / pageW).coerceIn(0f, 1f)
                  val nT = (minY / pageH).coerceIn(0f, 1f)
                  val nR = (maxX / pageW).coerceIn(nL + 0.005f, 1f)
                  val nB = (maxY / pageH).coerceIn(nT + 0.005f, 1f)

                  collected.add(
                    WordCoordinate(
                      id = "${documentId}_${pageIndex}_${order}",
                      documentId = documentId,
                      pageNumber = pageIndex,
                      wordText = wordStr,
                      normLeft = nL,
                      normTop = nT,
                      normRight = nR,
                      normBottom = nB,
                      readingOrder = order++,
                      charStart = charStart,
                      charEnd = charEnd,
                      isOcr = false,
                      confidence = 1.0f,
                    )
                  )
                }
                if (startIdx == i) i++
              }
            }
          }
          stripper.getText(doc)
          collected
        }
      }.orEmpty()
    }.getOrDefault(emptyList())

    if (nativeWords.isNotEmpty()) {
      return@withContext PageExtractionResult(
        fullText = nativeWords.joinToString(" ") { it.wordText },
        words = nativeWords,
        isOcr = false,
        confidenceLabel = "Embedded PDF text (exact coordinates)",
      )
    }

    // Scanned PDF fallback: On-device ML Kit OCR over rendered page bitmap
    val bitmap = fallbackBitmapProvider()
    if (bitmap != null) {
      val ocrWords = runMlKitOcr(documentId, pageIndex, bitmap)
      if (ocrWords.isNotEmpty()) {
        return@withContext PageExtractionResult(
          fullText = ocrWords.joinToString(" ") { it.wordText },
          words = ocrWords,
          isOcr = true,
          confidenceLabel = "On-device OCR (scanned page — medium confidence)",
        )
      }
    }

    PageExtractionResult(
      fullText = "",
      words = emptyList(),
      isOcr = true,
      confidenceLabel = "No selectable text or OCR words detected on this page",
    )
  }

  private suspend fun runMlKitOcr(
    documentId: Long,
    pageIndex: Int,
    bitmap: Bitmap,
  ): List<WordCoordinate> = suspendCancellableCoroutine { cont ->
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val image = InputImage.fromBitmap(bitmap, 0)
    val w = bitmap.width.toFloat().coerceAtLeast(1f)
    val h = bitmap.height.toFloat().coerceAtLeast(1f)

    recognizer.process(image)
      .addOnSuccessListener { visionText ->
        val words = mutableListOf<WordCoordinate>()
        var order = 0
        var cursor = 0
        for (block in visionText.textBlocks) {
          for (line in block.lines) {
            for (element in line.elements) {
              val box = element.boundingBox ?: continue
              val text = element.text.trim()
              if (text.isEmpty()) continue
              val start = cursor
              val end = start + text.length
              cursor = end + 1
              words.add(
                WordCoordinate(
                  id = "${documentId}_${pageIndex}_ocr_${order}",
                  documentId = documentId,
                  pageNumber = pageIndex,
                  wordText = text,
                  normLeft = (box.left / w).coerceIn(0f, 1f),
                  normTop = (box.top / h).coerceIn(0f, 1f),
                  normRight = (box.right / w).coerceIn(0f, 1f),
                  normBottom = (box.bottom / h).coerceIn(0f, 1f),
                  readingOrder = order++,
                  charStart = start,
                  charEnd = end,
                  isOcr = true,
                  confidence = element.confidence,
                )
              )
            }
          }
        }
        cont.resume(words)
      }
      .addOnFailureListener { e ->
        cont.resumeWithException(e)
      }
  }
}
