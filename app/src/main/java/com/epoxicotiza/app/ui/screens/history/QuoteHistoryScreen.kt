
package com.epoxicotiza.app.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.epoxicotiza.app.data.quotes.QuoteHistoryItem
import com.epoxicotiza.app.data.quotes.QuoteHistoryRepository

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Navy = Color(0xFF071321)
private val CardColor = Color(0xFF172534)
private val Gold = Color(0xFFDDAA35)
private val GoldLight = Color(0xFFF3C65B)
private val White = Color.White
private val Gray = Color(0xFFAAB5C0)
private val Green = Color(0xFF65D69B)
private val Red = Color(0xFFFF7777)

@Composable
fun QuoteHistoryScreen(
    onBackClick: () -> Unit
) {

    var quotes by remember {
        mutableStateOf<List<QuoteHistoryItem>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var expandedQuoteId by remember {
        mutableStateOf<String?>(null)
    }

    // Cargar historial.
    fun loadQuotes() {

        isLoading = true
        errorMessage = null

        QuoteHistoryRepository.getQuotes(

            onSuccess = { result ->
                quotes = result
                isLoading = false
            },

            onError = { exception ->
                errorMessage = exception.localizedMessage
                    ?: "No se pudo consultar el historial."
                isLoading = false
            }
        )
    }

    LaunchedEffect(Unit) {
        loadQuotes()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .padding(18.dp)
    ) {

        // ENCABEZADO
        TextButton(
            onClick = onBackClick
        ) {
            Text(
                text = "‹  Volver",
                color = GoldLight,
                fontSize = 16.sp
            )
        }

        Text(
            text = "Historial de cotizaciones",
            color = White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Consulta tus presupuestos guardados.",
            color = Gray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        // ACTUALIZAR HISTORIAL
        TextButton(
            onClick = {
                loadQuotes()
            },
            enabled = !isLoading
        ) {
            Text(
                text = "↻ Actualizar historial",
                color = GoldLight
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {

            // CARGANDO
            isLoading -> {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {

                    CircularProgressIndicator(
                        color = Gold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Consultando cotizaciones...",
                        color = Gray
                    )
                }
            }

            // ERROR
            errorMessage != null -> {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {

                    Text(
                        text = errorMessage ?: "",
                        color = Red,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            loadQuotes()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold,
                            contentColor = Navy
                        )
                    ) {
                        Text("Reintentar")
                    }
                }
            }

            // SIN COTIZACIONES
            quotes.isEmpty() -> {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {

                    Text(
                        text = "Todavía no hay cotizaciones.",
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Cuando guardes una cotización, aparecerá aquí.",
                        color = Gray,
                        fontSize = 14.sp
                    )
                }
            }

            // LISTADO
            else -> {

                Text(
                    text = "${quotes.size} cotización(es) encontradas",
                    color = GoldLight,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    items(
                        items = quotes,
                        key = { it.id }
                    ) { quote ->

                        QuoteHistoryCard(
                            quote = quote,
                            expanded = expandedQuoteId == quote.id,
                            onToggle = {
                                expandedQuoteId =
                                    if (expandedQuoteId == quote.id) {
                                        null
                                    } else {
                                        quote.id
                                    }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteHistoryCard(
    quote: QuoteHistoryItem,
    expanded: Boolean,
    onToggle: () -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {

        Column(
            modifier = Modifier.padding(15.dp)
        ) {

            // NÚMERO Y ESTADO
            Text(
                text = quote.quoteNumber,
                color = GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "Cliente: ${quote.customerName}",
                color = White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "Proyecto: ${quote.projectName}",
                color = Gray,
                fontSize = 13.sp
            )

            if (quote.phone.isNotBlank()) {
                Text(
                    text = "Teléfono: ${quote.phone}",
                    color = Gray,
                    fontSize = 12.sp
                )
            }

            Text(
                text = "Fecha: ${formatDate(quote.createdAtMillis)}",
                color = Gray,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // ESTADO
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = statusLabel(quote.status),
                    color = statusColor(quote.status),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                Text(
                    text = moneyText(
                        quote.total,
                        quote.currency
                    ),
                    color = White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onToggle
            ) {

                Text(
                    text = if (expanded) {
                        "Ocultar materiales ▲"
                    } else {
                        "Consultar materiales ▼"
                    },
                    color = GoldLight
                )
            }

            // DETALLE DE MATERIALES
            if (expanded) {

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Materiales de esta cotización",
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (quote.items.isEmpty()) {

                    Text(
                        text = "Esta cotización no contiene materiales.",
                        color = Gray,
                        fontSize = 12.sp
                    )

                } else {

                    quote.items.forEach { item ->

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp)
                        ) {

                            Text(
                                text = item.articleName,
                                color = White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                text = "Código: ${item.code}",
                                color = Gray,
                                fontSize = 11.sp
                            )

                            Text(
                                text = "Cantidad: ${item.quantity}",
                                color = Gray,
                                fontSize = 12.sp
                            )

                            Text(
                                text = "Precio unitario: ${
                                    moneyText(
                                        item.unitTotal,
                                        quote.currency
                                    )
                                }",
                                color = GoldLight,
                                fontSize = 12.sp
                            )

                            Text(
                                text = "Importe: ${
                                    moneyText(
                                        item.lineTotal,
                                        quote.currency
                                    )
                                }",
                                color = White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// FORMATO DE FECHA
// ==========================================

private fun formatDate(timestamp: Long): String {

    if (timestamp <= 0L) {
        return "Fecha no disponible"
    }

    val formatter = SimpleDateFormat(
        "dd/MM/yyyy HH:mm",
        Locale.forLanguageTag("es-MX")
    )

    return formatter.format(Date(timestamp))
}

// ==========================================
// FORMATO DE DINERO
// ==========================================

private fun moneyText(
    amount: Double,
    currency: String
): String {

    val formatter = NumberFormat.getNumberInstance(
        Locale.forLanguageTag("es-MX")
    ).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    return "$currency ${formatter.format(amount)}"
}

// ==========================================
// TRADUCIR ESTADOS
// ==========================================

private fun statusLabel(status: String): String {

    return when (status.uppercase()) {
        "DRAFT" -> "BORRADOR"
        "SENT" -> "ENVIADA"
        "ACCEPTED" -> "ACEPTADA"
        "REJECTED" -> "RECHAZADA"
        "CANCELLED" -> "CANCELADA"
        else -> status.uppercase()
    }
}

private fun statusColor(status: String): Color {

    return when (status.uppercase()) {

        "ACCEPTED" -> Green

        "REJECTED", "CANCELLED" -> Red

        else -> GoldLight
    }
}
