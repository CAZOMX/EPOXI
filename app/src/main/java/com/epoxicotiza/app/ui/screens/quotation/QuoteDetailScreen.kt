package com.epoxicotiza.app.ui.screens.quotation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.epoxicotiza.app.data.quotes.QuoteHistoryItem
import com.epoxicotiza.app.data.quotes.QuoteStatusChange
import com.epoxicotiza.app.data.quotes.QuoteTrackingRepository
import com.epoxicotiza.app.data.quotes.QuotePdfGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.text.NumberFormat
import java.util.Currency

private val DetailNavy = Color(0xFF071321)
private val DetailCard = Color(0xFF102235)
private val DetailGold = Color(0xFFDDAA35)
private val DetailWhite = Color.White
private val DetailGray = Color(0xFFB9C3CE)
private val DetailDiscountGreen = Color(0xFF81C784)

@Composable
fun QuoteDetailScreen(
    quote: QuoteHistoryItem,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current

    var history by remember {
        mutableStateOf<List<QuoteStatusChange>>(emptyList())
    }

    var isLoadingHistory by remember {
        mutableStateOf(true)
    }

    var historyError by remember {
        mutableStateOf("")
    }

    LaunchedEffect(quote.id) {
        isLoadingHistory = true
        historyError = ""

        QuoteTrackingRepository.getStatusHistory(
            quoteId = quote.id,
            onSuccess = {
                history = it
                isLoadingHistory = false
            },
            onError = {
                historyError = it.message
                    ?: "No se pudo cargar el historial."
                isLoadingHistory = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DetailNavy)
            .padding(16.dp)
    ) {

        // ENCABEZADO

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBackClick) {
                Text("← Volver", color = DetailGold)
            }

            Text(
                text = "Detalle de cotización",
                color = DetailWhite,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // INFORMACIÓN GENERAL

            DetailSection(title = "INFORMACIÓN GENERAL") {
                DetailText("Folio", quote.quoteNumber)

                DetailText(
                    "Fecha",
                    detailDate(quote.createdAtMillis)
                )

                DetailText(
                    "Estado",
                    detailStatus(quote.status),
                    DetailGold
                )

                DetailText(
                    "Responsable",
                    quote.attendedBy.ifBlank {
                        "No especificado"
                    }
                )
            }

            // DATOS DEL CLIENTE

            DetailSection(title = "DATOS DEL CLIENTE") {
                DetailText("Nombre", quote.customerName)
                DetailText("Teléfono", quote.phone)
                DetailText("Domicilio", quote.address)
            }

            // DATOS DEL PROYECTO

            DetailSection(title = "DATOS DEL PROYECTO") {
                DetailText("Proyecto", quote.projectName)

                DetailText(
                    "Superficie",
                    "${quote.areaSquareMeters} m²"
                )

                DetailText(
                    "Tipo de cotización",
                    if (quote.installationIncluded) {
                        "Materiales e instalación"
                    } else {
                        "Solo materiales"
                    }
                )

                DetailText(
                    "Lista de precios",
                    quote.priceListName
                )

                DetailText(
                    "Vigencia de lista",
                    quote.priceListValidFrom.ifBlank {
                        "No especificada"
                    }
                )
            }

            // MATERIALES

            DetailSection(title = "MATERIALES") {

                if (quote.items.isEmpty()) {
                    Text(
                        "No hay materiales registrados.",
                        color = DetailGray
                    )
                } else {

                    quote.items.forEachIndexed { index, item ->

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "${index + 1}. ${item.articleName}",
                                color = DetailWhite,
                                fontWeight = FontWeight.Bold
                            )

                            DetailText("Código", item.code)

                            DetailText(
                                "Cantidad",
                                item.quantity.toString()
                            )

                            DetailText(
                                "Precio unitario",
                                detailMoney(
                                    item.unitListPrice,
                                    quote.currency
                                )
                            )

                            DetailText(
                                "IVA por unidad",
                                detailMoney(
                                    item.unitIva,
                                    quote.currency
                                )
                            )

                            DetailText(
                                "Importe",
                                detailMoney(
                                    item.lineTotal,
                                    quote.currency
                                ),
                                DetailGold
                            )
                        }

                        if (index < quote.items.lastIndex) {
                            HorizontalDivider(
                                color = DetailGold.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
            }

            // RESUMEN DE COTIZACIÓN

            DetailSection(title = "RESUMEN DE COTIZACIÓN") {

                DetailText(
                    "Subtotal",
                    detailMoney(quote.subtotal, quote.currency)
                )

                // Mostrar únicamente si se aplicó un descuento.
                if (
                    quote.discountPercent > 0.0 ||
                    quote.discountAmount > 0.0
                ) {
                    DetailText(
                        "Descuento (${detailPercent(quote.discountPercent)})",
                        "-${detailMoney(quote.discountAmount, quote.currency)}",
                        DetailDiscountGreen,
                        bold = true
                    )

                    DetailText(
                        "Subtotal con descuento",
                        detailMoney(
                            quote.discountedSubtotal,
                            quote.currency
                        )
                    )
                }

                DetailText(
                    "IVA",
                    detailMoney(quote.iva, quote.currency)
                )

                HorizontalDivider(
                    color = DetailGold.copy(alpha = 0.4f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                DetailText(
                    "TOTAL",
                    detailMoney(quote.total, quote.currency),
                    DetailGold,
                    bold = true
                )

                if (quote.installationPending) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "La instalación está pendiente de cotización.",
                        color = DetailGray
                    )
                }

                if (
                    !quote.totalIncludesInstallation &&
                    quote.installationIncluded
                ) {
                    Text(
                        "El total mostrado no incluye el costo de instalación.",
                        color = DetailGray
                    )
                }
            }

            // SEGUIMIENTO

            DetailSection(title = "SEGUIMIENTO DE LA COTIZACIÓN") {

                when {

                    isLoadingHistory -> {
                        CircularProgressIndicator(
                            color = DetailGold,
                            modifier = Modifier.align(
                                Alignment.CenterHorizontally
                            )
                        )
                    }

                    historyError.isNotBlank() -> {
                        Text(
                            historyError,
                            color = DetailGray
                        )
                    }

                    history.isEmpty() -> {
                        Text(
                            "No hay movimientos registrados.",
                            color = DetailGray
                        )
                    }

                    else -> {

                        history.forEach { event ->

                            Column(
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    detailStatus(event.status),
                                    color = DetailGold,
                                    fontWeight = FontWeight.Bold
                                )

                                DetailText(
                                    "Usuario",
                                    event.changedByName
                                )

                                DetailText(
                                    "Fecha",
                                    detailDate(event.createdAtMillis)
                                )

                                if (event.note.isNotBlank()) {
                                    DetailText(
                                        "Observación",
                                        event.note
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = DetailGold.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ACCIONES DE CONTACTO

        Text(
            text = "CONTACTAR AL CLIENTE",
            color = DetailGold,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // WHATSAPP

            Button(
                onClick = {
                    openWhatsApp(context, quote)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF25D366),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "WhatsApp",
                    fontWeight = FontWeight.Bold
                )
            }

            // LLAMAR

            OutlinedButton(
                onClick = {
                    callClient(context, quote.phone)
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, DetailGold),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = DetailGold
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "Llamar",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // COMPARTIR PDF

        Button(
            onClick = {
                try {
                    QuotePdfGenerator.shareQuote(context, quote)
                } catch (exception: Exception) {
                    Toast.makeText(
                        context,
                        exception.message
                            ?: "No se pudo generar el PDF.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = DetailGold,
                contentColor = DetailNavy
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                "Compartir cotización en PDF",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// --------------------------------------------------
// SECCIÓN DE INFORMACIÓN
// --------------------------------------------------

@Composable
private fun DetailSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = DetailCard
        ),
        border = BorderStroke(
            1.dp,
            DetailGold.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                title,
                color = DetailGold,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            content()
        }
    }
}

// --------------------------------------------------
// TEXTO DE DATOS
// --------------------------------------------------

@Composable
private fun DetailText(
    label: String,
    value: String,
    valueColor: Color = DetailWhite,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            color = DetailGray,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            value,
            color = valueColor,
            fontWeight = if (bold) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            },
            modifier = Modifier.weight(1f)
        )
    }
}

// --------------------------------------------------
// WHATSAPP
// --------------------------------------------------

private fun openWhatsApp(
    context: Context,
    quote: QuoteHistoryItem
) {
    val phone = normalizeWhatsAppNumber(quote.phone)

    if (phone.length < 12) {
        Toast.makeText(
            context,
            "El teléfono del cliente no es válido.",
            Toast.LENGTH_LONG
        ).show()
        return
    }

    val discountText = if (
        quote.discountPercent > 0.0 ||
        quote.discountAmount > 0.0
    ) {
        """

        Subtotal: ${detailMoney(quote.subtotal, quote.currency)}
        Descuento (${detailPercent(quote.discountPercent)}): -${detailMoney(quote.discountAmount, quote.currency)}
        Subtotal con descuento: ${detailMoney(quote.discountedSubtotal, quote.currency)}
        IVA: ${detailMoney(quote.iva, quote.currency)}
        """.trimIndent()
    } else {
        ""
    }

    val message = """
        Hola ${quote.customerName}, buen día.

        Le compartimos información de su cotización de COVERCRETE.

        Folio: ${quote.quoteNumber}
        Proyecto: ${quote.projectName}
        $discountText

        Total: ${detailMoney(quote.total, quote.currency)}

        Estamos a sus órdenes para cualquier duda.

        COVERCRETE
    """.trimIndent()

    val url = "https://wa.me/$phone?text=${Uri.encode(message)}"

    try {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(url)
        )

        context.startActivity(intent)

    } catch (exception: Exception) {
        Toast.makeText(
            context,
            "No se pudo abrir WhatsApp.",
            Toast.LENGTH_LONG
        ).show()
    }
}

// --------------------------------------------------
// NORMALIZAR TELÉFONO PARA WHATSAPP
// --------------------------------------------------

private fun normalizeWhatsAppNumber(phone: String): String {

    val digits = phone.filter { it.isDigit() }

    return when {

        // Número mexicano de 10 dígitos
        digits.length == 10 -> "52$digits"

        // Formato mexicano antiguo 521 + 10 dígitos
        digits.length == 13 && digits.startsWith("521") ->
            "52${digits.substring(3)}"

        // Número mexicano con prefijo 52
        digits.length == 12 && digits.startsWith("52") ->
            digits

        // Otros números internacionales
        else -> digits
    }
}

// --------------------------------------------------
// LLAMADA TELEFÓNICA
// --------------------------------------------------

private fun callClient(
    context: Context,
    phone: String
) {
    val digits = phone.filter { it.isDigit() }

    if (digits.length < 10) {
        Toast.makeText(
            context,
            "El teléfono del cliente no es válido.",
            Toast.LENGTH_LONG
        ).show()
        return
    }

    val normalizedPhone = when {

        digits.length == 10 -> "+52$digits"

        digits.length == 13 && digits.startsWith("521") ->
            "+52${digits.substring(3)}"

        digits.length == 12 && digits.startsWith("52") ->
            "+$digits"

        else -> "+$digits"
    }

    try {
        val intent = Intent(
            Intent.ACTION_DIAL,
            Uri.parse("tel:$normalizedPhone")
        )

        context.startActivity(intent)

    } catch (exception: Exception) {
        Toast.makeText(
            context,
            "No se pudo abrir el marcador telefónico.",
            Toast.LENGTH_LONG
        ).show()
    }
}

// --------------------------------------------------
// ESTADOS
// --------------------------------------------------

private fun detailStatus(status: String): String {
    return when (status) {
        "DRAFT" -> "Borrador"
        "SENT" -> "Enviada"
        "IN_REVIEW" -> "En revisión"
        "ACCEPTED" -> "Aceptada"
        "REJECTED" -> "Rechazada"
        "CANCELLED" -> "Cancelada"
        else -> status
    }
}

// --------------------------------------------------
// FECHAS
// --------------------------------------------------

private fun detailDate(timestamp: Long): String {

    if (timestamp <= 0L) return "No disponible"

    return SimpleDateFormat(
        "dd/MM/yyyy HH:mm",
        Locale("es", "MX")
    ).format(Date(timestamp))
}

// --------------------------------------------------
// PORCENTAJE
// --------------------------------------------------

private fun detailPercent(value: Double): String {
    return if (value % 1.0 == 0.0) {
        "${value.toInt()}%"
    } else {
        String.format(
            Locale("es", "MX"),
            "%.2f%%",
            value
        )
    }
}

// --------------------------------------------------
// MONEDA
// --------------------------------------------------

private fun detailMoney(
    amount: Double,
    currency: String
): String {
    return try {
        val formatter = NumberFormat.getCurrencyInstance(
            Locale("es", "MX")
        )

        formatter.currency = Currency.getInstance(
            if (currency == "USD") "USD" else "MXN"
        )

        formatter.format(amount)

    } catch (_: Exception) {
        "$amount $currency"
    }
}