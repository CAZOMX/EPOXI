
package com.epoxicotiza.app.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.epoxicotiza.app.data.admin.AdminDashboardData
import com.epoxicotiza.app.data.admin.AdminDashboardQuote
import com.epoxicotiza.app.data.admin.AdminDashboardRepository
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Currency

private val AdminNavy = Color(0xFF071321)
private val AdminCard = Color(0xFF102235)
private val AdminGold = Color(0xFFDDAA35)
private val AdminWhite = Color.White
private val AdminGray = Color(0xFFB9C3CE)
private val AdminGreen = Color(0xFF65D69B)
private val AdminRed = Color(0xFFFF7777)

@Composable
fun AdminDashboardScreen(
    onBackClick: () -> Unit
) {
    var dashboard by remember {
        mutableStateOf<AdminDashboardData?>(null)
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

    fun loadData() {
        isLoading = true
        errorMessage = ""

        AdminDashboardRepository.loadDashboard(
            onSuccess = {
                dashboard = it
                isLoading = false
            },
            onError = {
                errorMessage = it.message
                    ?: "No se pudo cargar el panel."
                isLoading = false
            }
        )
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminNavy)
            .padding(16.dp)
    ) {

        // ENCABEZADO

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBackClick) {
                Text("← Volver", color = AdminGold)
            }

            TextButton(
                onClick = { loadData() },
                enabled = !isLoading
            ) {
                Text("↻ Actualizar", color = AdminGold)
            }
        }

        Text(
            text = "Panel administrativo",
            color = AdminWhite,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Resumen general de COVERCRETE",
            color = AdminGray,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {

            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AdminGold)
                }
            }

            errorMessage.isNotBlank() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        errorMessage,
                        color = AdminWhite
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { loadData() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminGold,
                            contentColor = AdminNavy
                        )
                    ) {
                        Text("Reintentar")
                    }
                }
            }

            dashboard != null -> {

                val data = dashboard!!

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    // TOTAL DE COTIZACIONES

                    item {
                        MetricCard(
                            title = "TOTAL DE COTIZACIONES",
                            value = data.totalQuotes.toString(),
                            description = "Documentos históricos registrados"
                        )
                    }

                    // ESTADOS

                    item {
                        SectionTitle("ESTADO DE LAS COTIZACIONES")
                    }

                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            StatusMetric(
                                "Borradores",
                                data.statusCounts["DRAFT"] ?: 0,
                                AdminGray
                            )

                            StatusMetric(
                                "Enviadas",
                                data.statusCounts["SENT"] ?: 0,
                                Color(0xFF64B5F6)
                            )

                            StatusMetric(
                                "En revisión",
                                data.statusCounts["IN_REVIEW"] ?: 0,
                                AdminGold
                            )

                            StatusMetric(
                                "Aceptadas",
                                data.statusCounts["ACCEPTED"] ?: 0,
                                AdminGreen
                            )

                            StatusMetric(
                                "Rechazadas",
                                data.statusCounts["REJECTED"] ?: 0,
                                AdminRed
                            )

                            StatusMetric(
                                "Canceladas",
                                data.statusCounts["CANCELLED"] ?: 0,
                                Color(0xFF9E9E9E)
                            )
                        }
                    }

                    // RESUMEN COMERCIAL

                    item {
                        SectionTitle("RESUMEN COMERCIAL")
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = AdminCard
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "Importes históricos por moneda",
                                    color = AdminWhite,
                                    fontWeight = FontWeight.Bold
                                )

                                if (data.totalsByCurrency.isEmpty()) {
                                    Text(
                                        "Todavía no hay importes registrados.",
                                        color = AdminGray
                                    )
                                } else {
                                    data.totalsByCurrency
                                        .toSortedMap()
                                        .forEach { (currency, amount) ->

                                            Column {
                                                Text(
                                                    currency,
                                                    color = AdminGold,
                                                    fontWeight = FontWeight.Bold
                                                )

                                                Text(
                                                    formatAdminMoney(amount, currency),
                                                    color = AdminWhite,
                                                    style = MaterialTheme.typography.titleLarge
                                                )
                                            }
                                        }
                                }

                                Text(
                                    "Los importes incluyen todas las cotizaciones, independientemente de su estatus. No representan ingresos cobrados.",
                                    color = AdminGray,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // ACTIVIDAD POR USUARIO

                    item {
                        SectionTitle("ACTIVIDAD POR USUARIO")
                    }

                    if (data.userActivity.isEmpty()) {
                        item {
                            Text(
                                "Todavía no hay actividad registrada.",
                                color = AdminGray
                            )
                        }
                    } else {
                        items(
                            items = data.userActivity,
                            key = { it.uid }
                        ) { user ->

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = AdminCard
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            user.displayName,
                                            color = AdminWhite,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        if (user.email.isNotBlank()) {
                                            Text(
                                                user.email,
                                                color = AdminGray,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }

                                    Text(
                                        "${user.quoteCount} cot.",
                                        color = AdminGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // COTIZACIONES RECIENTES

                    item {
                        SectionTitle("COTIZACIONES RECIENTES")
                    }

                    if (data.recentQuotes.isEmpty()) {
                        item {
                            Text(
                                "No hay cotizaciones registradas.",
                                color = AdminGray
                            )
                        }
                    } else {
                        items(
                            items = data.recentQuotes,
                            key = { it.id }
                        ) { quote ->
                            RecentQuoteCard(quote)
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            "Información de consulta. Los documentos históricos no se modifican desde este panel.",
                            color = AdminGray,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

// --------------------------------------------------
// TARJETA DE INDICADOR
// --------------------------------------------------

@Composable
private fun MetricCard(
    title: String,
    value: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AdminCard
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                title,
                color = AdminGold,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                value,
                color = AdminWhite,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                description,
                color = AdminGray,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// --------------------------------------------------
// TÍTULO DE SECCIÓN
// --------------------------------------------------

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        color = AdminGold,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium
    )
}

// --------------------------------------------------
// INDICADOR POR ESTATUS
// --------------------------------------------------

@Composable
private fun StatusMetric(
    title: String,
    count: Int,
    color: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AdminCard
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                color = AdminWhite
            )

            Text(
                count.toString(),
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// --------------------------------------------------
// COTIZACIÓN RECIENTE
// --------------------------------------------------

@Composable
private fun RecentQuoteCard(
    quote: AdminDashboardQuote
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AdminCard
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                quote.quoteNumber,
                color = AdminGold,
                fontWeight = FontWeight.Bold
            )

            Text(
                quote.customerName,
                color = AdminWhite,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                quote.projectName,
                color = AdminGray,
                style = MaterialTheme.typography.bodySmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    adminStatusLabel(quote.status),
                    color = AdminGold
                )

                Text(
                    formatAdminMoney(quote.total, quote.currency),
                    color = AdminWhite,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                formatAdminDate(quote.createdAtMillis),
                color = AdminGray,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// --------------------------------------------------
// FORMATO DE ESTATUS
// --------------------------------------------------

private fun adminStatusLabel(status: String): String {
    return when (status.uppercase()) {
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
// FORMATO DE FECHA
// --------------------------------------------------

private fun formatAdminDate(timestamp: Long): String {
    if (timestamp <= 0L) return "Fecha no disponible"

    return SimpleDateFormat(
        "dd/MM/yyyy HH:mm",
        Locale("es", "MX")
    ).format(Date(timestamp))
}

// --------------------------------------------------
// FORMATO DE MONEDA
// --------------------------------------------------

private fun formatAdminMoney(
    amount: Double,
    currency: String
): String {
    return try {
        val formatter = NumberFormat.getCurrencyInstance(
            Locale("es", "MX")
        )

        formatter.currency = Currency.getInstance(
            currency
        )

        formatter.format(amount)
    } catch (_: Exception) {
        "$amount $currency"
    }
}
