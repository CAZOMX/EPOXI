package com.epoxicotiza.app.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.epoxicotiza.app.data.quotes.QuotePdfGenerator

import com.epoxicotiza.app.data.quotes.QuoteHistoryItem
import com.epoxicotiza.app.data.quotes.QuoteHistoryRepository

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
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

private val quoteStatuses = listOf(
    "TODOS",
    "DRAFT",
    "SENT",
    "ACCEPTED",
    "REJECTED",
    "CANCELLED"
)

@Composable
fun QuoteHistoryScreen(
    onBackClick: () -> Unit
) {

    val context = LocalContext.current

    // ======================================
    // ESTADOS DEL HISTORIAL
    // ======================================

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

    // ======================================
    // ESTADOS DE BÚSQUEDA Y FILTROS
    // ======================================

    var searchText by remember {
        mutableStateOf("")
    }

    var selectedStatus by remember {
        mutableStateOf("TODOS")
    }

    var startDate by remember {
        mutableStateOf("")
    }

    var endDate by remember {
        mutableStateOf("")
    }

    // ======================================
    // CONSULTAR FIREBASE
    // ======================================

    fun loadQuotes() {

        isLoading = true
        errorMessage = null

        QuoteHistoryRepository.getQuotes(

            onSuccess = { result ->
                quotes = result.sortedByDescending {
                    it.createdAtMillis
                }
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

    // ======================================
    // VALIDAR FECHAS
    // ======================================

    val startMillis = parseIsoDate(startDate)
    val endMillis = parseIsoDate(endDate)

    val invalidStartDate =
        startDate.isNotBlank() && startMillis == null

    val invalidEndDate =
        endDate.isNotBlank() && endMillis == null

    val invalidDateRange =
        startMillis != null &&
                endMillis != null &&
                startMillis > endMillis

    val hasInvalidDates =
        invalidStartDate ||
                invalidEndDate ||
                invalidDateRange

    // La fecha final incluye todo ese día.
    val endExclusive = endMillis?.let {
        nextDayStart(it)
    }

    // ======================================
    // APLICAR BÚSQUEDA Y FILTROS
    // ======================================

    val normalizedSearch = searchText.trim().lowercase()

    val filteredQuotes = quotes.filter { quote ->

        val matchesSearch =
            normalizedSearch.isBlank() ||
                    quote.quoteNumber.lowercase().contains(normalizedSearch) ||
                    quote.customerName.lowercase().contains(normalizedSearch) ||
                    quote.projectName.lowercase().contains(normalizedSearch) ||
                    quote.phone.lowercase().contains(normalizedSearch)

        val matchesStatus =
            selectedStatus == "TODOS" ||
                    quote.status.equals(
                        selectedStatus,
                        ignoreCase = true
                    )

        val matchesStartDate =
            startMillis == null ||
                    quote.createdAtMillis >= startMillis

        val matchesEndDate =
            endExclusive == null ||
                    quote.createdAtMillis < endExclusive

        matchesSearch &&
                matchesStatus &&
                matchesStartDate &&
                matchesEndDate &&
                !hasInvalidDates
    }

    // ======================================
    // INTERFAZ
    // ======================================

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {

        // ENCABEZADO
        TextButton(
            onClick = onBackClick
        ) {
            Text(
                text = "‹  Volver",
                color = GoldLight,
                fontSize = 15.sp
            )
        }

        Text(
            text = "Historial de cotizaciones",
            color = White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Busca y consulta tus presupuestos guardados.",
            color = Gray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        // ==================================
        // BUSCADOR
        // ==================================

        OutlinedTextField(
            value = searchText,
            onValueChange = {
                searchText = it
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Buscar cotización")
            },
            placeholder = {
                Text("Número, cliente, proyecto o teléfono")
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = historyFieldColors()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // ==================================
        // FILTRO POR ESTADO
        // ==================================

        Text(
            text = "Estado",
            color = GoldLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {

            quoteStatuses.forEach { status ->

                FilterChip(
                    selected = selectedStatus == status,
                    onClick = {
                        selectedStatus = status
                    },
                    label = {
                        Text(
                            text = statusLabel(status),
                            fontSize = 11.sp
                        )
                    },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Gold,
                        selectedLabelColor = Navy,
                        labelColor = White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // ==================================
        // FILTROS DE FECHA
        // ==================================

        Text(
            text = "Periodo",
            color = GoldLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {

            OutlinedTextField(
                value = startDate,
                onValueChange = {
                    startDate = it
                },
                modifier = Modifier.weight(1f),
                label = {
                    Text("Desde")
                },
                placeholder = {
                    Text("AAAA-MM-DD")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions.Default,
                shape = RoundedCornerShape(10.dp),
                colors = historyFieldColors()
            )

            OutlinedTextField(
                value = endDate,
                onValueChange = {
                    endDate = it
                },
                modifier = Modifier.weight(1f),
                label = {
                    Text("Hasta")
                },
                placeholder = {
                    Text("AAAA-MM-DD")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions.Default,
                shape = RoundedCornerShape(10.dp),
                colors = historyFieldColors()
            )
        }

        if (invalidStartDate) {
            Text(
                text = "La fecha inicial no es válida. Usa AAAA-MM-DD.",
                color = Red,
                fontSize = 11.sp
            )
        }

        if (invalidEndDate) {
            Text(
                text = "La fecha final no es válida. Usa AAAA-MM-DD.",
                color = Red,
                fontSize = 11.sp
            )
        }

        if (invalidDateRange) {
            Text(
                text = "La fecha inicial no puede ser posterior a la final.",
                color = Red,
                fontSize = 11.sp
            )
        }

        // ==================================
        // BOTONES DE FILTROS
        // ==================================

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            TextButton(
                onClick = {
                    searchText = ""
                    selectedStatus = "TODOS"
                    startDate = ""
                    endDate = ""
                    expandedQuoteId = null
                }
            ) {
                Text(
                    text = "Limpiar filtros",
                    color = GoldLight,
                    fontSize = 12.sp
                )
            }

            TextButton(
                onClick = {
                    loadQuotes()
                },
                enabled = !isLoading
            ) {
                Text(
                    text = "↻ Actualizar",
                    color = GoldLight,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // ==================================
        // LISTADO DE RESULTADOS
        // ==================================

        when {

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
                        fontSize = 13.sp
                    )
                }
            }

            hasInvalidDates -> {

                Text(
                    text = "Corrige las fechas para consultar los resultados.",
                    color = Red,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.weight(1f))
            }

            filteredQuotes.isEmpty() -> {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {

                    Text(
                        text = "No encontramos cotizaciones.",
                        color = White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(7.dp))

                    Text(
                        text = "Prueba con otro nombre, número, estado o periodo.",
                        color = Gray,
                        fontSize = 13.sp
                    )
                }
            }

            else -> {

                Text(
                    text = "${filteredQuotes.size} de ${quotes.size} cotización(es)",
                    color = GoldLight,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {

                    items(
                        items = filteredQuotes,
                        key = { it.id }
                    ) { quote ->

                        QuoteHistoryCard(
                            quote = quote,
                            expanded = expandedQuoteId == quote.id,
                            onToggle = {
                                expandedQuoteId =
                                    if (expandedQuoteId == quote.id) null else quote.id
                            },
                            onSharePdf = {
                                try {
                                    QuotePdfGenerator.shareQuote(context, quote)
                                } catch (exception: Exception) {
                                    Toast.makeText(
                                        context,
                                        "No se pudo generar el PDF: ${exception.localizedMessage ?: "Error desconocido"}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// TARJETA DE COTIZACIÓN
// ==========================================

@Composable
private fun QuoteHistoryCard(
    quote: QuoteHistoryItem,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSharePdf: () -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {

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

            Spacer(modifier = Modifier.height(9.dp))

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
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(onClick = onToggle) {

                Text(
                    text = if (expanded) {
                        "Ocultar materiales ▲"
                    } else {
                        "Consultar materiales ▼"
                    },
                    color = GoldLight
                )
            }

            Button(
                onClick = onSharePdf,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy
                )
            ) {
                Text("Compartir PDF", fontWeight = FontWeight.Bold)
            }

            if (expanded) {

                Spacer(modifier = Modifier.height(5.dp))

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
                                    moneyText(item.unitTotal, quote.currency)
                                }",
                                color = GoldLight,
                                fontSize = 12.sp
                            )

                            Text(
                                text = "Importe: ${
                                    moneyText(item.lineTotal, quote.currency)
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
// COLORES DE CAMPOS
// ==========================================

@Composable
private fun historyFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = White,
        unfocusedTextColor = White,
        focusedLabelColor = GoldLight,
        unfocusedLabelColor = Gray,
        cursorColor = Gold,
        focusedBorderColor = Gold,
        unfocusedBorderColor = Color(0xFF435365),
        focusedContainerColor = CardColor,
        unfocusedContainerColor = CardColor
    )

// ==========================================
// CONVERTIR FECHA AAAA-MM-DD A TIMESTAMP
// ==========================================

private fun parseIsoDate(value: String): Long? {

    if (value.isBlank()) return null

    return try {

        val formatter = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).apply {
            isLenient = false
        }

        val parsed = formatter.parse(value) ?: return null

        // Comprobar que la fecha sea exactamente válida.
        if (formatter.format(parsed) != value) {
            return null
        }

        parsed.time

    } catch (_: Exception) {
        null
    }
}

// ==========================================
// INICIO DEL DÍA SIGUIENTE
// ==========================================

private fun nextDayStart(timestamp: Long): Long {

    return Calendar.getInstance().apply {
        timeInMillis = timestamp
        add(Calendar.DAY_OF_MONTH, 1)
    }.timeInMillis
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
// FORMATO MONETARIO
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
        "TODOS" -> "Todos"
        "DRAFT" -> "Borrador"
        "SENT" -> "Enviada"
        "ACCEPTED" -> "Aceptada"
        "REJECTED" -> "Rechazada"
        "CANCELLED" -> "Cancelada"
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
