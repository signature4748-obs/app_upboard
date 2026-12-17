package com.example.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class ModelPaperPdfRepository(private val context: Context) {

    private val cacheDir = File(context.cacheDir, "upmsp_model_papers").apply { mkdirs() }

    suspend fun downloadAndCachePdf(paperKey: String, pdfUrl: String): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val targetFile = File(cacheDir, "$paperKey.pdf")
                if (targetFile.exists() && targetFile.length() > 4096L) {
                    return@withContext Result.success(targetFile)
                }

                val url = URL(pdfUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    requestMethod = "GET"
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36"
                    )
                    instanceFollowRedirects = true
                }

                val status = conn.responseCode
                if (status !in 200..299) {
                    conn.disconnect()
                    return@withContext Result.failure(
                        IllegalStateException("UPMSP server returned HTTP $status")
                    )
                }

                val tmpFile = File(cacheDir, "$paperKey.pdf.tmp")
                conn.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(8192)
                        var bytes = input.read(buffer)
                        while (bytes >= 0) {
                            output.write(buffer, 0, bytes)
                            bytes = input.read(buffer)
                        }
                    }
                }
                conn.disconnect()

                if (tmpFile.length() < 1024L) {
                    tmpFile.delete()
                    return@withContext Result.failure(IllegalStateException("Downloaded PDF was empty or invalid."))
                }
                if (targetFile.exists()) targetFile.delete()
                tmpFile.renameTo(targetFile)
                Result.success(targetFile)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun renderPdfPages(file: File, scale: Float = 1.6f): Result<List<Bitmap>> =
        withContext(Dispatchers.IO) {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                val pageCount = renderer.pageCount.coerceAtMost(24)
                val pages = buildList {
                    for (i in 0 until pageCount) {
                        renderer.openPage(i).use { page ->
                            val w = (page.width * scale).toInt().coerceIn(600, 1800)
                            val h = (page.height * scale).toInt().coerceIn(800, 2600)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            add(bmp)
                        }
                    }
                }
                Result.success(pages)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { renderer?.close() } catch (_: Exception) {}
                try { pfd?.close() } catch (_: Exception) {}
            }
        }
}
