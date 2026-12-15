
package com.epoxicotiza.app.data.quotes

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.epoxicotiza.app.R
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Genera la cotización PDF con el formato visual de COVERCRETE.
 *
 * Usa QuoteHistoryItem y QuoteHistoryLine declarados
 * en QuoteHistoryRepository.kt.
 */
object QuotePdfGenerator {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792

    private val GOLD = Color.rgb(221, 170, 53)
    private val BLACK = Color.BLACK
    private val DARK_GRAY = Color.rgb(85, 85, 85)
    private val WATERMARK_GRAY = Color.rgb(220, 220, 220)
    private val FOOTER_GRAY = Color.rgb(125, 125, 125)

    private const val SIGNATURE_NAME = "Joaquin Eduardo Silva Pascual"

    private val COMPANY_LINES = listOf(
        "COVERCRETE S.A. de C.V.",
        "Buena Vista No. 106",
        "Col. Vista 2000",
        "Querétaro, Qro.",
        "T. 442 3 75 05 34",
        "www.covercrete.com.mx"
    )

    /**
     * Crea el PDF en un archivo temporal y publica el archivo final
     * solamente cuando está completo.
     */
    fun createPdf(context: Context, quote: QuoteHistoryItem): File {

        val quotesDirectory = File(context.cacheDir, "quotes")

        if (!quotesDirectory.exists() && !quotesDirectory.mkdirs()) {
            throw IOException("No se pudo crear la carpeta para los PDF.")
        }

        val numberForFile = quote.quoteNumber
            .ifBlank { "cotizacion_${System.currentTimeMillis()}" }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")

        val outputFile = File(quotesDirectory, "$numberForFile.pdf")
        val temporaryFile = File(quotesDirectory, "$numberForFile.tmp")

        if (temporaryFile.exists()) temporaryFile.delete()

        val document = PdfDocument()

        try {
            val pages = paginateItems(quote.items)

            pages.forEachIndexed { pageIndex, pageItems ->

                val pageInfo = PdfDocument.PageInfo.Builder(
                    PAGE_WIDTH,
                    PAGE_HEIGHT,
                    pageIndex + 1
                ).create()

                val page = document.startPage(pageInfo)

                try {
                    drawPage(
                        context = context,
                        canvas = page.canvas,
                        quote = quote,
                        items = pageItems,
                        pageIndex = pageIndex,
                        isLastPage = pageIndex == pages.lastIndex
                    )
                } finally {
                    document.finishPage(page)
                }
            }

            FileOutputStream(temporaryFile).use { stream ->
                document.writeTo(stream)
                stream.flush()
                stream.fd.sync()
            }

        } catch (error: Exception) {

            temporaryFile.delete()

            throw IOException(
                "No se pudo escribir el PDF de la cotización.",
                error
            )

        } finally {
            document.close()
        }

        if (!isCompletePdf(temporaryFile)) {

            val generatedSize = temporaryFile.length()
            temporaryFile.delete()

            throw IOException(
                "El PDF quedó incompleto ($generatedSize bytes). " +
                        "No se compartió para evitar enviar un archivo dañado."
            )
        }

        if (outputFile.exists() && !outputFile.delete()) {

            temporaryFile.delete()

            throw IOException("No se pudo reemplazar el PDF anterior.")
        }

        if (!temporaryFile.renameTo(outputFile)) {

            try {

                FileOutputStream(outputFile).use { destination ->

                    temporaryFile.inputStream().use { source ->
                        source.copyTo(destination)
                    }

                    destination.fd.sync()
                }

            } finally {
                temporaryFile.delete()
            }
        }

        if (!isCompletePdf(outputFile)) {

            outputFile.delete()

            throw IOException(
                "El archivo PDF final no pasó la comprobación de integridad."
            )
        }

        return outputFile
    }

    /**
     * Comprueba que el archivo contenga una cabecera PDF
     * y el marcador final %%EOF.
     */
    private fun isCompletePdf(file: File): Boolean {

        if (!file.isFile || file.length() < 500L) return false

        return try {

            RandomAccessFile(file, "r").use { input ->

                val header = ByteArray(5)
                input.readFully(header)

                if (
                    String(header, Charsets.US_ASCII) != "%PDF-"
                ) return false

                val tailSize = minOf(2048L, input.length()).toInt()
                val tail = ByteArray(tailSize)

                input.seek(input.length() - tailSize)
                input.readFully(tail)

                String(
                    tail,
                    Charsets.ISO_8859_1
                ).contains("%%EOF")
            }

        } catch (_: Exception) {
            false
        }
    }

    /**
     * Abre el menú de Android para compartir el PDF.
     */
    fun shareQuote(context: Context, quote: QuoteHistoryItem) {

        val pdfFile = createPdf(context, quote)

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val sendIntent = Intent(Intent.ACTION_SEND).apply {

            type = "application/pdf"

            putExtra(Intent.EXTRA_STREAM, contentUri)

            putExtra(
                Intent.EXTRA_SUBJECT,
                "Cotización ${quote.quoteNumber} - COVERCRETE"
            )

            putExtra(
                Intent.EXTRA_TEXT,
                "Adjunto la cotización ${quote.quoteNumber} de COVERCRETE."
            )

            clipData = ClipData.newUri(
                context.contentResolver,
                "Cotización COVERCRETE",
                contentUri
            )

            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(
            sendIntent,
            "Compartir cotización"
        )

        if (context !is android.app.Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(chooser)
    }

    /**
     * Divide la tabla para que los totales y las condiciones
     * no queden fuera de la hoja.
     */
    private fun paginateItems(
        items: List<QuoteHistoryLine>
    ): List<List<QuoteHistoryLine>> {

        if (items.isEmpty()) return listOf(emptyList())

        val pages = mutableListOf<List<QuoteHistoryLine>>()

        var remainingItems = items
        var firstPage = true

        while (remainingItems.isNotEmpty()) {

            val pageCapacity = if (firstPage) 5 else 11

            pages.add(remainingItems.take(pageCapacity))

            remainingItems = remainingItems.drop(pageCapacity)

            firstPage = false
        }

        return pages
    }

    private fun drawPage(
        context: Context,
        canvas: Canvas,
        quote: QuoteHistoryItem,
        items: List<QuoteHistoryLine>,
        pageIndex: Int,
        isLastPage: Boolean
    ) {

        canvas.drawColor(Color.WHITE)

        if (pageIndex == 0) {

            drawFirstPageHeader(context, canvas, quote)

        } else {

            drawContinuationHeader(
                canvas,
                quote,
                pageIndex + 1
            )
        }

        drawWatermark(canvas)

        val tableTop = if (pageIndex == 0) 234f else 105f

        val tableBottom = drawMaterialsTable(
            canvas = canvas,
            items = items,
            currency = quote.currency,
            top = tableTop
        )

        if (isLastPage) {

            val totalsTop = tableBottom + 7f

            drawTotals(
                canvas = canvas,
                quote = quote,
                top = totalsTop
            )

            val hasDiscount =
                quote.discountPercent > 0.0 ||
                        quote.discountAmount > 0.0

            val conditionsTop = maxOf(
                if (pageIndex == 0) 365f else 420f,
                totalsTop + if (hasDiscount) 85f else 52f
            )

            drawConditions(canvas, conditionsTop)

            drawSignature(canvas, conditionsTop + 116f)
        }

        drawCenteredText(
            canvas = canvas,
            text = "w w w . c o v e r c r e t e . c o m . m x",
            centerX = PAGE_WIDTH / 2f,
            baselineY = 760f,
            paint = textPaint(8f, color = FOOTER_GRAY)
        )
    }

    private fun drawFirstPageHeader(
        context: Context,
        canvas: Canvas,
        quote: QuoteHistoryItem
    ) {

        val regular = textPaint(8f)
        val bold = textPaint(8f, bold = true)

        val logo = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.covercrete_logo
        )

        if (logo != null) {

            canvas.drawBitmap(
                logo,
                null,
                RectF(72f, 17f, 148f, 84f),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    isFilterBitmap = true
                }
            )

            logo.recycle()
        }

        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            strokeWidth = 1.2f
        }

        canvas.drawLine(
            414f,
            29f,
            414f,
            88f,
            goldLinePaint
        )

        var companyY = 31f

        COMPANY_LINES.forEachIndexed { index, line ->

            canvas.drawText(
                line,
                423f,
                companyY,
                if (index == 0) bold else regular
            )

            companyY += 8f
        }

        drawRightText(
            canvas,
            "Querétaro, Querétaro a ${formatDate(quote.createdAtMillis)}",
            555f,
            113f,
            regular
        )

        canvas.drawText(
            quote.customerName.uppercase(Locale("es", "MX")),
            67f,
            139f,
            textPaint(12f, bold = true)
        )

        val attentionText = if (quote.attendedBy.isNotBlank()) {
            "AT'N: ${quote.attendedBy}"
        } else {
            "AT'N:"
        }

        canvas.drawText(
            attentionText,
            67f,
            154f,
            textPaint(8f, bold = true)
        )

        drawRightText(
            canvas,
            "Cot. ${quote.quoteNumber}",
            555f,
            151f,
            textPaint(8f, bold = true)
        )

        if (quote.phone.isNotBlank()) {
            canvas.drawText(
                "Tel.: ${quote.phone}",
                67f,
                169f,
                textPaint(7.5f)
            )
        }

        if (quote.address.isNotBlank()) {
            canvas.drawText(
                "Domicilio: ${quote.address}",
                67f,
                179f,
                textPaint(7.5f)
            )
        }

        val projectLine = buildString {

            if (quote.projectName.isNotBlank()) {
                append("Proyecto: ${quote.projectName}")
            }

            if (quote.areaSquareMeters > 0.0) {

                if (isNotEmpty()) append("    ")

                append(
                    "Superficie: ${formatArea(quote.areaSquareMeters)} m²"
                )
            }
        }

        if (projectLine.isNotBlank()) {

            canvas.drawText(
                projectLine,
                67f,
                191f,
                textPaint(7.5f)
            )
        }

        drawWrappedText(
            canvas = canvas,
            text = "Estimado(a) ${quote.customerName}, ante todo reciba un cordial saludo y nuestro agradecimiento por la oportunidad de permitirnos presentar nuestra propuesta comercial.",
            x = 67f,
            baselineY = 205f,
            maxWidth = 480f,
            paint = textPaint(7.5f),
            lineHeight = 9f,
            maxLines = 2
        )

        if (quote.priceListName.isNotBlank()) {

            canvas.drawText(
                "Lista de precios: ${quote.priceListName}",
                67f,
                220f,
                textPaint(6.5f, color = DARK_GRAY)
            )
        }
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        quote: QuoteHistoryItem,
        pageNumber: Int
    ) {

        canvas.drawText(
            "COVERCRETE S.A. de C.V.",
            55f,
            38f,
            textPaint(11f, bold = true)
        )

        drawRightText(
            canvas,
            "Cot. ${quote.quoteNumber}",
            555f,
            38f,
            textPaint(9f, bold = true)
        )

        canvas.drawText(
            "Continuación de cotización - Página $pageNumber",
            55f,
            57f,
            textPaint(8f)
        )
    }

    private fun drawMaterialsTable(
        canvas: Canvas,
        items: List<QuoteHistoryLine>,
        currency: String,
        top: Float
    ): Float {

        val headers = listOf(
            "Código",
            "Nombre del artículo",
            "UNIDAD",
            "Cantidad",
            "Divisa",
            "Precio unitario",
            "Total"
        )

        val columnWidths = floatArrayOf(
            43f,
            177f,
            43f,
            49f,
            43f,
            70f,
            77f
        )

        val left = 55f
        val headerHeight = 16f
        val rowHeight = 20f

        val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            style = Paint.Style.FILL
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.55f
        }

        var x = left

        headers.forEachIndexed { index, title ->

            val right = x + columnWidths[index]

            canvas.drawRect(
                RectF(x, top, right, top + headerHeight),
                goldFill
            )

            canvas.drawRect(
                RectF(x, top, right, top + headerHeight),
                borderPaint
            )

            drawCenteredText(
                canvas,
                title,
                x + columnWidths[index] / 2f,
                top + 11.5f,
                textPaint(6.2f, bold = true)
            )

            x = right
        }

        var rowTop = top + headerHeight

        items.forEach { item ->

            x = left

            val rowValues = listOf(
                item.code,
                item.articleName,
                "PZA",
                item.quantity.toString(),
                currency.ifBlank { "MXN" },
                money(item.unitListPrice),
                money(item.lineSubtotal)
            )

            rowValues.forEachIndexed { index, value ->

                val right = x + columnWidths[index]

                canvas.drawRect(
                    RectF(
                        x,
                        rowTop,
                        right,
                        rowTop + rowHeight
                    ),
                    borderPaint
                )

                if (index == 1) {

                    drawWrappedText(
                        canvas = canvas,
                        text = value,
                        x = x + 3f,
                        baselineY = rowTop + 9f,
                        maxWidth = columnWidths[index] - 6f,
                        paint = textPaint(6.2f),
                        lineHeight = 7f,
                        maxLines = 2
                    )

                } else {

                    drawCenteredText(
                        canvas,
                        value,
                        x + columnWidths[index] / 2f,
                        rowTop + 15f,
                        textPaint(6.2f)
                    )
                }

                x = right
            }

            rowTop += rowHeight
        }

        return rowTop
    }

    /**
     * Dibuja el resumen económico de la cotización.
     *
     * Cuando existe descuento muestra:
     * SUBTOTAL
     * DESCUENTO
     * SUBTOTAL CON DESCUENTO
     * IVA
     * TOTAL
     */
    private fun drawTotals(
        canvas: Canvas,
        quote: QuoteHistoryItem,
        top: Float
    ) {

        val left = 410f
        val labelWidth = 75f
        val valueWidth = 72f
        val rowHeight = 14f

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.55f
        }

        val hasDiscount =
            quote.discountPercent > 0.0 ||
                    quote.discountAmount > 0.0

        val rows = mutableListOf<Pair<String, String>>()

        rows.add(
            "SUBTOTAL" to money(quote.subtotal)
        )

        if (hasDiscount) {

            val percent = String.format(
                Locale("es", "MX"),
                "%.0f",
                quote.discountPercent
            )

            rows.add(
                "DESCUENTO ($percent%)" to
                        "-${money(quote.discountAmount)}"
            )

            rows.add(
                "SUBTOTAL C/DESC." to
                        money(quote.discountedSubtotal)
            )
        }

        rows.add(
            "IVA" to money(quote.iva)
        )

        rows.add(
            "TOTAL" to money(quote.total)
        )

        rows.forEachIndexed { index, row ->

            val y = top + index * rowHeight

            canvas.drawRect(
                RectF(
                    left,
                    y,
                    left + labelWidth,
                    y + rowHeight
                ),
                borderPaint
            )

            canvas.drawRect(
                RectF(
                    left + labelWidth,
                    y,
                    left + labelWidth + valueWidth,
                    y + rowHeight
                ),
                borderPaint
            )

            drawRightText(
                canvas,
                row.first,
                left + labelWidth - 5f,
                y + 9.5f,
                textPaint(
                    6.5f,
                    bold = index == rows.lastIndex
                )
            )

            drawRightText(
                canvas,
                row.second,
                left + labelWidth + valueWidth - 5f,
                y + 9.5f,
                textPaint(
                    7f,
                    bold = index == rows.lastIndex
                )
            )
        }

        if (!quote.installationIncluded) {

            canvas.drawText(
                "Instalación: No incluida",
                left,
                top + rows.size * rowHeight + 12f,
                textPaint(7f, bold = true)
            )
        }
    }

    private fun drawConditions(
        canvas: Canvas,
        top: Float
    ) {

        canvas.drawText(
            "Condiciones Generales",
            110f,
            top,
            textPaint(8f, bold = true)
        )

        val conditions = listOf(
            "Estos precios están sujetos a cambio sin previo Aviso.",
            "Los rendimientos pueden variar dependiendo de la rugosidad y condiciones de las superficies del elemento.",
            "Condiciones Generales de Venta:",
            "Forma de pago: Contado",
            "Tiempo de Entrega: 3 días (Puede variar según existencias)",
            "Vigencia de Cotización: 15 días",
            "Descuentos: Precios Unitarios exclusivos para esta cotización",
            "Los precios mencionados, no incluyen IVA",
            "Entrega en Obra"
        )

        var y = top + 13f

        conditions.forEach { condition ->

            val linesUsed = drawWrappedText(
                canvas = canvas,
                text = condition,
                x = 110f,
                baselineY = y,
                maxWidth = 425f,
                paint = textPaint(7.1f),
                lineHeight = 8.5f,
                maxLines = 2
            )

            y += if (linesUsed > 1) 15f else 9.5f
        }
    }

    private fun drawSignature(
        canvas: Canvas,
        y: Float
    ) {

        drawCenteredText(
            canvas,
            "ATENTAMENTE",
            PAGE_WIDTH / 2f,
            y,
            textPaint(9f, bold = true)
        )

        drawCenteredText(
            canvas,
            SIGNATURE_NAME,
            PAGE_WIDTH / 2f,
            y + 43f,
            textPaint(9f, bold = true)
        )
    }

    private fun drawWatermark(canvas: Canvas) {

        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WATERMARK_GRAY
            alpha = 75
            textSize = 43f
            typeface = Typeface.create(
                Typeface.DEFAULT,
                Typeface.BOLD
            )
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(
            "COVERCRETE",
            PAGE_WIDTH / 2f,
            555f,
            watermarkPaint
        )
    }

    private fun textPaint(
        size: Float,
        bold: Boolean = false,
        color: Int = BLACK
    ): Paint {

        return Paint(Paint.ANTI_ALIAS_FLAG).apply {

            textSize = size
            this.color = color

            typeface = Typeface.create(
                Typeface.DEFAULT,
                if (bold) Typeface.BOLD else Typeface.NORMAL
            )
        }
    }

    private fun drawCenteredText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baselineY: Float,
        paint: Paint
    ) {

        val alignedPaint = Paint(paint).apply {
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(
            text,
            centerX,
            baselineY,
            alignedPaint
        )
    }

    private fun drawRightText(
        canvas: Canvas,
        text: String,
        rightX: Float,
        baselineY: Float,
        paint: Paint
    ) {

        val alignedPaint = Paint(paint).apply {
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawText(
            text,
            rightX,
            baselineY,
            alignedPaint
        )
    }

    /**
     * Dibuja texto en varias líneas y devuelve
     * cuántas líneas se dibujaron.
     */
    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        baselineY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float,
        maxLines: Int
    ): Int {

        if (
            text.isBlank() ||
            maxWidth <= 0f ||
            maxLines <= 0
        ) return 0

        val lines = mutableListOf<String>()

        var currentLine = ""

        text.trim().split(Regex("\\s+")).forEach { word ->

            val candidate = if (currentLine.isEmpty()) {
                word
            } else {
                "$currentLine $word"
            }

            if (paint.measureText(candidate) <= maxWidth) {

                currentLine = candidate

            } else {

                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine)
                }

                currentLine = word
            }
        }

        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }

        val visibleLines = lines.take(maxLines)

        visibleLines.forEachIndexed { index, line ->

            canvas.drawText(
                line,
                x,
                baselineY + index * lineHeight,
                paint
            )
        }

        return visibleLines.size
    }

    private fun money(value: Double): String {

        val formatter = NumberFormat.getNumberInstance(
            Locale("es", "MX")
        ).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

        return "$${formatter.format(value)}"
    }

    private fun formatDate(timestamp: Long): String {

        val validTimestamp = if (timestamp > 0L) {
            timestamp
        } else {
            System.currentTimeMillis()
        }

        val formatter = SimpleDateFormat(
            "d 'de' MMMM 'de' yyyy",
            Locale("es", "MX")
        )

        return formatter.format(Date(validTimestamp))
    }

    private fun formatArea(area: Double): String {

        return String.format(
            Locale("es", "MX"),
            "%.2f",
            area
        )
            .trimEnd('0')
            .trimEnd(',')
            .trimEnd('.')
    }
}
