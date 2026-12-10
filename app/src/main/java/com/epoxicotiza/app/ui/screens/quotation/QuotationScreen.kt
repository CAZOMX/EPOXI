
package com.epoxicotiza.app.ui.screens.quotation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.RadioButtonDefaults

import com.epoxicotiza.app.data.clients.Client
import com.epoxicotiza.app.data.clients.ClientRepository
import com.epoxicotiza.app.ui.components.CovercreteLogo

private val Navy = Color(0xFF071321)
private val CardColor = Color(0xFF172534)
private val Gold = Color(0xFFDDAA35)
private val GoldLight = Color(0xFFF3C65B)
private val White = Color(0xFFFFFFFF)
private val Gray = Color(0xFFAAB5C0)
private val BorderGray = Color(0xFF435365)
private val Red = Color(0xFFFF7777)

enum class QuoteType {
    MATERIALS_ONLY,
    MATERIALS_AND_INSTALLATION
}

data class QuoteDraft(
    val customerName: String,
    val phone: String,
    val address: String,
    val attendedBy: String = "",
    val projectName: String,
    val areaSquareMeters: String,
    val quoteType: QuoteType
)

@Composable
fun QuotationScreen(
    onBackClick: () -> Unit = {},
    onContinueClick: (QuoteDraft) -> Unit = {}
) {

    // ======================================
    // DATOS DEL CLIENTE
    // ======================================

    var customerName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var attendedBy by rememberSaveable { mutableStateOf("") }

    // ======================================
    // INFORMACIÓN DEL PROYECTO
    // ======================================

    var projectName by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }

    var quoteTypeName by rememberSaveable {
        mutableStateOf(QuoteType.MATERIALS_ONLY.name)
    }

    val quoteType = QuoteType.valueOf(quoteTypeName)

    // ======================================
    // DIRECTORIO DE CLIENTES
    // ======================================

    var clients by remember {
        mutableStateOf<List<Client>>(emptyList())
    }

    var isLoadingClients by remember {
        mutableStateOf(false)
    }

    var clientsError by remember {
        mutableStateOf<String?>(null)
    }

    var clientsMenuExpanded by remember {
        mutableStateOf(false)
    }

    var selectedClientName by rememberSaveable {
        mutableStateOf("")
    }

    // Consultar clientes registrados al abrir la pantalla.
    LaunchedEffect(Unit) {

        isLoadingClients = true
        clientsError = null

        ClientRepository.getClients(

            onSuccess = { result ->
                clients = result
                isLoadingClients = false
            },

            onError = { exception ->
                clientsError = exception.localizedMessage
                    ?: "No se pudieron consultar los clientes."

                isLoadingClients = false
            }
        )
    }

    // ======================================
    // SELECCIONAR CLIENTE
    // ======================================

    fun selectClient(client: Client) {

        customerName = client.name
        phone = client.phone
        address = client.address

        selectedClientName = client.name

        clientsMenuExpanded = false
    }

    // ======================================
    // VALIDACIÓN
    // ======================================

    val canContinue =
        customerName.isNotBlank() &&
                phone.isNotBlank() &&
                projectName.isNotBlank() &&
                area.isNotBlank() &&
                (area.toDoubleOrNull() ?: 0.0) > 0.0

    // ======================================
    // INTERFAZ
    // ======================================

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {

        TextButton(onClick = onBackClick) {
            Text(
                text = "‹  Volver",
                color = GoldLight,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        CovercreteLogo(
            modifier = Modifier
                .fillMaxWidth()
                .height(105.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Nueva cotización",
            color = White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Registra los datos del proyecto para comenzar.",
            color = Gray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ======================================
        // 1. DATOS DEL CLIENTE
        // ======================================

        SectionTitle("1. Datos del cliente")

        Text(
            text = "Selecciona un cliente registrado o captura uno nuevo.",
            color = Gray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // BOTÓN DE CLIENTES REGISTRADOS
        Column {

            OutlinedButton(
                onClick = {
                    clientsMenuExpanded = true
                },
                enabled = !isLoadingClients && clients.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {

                Text(
                    text = when {
                        isLoadingClients ->
                            "Cargando clientes..."

                        selectedClientName.isNotBlank() ->
                            "Cliente: $selectedClientName"

                        clients.isNotEmpty() ->
                            "Seleccionar cliente registrado"

                        else ->
                            "No hay clientes registrados"
                    },
                    color = GoldLight
                )
            }

            DropdownMenu(
                expanded = clientsMenuExpanded,
                onDismissRequest = {
                    clientsMenuExpanded = false
                },
                modifier = Modifier
                    .background(CardColor)
            ) {

                clients.forEach { client ->

                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = client.name,
                                    color = White,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = client.phone,
                                    color = Gray,
                                    fontSize = 12.sp
                                )
                            }
                        },
                        onClick = {
                            selectClient(client)
                        }
                    )
                }
            }
        }

        if (clientsError != null) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = clientsError ?: "",
                color = Red,
                fontSize = 12.sp
            )
        }

        if (selectedClientName.isNotBlank()) {

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = {
                    customerName = ""
                    phone = ""
                    address = ""
                    selectedClientName = ""
                }
            ) {
                Text(
                    text = "Limpiar selección y capturar otro cliente",
                    color = GoldLight
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        QuoteInput(
            value = customerName,
            onValueChange = {
                customerName = it
                selectedClientName = ""
            },
            label = "Nombre del cliente"
        )

        Spacer(modifier = Modifier.height(12.dp))

        QuoteInput(
            value = phone,
            onValueChange = {
                phone = it
                selectedClientName = ""
            },
            label = "Teléfono",
            keyboardType = KeyboardType.Phone
        )

        Spacer(modifier = Modifier.height(12.dp))

        QuoteInput(
            value = address,
            onValueChange = {
                address = it
                selectedClientName = ""
            },
            label = "Dirección del proyecto",
            singleLine = false
        )

        Spacer(modifier = Modifier.height(12.dp))

        QuoteInput(
            value = attendedBy,
            onValueChange = { attendedBy = it },
            label = "Atención (AT'N)"
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ======================================
        // 2. INFORMACIÓN DEL PROYECTO
        // ======================================

        SectionTitle("2. Información del proyecto")

        QuoteInput(
            value = projectName,
            onValueChange = { projectName = it },
            label = "Nombre o descripción del proyecto"
        )

        Spacer(modifier = Modifier.height(12.dp))

        QuoteInput(
            value = area,
            onValueChange = { area = it },
            label = "Superficie en metros cuadrados (m²)",
            keyboardType = KeyboardType.Decimal
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ======================================
        // 3. TIPO DE COTIZACIÓN
        // ======================================

        SectionTitle("3. Tipo de cotización")

        Text(
            text = "Selecciona qué deseas incluir en este presupuesto.",
            color = Gray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        QuoteTypeCard(
            title = "Solo materiales",
            description = "Incluye únicamente los materiales necesarios para el proyecto.",
            selected = quoteType == QuoteType.MATERIALS_ONLY,
            onClick = {
                quoteTypeName = QuoteType.MATERIALS_ONLY.name
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        QuoteTypeCard(
            title = "Materiales + instalación",
            description = "Incluye materiales y el servicio de instalación.",
            selected = quoteType == QuoteType.MATERIALS_AND_INSTALLATION,
            onClick = {
                quoteTypeName =
                    QuoteType.MATERIALS_AND_INSTALLATION.name
            }
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ======================================
        // CONTINUAR
        // ======================================

        Button(
            onClick = {

                onContinueClick(
                    QuoteDraft(
                        customerName = customerName.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        attendedBy = attendedBy.trim(),
                        projectName = projectName.trim(),
                        areaSquareMeters = area.trim(),
                        quoteType = quoteType
                    )
                )
            },
            enabled = canContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Gold,
                contentColor = Navy,
                disabledContainerColor = BorderGray,
                disabledContentColor = Gray
            )
        ) {

            Text(
                text = "Continuar",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Los campos de nombre, teléfono, proyecto y superficie son obligatorios.",
            color = Gray,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}

// ==========================================
// TÍTULOS DE SECCIÓN
// ==========================================

@Composable
private fun SectionTitle(title: String) {

    Text(
        text = title,
        color = GoldLight,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(12.dp))
}

// ==========================================
// CAMPOS DE TEXTO
// ==========================================

@Composable
private fun QuoteInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true
) {

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType
        ),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = White,
            unfocusedTextColor = White,
            focusedLabelColor = GoldLight,
            unfocusedLabelColor = Gray,
            cursorColor = Gold,
            focusedBorderColor = Gold,
            unfocusedBorderColor = BorderGray,
            focusedContainerColor = CardColor,
            unfocusedContainerColor = CardColor
        )
    )
}

// ==========================================
// TARJETAS DE TIPO DE COTIZACIÓN
// ==========================================

@Composable
private fun QuoteTypeCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) Gold else BorderGray
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = Gold,
                    unselectedColor = Gray
                )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            ) {

                Text(
                    text = title,
                    color = White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = description,
                    color = Gray,
                    fontSize = 13.sp
                )
            }
        }
    }
}
