package com.wordpress.swiateklukasz.gk2.feature.history.export

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.wordpress.swiateklukasz.gk2.core.data.model.Calculation
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.feature.calc.ReportRow
import com.wordpress.swiateklukasz.gk2.feature.calc.ReportSection
import com.wordpress.swiateklukasz.gk2.feature.calc.describeOutput
import com.wordpress.swiateklukasz.gk2.feature.calc.help.calculatorType
import com.wordpress.swiateklukasz.gk2.feature.calc.help.help
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.SketchPainter
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.buildSketch
import com.wordpress.swiateklukasz.gk2.feature.history.describeInput
import com.wordpress.swiateklukasz.gk2.ui.displayName
import com.wordpress.swiateklukasz.gk2.ui.formatDateTime
import java.io.ByteArrayOutputStream

/** Formaty eksportu wyników obliczeń. */
enum class ResultExportFormat(val extension: String, val mimeType: String, val label: String) {
    CSV("csv", "text/csv", "CSV — tabela: obliczenie, sekcja, pozycja, wartość (Excel)"),
    PDF("pdf", "application/pdf", "PDF — raport z danymi, wynikami i szkicami"),
}

/** Nagłówek raportu: projekt i ustawienia, w jakich sformatowano wartości. */
data class ReportContext(
    val projectName: String,
    val coordinateSystem: String,
    val unit: AngleUnit,
    val precision: Int,
    val generatedAt: Long,
)

/** Dane wejściowe i wyniki obliczenia jako sekcje raportu. */
fun calculationSections(calculation: Calculation, unit: AngleUnit, precision: Int): List<ReportSection> =
    listOf(ReportSection("Dane", describeInput(calculation.input, unit, precision).map { (l, v) -> ReportRow(l, v) })) +
        describeOutput(calculation.output, unit, precision).filter { it.rows.isNotEmpty() }

/**
 * CSV z wynikami: średniki, kolumny „obliczenie;data;sekcja;pozycja;wartość”.
 * Same liczby dostają przecinek dziesiętny (polski Excel), wartości z jednostką zostają tekstem.
 */
object ResultCsv {
    private val plainNumber = Regex("-?\\d+(\\.\\d+)?")

    fun build(context: ReportContext, calculations: List<Calculation>): String = buildString {
        append("obliczenie;data;sekcja;pozycja;wartość\n")
        calculations.forEach { calc ->
            val date = formatDateTime(calc.createdAt)
            calculationSections(calc, context.unit, context.precision).forEach { section ->
                var group = ""
                section.rows.forEach { row ->
                    if (row.heading) {
                        group = row.label
                        return@forEach
                    }
                    val label = if (group.isEmpty()) row.label else "$group: ${row.label}"
                    val value = if (plainNumber.matches(row.value)) row.value.replace('.', ',') else row.value
                    listOf(calc.title, date, section.title, label, value).joinTo(this, ";") { field(it) }
                    append('\n')
                }
            }
        }
    }

    private fun field(text: String): String {
        val clean = text.replace('\n', ' ')
        return if (clean.any { it == ';' || it == '"' }) "\"" + clean.replace("\"", "\"\"") + "\"" else clean
    }
}

/** Raport PDF (A4): dla każdego obliczenia opis metody, dane, wyniki i szkic. */
object ResultPdf {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 42f
    private const val CONTENT_W = PAGE_W - 2 * MARGIN
    private const val SKETCH_H = 300f

    fun build(context: ReportContext, calculations: List<Calculation>): ByteArray {
        val doc = PdfDocument()
        val writer = Writer(doc, context)
        writer.title("Raport obliczeń — ${context.projectName}")
        writer.small(
            "${context.coordinateSystem} · kąty: ${context.unit.displayName} · wygenerowano ${formatDateTime(context.generatedAt)} · " +
                "obliczeń: ${calculations.size}",
        )
        writer.gap(10f)
        calculations.forEachIndexed { index, calc ->
            if (index > 0) writer.gap(14f)
            writer.ensure(80f)
            writer.heading(calc.title)
            writer.small(formatDateTime(calc.createdAt) + " · " + calc.input.calculatorType().title)
            writer.paragraph(calc.input.calculatorType().help().summary)
            calculationSections(calc, context.unit, context.precision).forEach { section ->
                writer.ensure(40f)
                writer.section(section.title)
                section.rows.forEach { row -> if (row.heading) writer.subheading(row.label) else writer.row(row.label, row.value) }
            }
            val sketch = buildSketch(calc.input, calc.output, context.unit, context.precision)
            if (!sketch.isEmpty) {
                writer.ensure(SKETCH_H + 30f + sketch.notes.size * 11f)
                writer.section("Szkic")
                writer.sketch { canvas, rect -> SketchPainter.draw(canvas, sketch, rect) }
                writer.small("△ punkt dany   ● wyznaczony   ○ pomocniczy")
                sketch.notes.forEach { writer.small(it) }
            }
        }
        writer.finish()
        return ByteArrayOutputStream().use { out ->
            doc.writeTo(out)
            doc.close()
            out.toByteArray()
        }
    }

    /** Proste składanie tekstu w kolumnie z łamaniem stron. */
    private class Writer(val doc: PdfDocument, val context: ReportContext) {
        private var page: PdfDocument.Page? = null
        private var pageNumber = 0
        private var y = 0f
        private val canvas: Canvas get() = page!!.canvas

        private fun paint(size: Float, bold: Boolean = false, mono: Boolean = false, color: Int = 0xFF212121.toInt()) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = Typeface.create(if (mono) Typeface.MONOSPACE else Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }

        private val titlePaint = paint(16f, bold = true)
        private val headingPaint = paint(12.5f, bold = true, color = 0xFFB34700.toInt())
        private val sectionPaint = paint(10f, bold = true, color = 0xFF00695C.toInt())
        private val textPaint = paint(9f)
        private val smallPaint = paint(7.5f, color = 0xFF616161.toInt())
        private val monoPaint = paint(8.5f, mono = true)
        private val rulePaint = Paint().apply { color = 0xFFE0E0E0.toInt(); strokeWidth = 0.5f }

        init { newPage() }

        private fun newPage() {
            page?.let { finishPage(it) }
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            y = MARGIN
            canvas.drawText("GK² Geodezyjny Kalkulator · ${context.projectName}", MARGIN, MARGIN - 18f, smallPaint)
        }

        private fun finishPage(p: PdfDocument.Page) {
            val label = "strona $pageNumber"
            p.canvas.drawText(label, PAGE_W - MARGIN - smallPaint.measureText(label), PAGE_H - 22f, smallPaint)
            doc.finishPage(p)
        }

        fun finish() {
            page?.let { finishPage(it) }
            page = null
        }

        /** Nowa strona, gdy do końca zostało mniej niż [height]. */
        fun ensure(height: Float) {
            if (y + height > PAGE_H - MARGIN) newPage()
        }

        fun gap(h: Float) { y += h }

        private fun wrap(text: String, paint: Paint, width: Float): List<String> {
            val lines = mutableListOf<String>()
            text.split('\n').forEach { para ->
                var line = ""
                para.split(' ').forEach { word ->
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (paint.measureText(candidate) <= width || line.isEmpty()) line = candidate else {
                        lines += line
                        line = word
                    }
                }
                lines += line
            }
            return lines
        }

        private fun lines(text: String, paint: Paint, lead: Float, x: Float = MARGIN, width: Float = CONTENT_W) {
            wrap(text, paint, width).forEach {
                ensure(lead)
                y += lead
                canvas.drawText(it, x, y - lead * 0.25f, paint)
            }
        }

        fun title(text: String) = lines(text, titlePaint, 20f)
        fun heading(text: String) = lines(text, headingPaint, 16f)
        fun paragraph(text: String) = lines(text, textPaint, 12f)
        fun small(text: String) = lines(text, smallPaint, 10f)
        fun subheading(text: String) = lines(text, paint(8.5f, bold = true), 12f, x = MARGIN + 6f)

        fun section(text: String) {
            gap(4f)
            lines(text, sectionPaint, 14f)
            canvas.drawLine(MARGIN, y + 1f, MARGIN + CONTENT_W, y + 1f, rulePaint)
            gap(2f)
        }

        /** Wiersz tabeli: etykieta z lewej, wartość (czcionka stałej szerokości) do prawej krawędzi. */
        fun row(label: String, value: String) {
            val valueW = monoPaint.measureText(value)
            val labelW = (CONTENT_W - valueW - 12f).coerceAtLeast(CONTENT_W * 0.35f)
            val labelLines = wrap(label, textPaint, labelW - 6f)
            val valueLines = if (valueW > CONTENT_W - labelW) wrap(value, monoPaint, CONTENT_W - labelW) else listOf(value)
            val count = maxOf(labelLines.size, valueLines.size)
            ensure(count * 11.5f)
            for (i in 0 until count) {
                y += 11.5f
                labelLines.getOrNull(i)?.let { canvas.drawText(it, MARGIN + 6f, y - 3f, textPaint) }
                valueLines.getOrNull(i)?.let { canvas.drawText(it, MARGIN + CONTENT_W - monoPaint.measureText(it), y - 3f, monoPaint) }
            }
        }

        fun sketch(draw: (Canvas, RectF) -> Unit) {
            ensure(SKETCH_H + 4f)
            val rect = RectF(MARGIN, y + 2f, MARGIN + CONTENT_W, y + 2f + SKETCH_H)
            canvas.drawRect(rect, Paint().apply { style = Paint.Style.STROKE; color = 0xFFE0E0E0.toInt(); strokeWidth = 0.5f })
            draw(canvas, rect)
            y = rect.bottom + 4f
        }
    }
}
