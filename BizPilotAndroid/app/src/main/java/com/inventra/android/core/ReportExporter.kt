package com.inventra.android.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class GeneratedReportData(
    val id: String,
    val title: String,
    val periodLabel: String,
    val storeName: String,
    val totals: List<Pair<String, String>>,
    val columns: List<String>,
    val rows: List<List<String>>,
    val disclaimer: String? = null
)

object ReportExporter {

    fun exportCsv(context: Context, report: GeneratedReportData): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "inventra_${report.id}_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.appendLine("# Inventra - ${report.title}")
        sb.appendLine("# Store: ${report.storeName} | Period: ${report.periodLabel} | Currency: ZMW")
        report.totals.forEach { (k, v) -> sb.appendLine("# $k: $v") }
        if (report.columns.isNotEmpty()) {
            sb.appendLine(report.columns.joinToString(",") { escapeCsv(it) })
            report.rows.forEach { row ->
                sb.appendLine(row.joinToString(",") { escapeCsv(it) })
            }
        }
        file.writeText(sb.toString())
        return file
    }

    fun exportPdf(context: Context, report: GeneratedReportData): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "inventra_${report.id}_${System.currentTimeMillis()}.pdf")
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#0D9488")
            textSize = 12f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var y = 48f
        canvas.drawText("INVENTRA · ${report.title}", 36f, y, titlePaint)
        y += 18f
        canvas.drawText("Store: ${report.storeName}   |   Period: ${report.periodLabel}   |   Currency: ZMW", 36f, y, subtitlePaint)
        y += 14f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 22f

        canvas.drawText("Summary", 36f, y, headerPaint)
        y += 16f
        report.totals.forEach { (label, value) ->
            canvas.drawText("$label: $value", 36f, y, bodyPaint)
            y += 14f
        }

        y += 10f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 20f

        if (report.columns.isNotEmpty()) {
            val colWidth = (520f / report.columns.size.coerceAtLeast(1))
            report.columns.forEachIndexed { idx, col ->
                canvas.drawText(col.take(18), 36f + idx * colWidth, y, headerPaint)
            }
            y += 16f
            report.rows.take(36).forEach { row ->
                row.forEachIndexed { idx, cell ->
                    canvas.drawText(cell.take(20), 36f + idx * colWidth, y, bodyPaint)
                }
                y += 14f
            }
        }

        report.disclaimer?.let {
            y += 14f
            canvas.drawText(it, 36f, y.coerceAtMost(810f), subtitlePaint)
        }

        document.finishPage(page)
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
        return file
    }

    fun shareReportFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Inventra Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
