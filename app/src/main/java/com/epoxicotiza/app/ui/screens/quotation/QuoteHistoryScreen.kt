package com.epoxicotiza.app.ui.screens.quotation

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.epoxicotiza.app.data.quotes.QuoteHistoryRepository
import com.epoxicotiza.app.data.quotes.QuotePdfGenerator
import com.epoxicotiza.app.data.quotes.QuoteStatusChange
import com.epoxicotiza.app.data.quotes.QuoteTrackingRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --------------------------------------------------
// PALETA COVERCRETE
// --------------------------------------------------

private val Navy = Color(0xFF071321)
private val NavyCard = Color(0xFF102235)
private val Gold = Color(0xFFDDAA35)
private val White = Color(0xFFFFFFFF)
private val GrayText = Color(0xFFB9C3CE)

// --------------------------------------------------
// PANTALLA PRINCIPAL
// --------------------------------------------------

@Composable
fun QuoteHistoryScreen(
    onBackClick: () -> Unit = {},
    onViewDetail: (QuoteHistoryItem) -> Unit = {}
) {
    val context = LocalContext.current

    var quotes by remember {
        mutableStateOf<List<QuoteHistoryItem>>(emptyList())
    }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    var searchText by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("TODOS") }

    var expandedQuoteId by remember {
        mutableStateOf<String?>(null)
    }

    var selectedQuote by remember {
        mutableStateOf<QuoteHistoryItem?>(null)
    }

    var showStatusDialog by remember { mutableStateOf(false) }
    var isUpdatingStatus by remember { mutableStateOf(false) }

    // Permisos y eliminación de cotizaciones
    var isAdmin by remember { mutableStateOf(false) }
    var quoteToDelete by remember { mutableStateOf<QuoteHistoryItem?>(null) }
    var isDeletingQuote by remember { mutableStateOf(false) }

    var historyQuoteId by remember {
        mutableStateOf<String?>(null)
    }

    var statusHistory by remember {
        mutableStateOf<List<QuoteStatusChange>>(emptyList())
    }

    var isLoadingHistory by remember {
        mutableStateOf(false)
    }

    fun loadQuotes() {
        isLoading = true
        errorMessage = ""

        QuoteHistoryRepository.getQuotes(
            onSuccess = { result ->
                quotes = result
                isLoading = false
            },
            onError = { exception ->
                isLoading = false
                errorMessage = exception.message
                    ?: "No se pudieron cargar las cotizaciones."
            }
        )
    }

    LaunchedEffect(Unit) {
        loadQuotes()

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            FirebaseFirestore.getInstance("default")
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener { document ->
                    isAdmin = document.getString("role") == "admin"
                }
                .addOnFailureListener {
                    isAdmin = false
                }
        }
    }

    val statuses = listOf(
        "TODOS",
        "DRAFT",
        "SENT",
        "IN_REVIEW",
        "ACCEPTED",
        "REJECTED",
        "CANCELLED"
    )

    val filteredQuotes = quotes.filter { quote ->

        val matchesSearch =
            quote.customerName.contains(searchText, ignoreCase = true) ||
                    quote.quoteNumber.contains(searchText, ignoreCase = true) ||
                    quote.projectName.contains(searchText, ignoreCase = true)

        val matchesStatus =
            selectedFilter == "TODOS" ||
                    quote.status == selectedFilter

        matchesSearch && matchesStatus
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .padding(16.dp)
    ) {

        // ENCABEZADO

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onBackClick,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = Gold
                )
            ) {
                Text("← Volver")
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Historial de cotizaciones",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = White
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // BUSCADOR

        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Buscar cotización o cliente")
            },
            placeholder = {
                Text(
                    "Número, cliente o proyecto",
                    color = GrayText
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = White,
                unfocusedTextColor = White,
                focusedBorderColor = Gold,
                unfocusedBorderColor = Gold,
                focusedLabelColor = Gold,
                unfocusedLabelColor = GrayText,
                cursorColor = Gold
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        // FILTROS

        Text(
            text = "FILTRAR POR ESTADO",
            fontWeight = FontWeight.Bold,
            color = Gold,
            style = MaterialTheme.typography.labelLarge
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            statuses.forEach { status ->

                FilterChip(
                    selected = selectedFilter == status,
                    onClick = {
                        selectedFilter = status
                    },
                    label = {
                        Text(statusLabel(status))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Gold,
                        selectedLabelColor = Navy,
                        containerColor = NavyCard,
                        labelColor = White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedFilter == status,
                        borderColor = Gold,
                        selectedBorderColor = Gold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CONTENIDO

        when {

            isLoading -> {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Gold
                    )
                }
            }

            errorMessage.isNotBlank() -> {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        errorMessage,
                        color = White
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { loadQuotes() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold,
                            contentColor = Navy
                        )
                    ) {
                        Text("Reintentar")
                    }
                }
            }

            filteredQuotes.isEmpty() -> {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No se encontraron cotizaciones.",
                        color = GrayText
                    )
                }
            }

            else -> {

                Text(
                    text = "${filteredQuotes.size} cotización(es)",
                    color = GrayText,
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = filteredQuotes,
                        key = { it.id }
                    ) { quote ->

                        QuoteHistoryCard(
                            quote = quote,
                            isAdmin = isAdmin,
                            expanded = expandedQuoteId == quote.id,
                            onDeleteClick = {
                                if (
                                    isAdmin &&
                                    quote.status in listOf("DRAFT", "CANCELLED")
                                ) {
                                    quoteToDelete = quote
                                }
                            },

                            history = if (historyQuoteId == quote.id) {
                                statusHistory
                            } else {
                                emptyList()
                            },

                            isLoadingHistory =
                                isLoadingHistory &&
                                        historyQuoteId == quote.id,

                            onExpandClick = {
                                expandedQuoteId =
                                    if (expandedQuoteId == quote.id) {
                                        null
                                    } else {
                                        quote.id
                                    }
                            },

                            // NUEVA NAVEGACIÓN AL DETALLE
                            onViewDetail = {
                                onViewDetail(quote)
                            },

                            onChangeStatus = {
                                selectedQuote = quote
                                showStatusDialog = true
                            },

                            onSharePdf = {
                                try {
                                    QuotePdfGenerator.shareQuote(
                                        context,
                                        quote
                                    )
                                } catch (exception: Exception) {
                                    Toast.makeText(
                                        context,
                                        exception.message
                                            ?: "No se pudo generar el PDF.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },

                            onShowHistory = {
                                historyQuoteId = quote.id
                                isLoadingHistory = true
                                statusHistory = emptyList()

                                QuoteTrackingRepository.getStatusHistory(
                                    quoteId = quote.id,

                                    onSuccess = { result ->
                                        statusHistory = result
                                        isLoadingHistory = false
                                    },

                                    onError = { exception ->
                                        isLoadingHistory = false

                                        Toast.makeText(
                                            context,
                                            exception.message
                                                ?: "No se pudo consultar el historial.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // CONFIRMACION PARA ELIMINAR COTIZACION

    if (quoteToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingQuote) quoteToDelete = null
            },
            containerColor = NavyCard,
            titleContentColor = Gold,
            textContentColor = White,
            title = {
                Text("Eliminar cotización", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "¿Seguro que deseas eliminar la cotización " +
                            "${quoteToDelete!!.quoteNumber}? Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val quote = quoteToDelete ?: return@Button
                        isDeletingQuote = true

                        QuoteHistoryRepository.deleteQuote(
                            quoteId = quote.id,
                            onSuccess = {
                                isDeletingQuote = false
                                quoteToDelete = null
                                Toast.makeText(
                                    context,
                                    "Cotización eliminada correctamente.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                loadQuotes()
                            },
                            onError = { exception ->
                                isDeletingQuote = false
                                Toast.makeText(
                                    context,
                                    exception.message
                                        ?: "No se pudo eliminar la cotización.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    },
                    enabled = !isDeletingQuote,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB3261E),
                        contentColor = White
                    )
                ) {
                    if (isDeletingQuote) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Eliminar")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { quoteToDelete = null },
                    enabled = !isDeletingQuote,
                    colors = ButtonDefaults.textButtonColors(contentColor = Gold)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // DIALOGO PARA CAMBIAR ESTADO

    if (showStatusDialog && selectedQuote != null) {

        StatusChangeDialog(
            currentStatus = selectedQuote!!.status,
            isSaving = isUpdatingStatus,

            onDismiss = {
                if (!isUpdatingStatus) {
                    showStatusDialog = false
                    selectedQuote = null
                }
            },

            onConfirm = { newStatus, note ->

                isUpdatingStatus = true

                QuoteTrackingRepository.updateStatus(
                    quoteId = selectedQuote!!.id,
                    newStatus = newStatus,
                    note = note,

                    onSuccess = {
                        isUpdatingStatus = false
                        showStatusDialog = false
                        selectedQuote = null

                        Toast.makeText(
                            context,
                            "Estado actualizado correctamente.",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadQuotes()
                    },

                    onError = { exception ->
                        isUpdatingStatus = false

                        Toast.makeText(
                            context,
                            exception.message
                                ?: "No se pudo actualizar el estado.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
        )
    }
}

// --------------------------------------------------
// TARJETA DE COTIZACIÓN
// --------------------------------------------------

@Composable
private fun QuoteHistoryCard(
    quote: QuoteHistoryItem,
    isAdmin: Boolean,
    onDeleteClick: () -> Unit,
    expanded: Boolean,
    history: List<QuoteStatusChange>,
    isLoadingHistory: Boolean,
    onExpandClick: () -> Unit,
    onViewDetail: () -> Unit,
    onChangeStatus: () -> Unit,
    onSharePdf: () -> Unit,
    onShowHistory: () -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = NavyCard
        ),
        border = BorderStroke(
            1.dp,
            Gold
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = "Cotización ${quote.quoteNumber}",
                        fontWeight = FontWeight.Bold,
                        color = Gold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        quote.customerName,
                        fontWeight = FontWeight.SemiBold,
                        color = White
                    )

                    Text(
                        quote.projectName,
                        color = GrayText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                StatusBadge(quote.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "Teléfono: ${quote.phone}",
                color = White
            )

            Text(
                "Fecha: ${formatQuoteDate(quote.createdAtMillis)}",
                color = GrayText
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Total: ${formatMoney(quote.total, quote.currency)}",
                fontWeight = FontWeight.Bold,
                color = Gold,
                style = MaterialTheme.typography.titleLarge
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Gold.copy(alpha = 0.4f)
            )

            // BOTONES PRINCIPALES

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                OutlinedButton(
                    onClick = onExpandClick,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Gold),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Gold
                    )
                ) {
                    Text(
                        if (expanded) "Ocultar" else "Detalles"
                    )
                }

                Button(
                    onClick = onSharePdf,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold,
                        contentColor = Navy
                    )
                ) {
                    Text(
                        "Compartir PDF",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // NUEVO BOTÓN: VER COTIZACIÓN COMPLETA

            OutlinedButton(
                onClick = onViewDetail,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Gold),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Gold
                )
            ) {
                Text(
                    "Ver cotización completa",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onChangeStatus,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Gold),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = White
                )
            ) {
                Text("Actualizar estado")
            }

            OutlinedButton(
                onClick = onShowHistory,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(
                    1.dp,
                    Gold.copy(alpha = 0.6f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Gold
                )
            ) {
                Text("Consultar historial de cambios")
            }

            // ELIMINAR: solo administrador y estados DRAFT/CANCELLED
            if (isAdmin && quote.status in listOf("DRAFT", "CANCELLED")) {
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFF8A80)
                    )
                ) {
                    Text(
                        "Eliminar cotización",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // DETALLES RÁPIDOS

            if (expanded) {

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = Gold.copy(alpha = 0.4f)
                )

                Text(
                    "INFORMACIÓN DEL PROYECTO",
                    fontWeight = FontWeight.Bold,
                    color = Gold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Domicilio: ${quote.address}",
                    color = White
                )

                Text(
                    "Atendido por: ${
                        quote.attendedBy.ifBlank { "No especificado" }
                    }",
                    color = White
                )

                Text(
                    "Superficie: ${quote.areaSquareMeters} m²",
                    color = White
                )

                Text(
                    "Lista de precios: ${quote.priceListName}",
                    color = White
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "MATERIALES",
                    fontWeight = FontWeight.Bold,
                    color = Gold
                )

                quote.items.forEach { item ->

                    Column(
                        modifier = Modifier.padding(vertical = 7.dp)
                    ) {

                        Text(
                            item.articleName,
                            fontWeight = FontWeight.SemiBold,
                            color = White
                        )

                        Text(
                            "Código: ${item.code}",
                            color = GrayText
                        )

                        Text(
                            "Cantidad: ${item.quantity}",
                            color = GrayText
                        )

                        Text(
                            "Importe: ${
                                formatMoney(item.lineTotal, quote.currency)
                            }",
                            color = White
                        )
                    }

                    HorizontalDivider(
                        color = Gold.copy(alpha = 0.2f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Subtotal: ${formatMoney(quote.subtotal, quote.currency)}",
                    color = White
                )

                Text(
                    "IVA: ${formatMoney(quote.iva, quote.currency)}",
                    color = White
                )

                Text(
                    "Total: ${formatMoney(quote.total, quote.currency)}",
                    fontWeight = FontWeight.Bold,
                    color = Gold
                )
            }

            // HISTORIAL DE MOVIMIENTOS

            if (isLoadingHistory) {

                Spacer(modifier = Modifier.height(14.dp))

                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = Gold
                )
            }

            if (history.isNotEmpty()) {

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = Gold.copy(alpha = 0.4f)
                )

                Text(
                    "HISTORIAL DE MOVIMIENTOS",
                    fontWeight = FontWeight.Bold,
                    color = Gold
                )

                history.forEach { event ->

                    Column(
                        modifier = Modifier.padding(
                            top = 12.dp,
                            bottom = 8.dp
                        )
                    ) {

                        Text(
                            statusLabel(event.status),
                            fontWeight = FontWeight.Bold,
                            color = Gold
                        )

                        Text(
                            "Usuario: ${event.changedByName}",
                            color = White
                        )

                        Text(
                            "Fecha: ${formatQuoteDate(event.createdAtMillis)}",
                            color = GrayText,
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (event.note.isNotBlank()) {

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                "Observación: ${event.note}",
                                color = White
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Gold.copy(alpha = 0.2f)
                    )
                }
            }
        }
    }
}

// --------------------------------------------------
// DIÁLOGO DE CAMBIO DE ESTADO
// --------------------------------------------------

@Composable
private fun StatusChangeDialog(
    currentStatus: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {

    var selectedStatus by remember(currentStatus) {
        mutableStateOf(currentStatus)
    }

    var note by remember {
        mutableStateOf("")
    }

    var expandedMenu by remember {
        mutableStateOf(false)
    }

    val availableStatuses =
        QuoteTrackingRepository.availableStatuses

    AlertDialog(
        onDismissRequest = onDismiss,

        containerColor = NavyCard,

        titleContentColor = Gold,
        textContentColor = White,

        title = {
            Text(
                "Actualizar cotización",
                fontWeight = FontWeight.Bold
            )
        },

        text = {

            Column(
                modifier = Modifier.verticalScroll(
                    rememberScrollState()
                )
            ) {

                Text(
                    "Estado actual: ${statusLabel(currentStatus)}",
                    color = White
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    "Nuevo estado",
                    fontWeight = FontWeight.Bold,
                    color = Gold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box {

                    OutlinedButton(
                        onClick = {
                            expandedMenu = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Gold),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = White
                        )
                    ) {
                        Text(statusLabel(selectedStatus))
                    }

                    DropdownMenu(
                        expanded = expandedMenu,
                        onDismissRequest = {
                            expandedMenu = false
                        },
                        modifier = Modifier.background(NavyCard)
                    ) {

                        availableStatuses.forEach { status ->

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        statusLabel(status),
                                        color = White
                                    )
                                },

                                onClick = {
                                    selectedStatus = status
                                    expandedMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = note,

                    onValueChange = {
                        if (it.length <= 500) {
                            note = it
                        }
                    },

                    modifier = Modifier.fillMaxWidth(),

                    label = {
                        Text("Observaciones")
                    },

                    placeholder = {
                        Text(
                            "Escribe una nota sobre el cambio",
                            color = GrayText
                        )
                    },

                    minLines = 3,
                    maxLines = 4,

                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        focusedBorderColor = Gold,
                        unfocusedBorderColor = Gold,
                        focusedLabelColor = Gold,
                        unfocusedLabelColor = GrayText,
                        cursorColor = Gold
                    )
                )
            }
        },

        confirmButton = {

            Button(
                onClick = {
                    onConfirm(selectedStatus, note)
                },

                enabled = !isSaving,

                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy
                )
            ) {

                if (isSaving) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Navy,
                        strokeWidth = 2.dp
                    )

                } else {

                    Text(
                        "Guardar",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },

        dismissButton = {

            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = Gold
                )
            ) {
                Text("Cancelar")
            }
        }
    )
}

// --------------------------------------------------
// INDICADOR DE ESTADO
// --------------------------------------------------

@Composable
private fun StatusBadge(status: String) {

    val backgroundColor = when (status) {
        "DRAFT" -> Color(0xFF394858)
        "SENT" -> Color(0xFF174A75)
        "IN_REVIEW" -> Color(0xFF765817)
        "ACCEPTED" -> Color(0xFF176B45)
        "REJECTED" -> Color(0xFF8B3030)
        "CANCELLED" -> Color(0xFF4C5158)
        else -> Navy
    }

    val textColor = when (status) {
        "IN_REVIEW" -> Gold
        else -> White
    }

    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(20.dp)
    ) {

        Text(
            text = statusLabel(status),

            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 6.dp
            ),

            color = textColor,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

// --------------------------------------------------
// FUNCIONES AUXILIARES
// --------------------------------------------------

private fun statusLabel(status: String): String {

    return when (status) {
        "TODOS" -> "Todos"
        "DRAFT" -> "Borrador"
        "SENT" -> "Enviada"
        "IN_REVIEW" -> "En revisión"
        "ACCEPTED" -> "Aceptada"
        "REJECTED" -> "Rechazada"
        "CANCELLED" -> "Cancelada"
        else -> status
    }
}

private fun formatQuoteDate(timestamp: Long): String {

    if (timestamp <= 0L) {
        return "Fecha no disponible"
    }

    val formatter = SimpleDateFormat(
        "dd/MM/yyyy HH:mm",
        Locale("es", "MX")
    )

    return formatter.format(Date(timestamp))
}

private fun formatMoney(
    amount: Double,
    currency: String
): String {

    return try {

        val formatter = java.text.NumberFormat
            .getCurrencyInstance(Locale("es", "MX"))

        formatter.currency = java.util.Currency.getInstance(
            if (currency == "USD") "USD" else "MXN"
        )

        formatter.format(amount)

    } catch (_: Exception) {

        "$amount $currency"
    }
}

