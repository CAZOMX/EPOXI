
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epoxicotiza.app.ui.components.CovercreteLogo
import com.epoxicotiza.app.ui.screens.materials.SelectedMaterial


private val Navy = Color(0xFF071321)
private val CardColor = Color(0xFF172534)
private val Gold = Color(0xFFDDAA35)
private val GoldLight = Color(0xFFF3C65B)
private val White = Color(0xFFFFFFFF)
private val Gray = Color(0xFFAAB5C0)
private val BorderGray = Color(0xFF435365)

enum class QuoteType {
    MATERIALS_ONLY,
    MATERIALS_AND_INSTALLATION
}

data class QuoteDraft(
    val customerName: String,
    val phone: String,
    val address: String,
    val projectName: String,
    val areaSquareMeters: String,
    val quoteType: QuoteType
)

@Composable
fun QuotationScreen(
    onBackClick: () -> Unit = {},
    onContinueClick: (QuoteDraft) -> Unit = {},
    selectedMaterials: List<SelectedMaterial> = emptyList()
)  {
    var customerName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var projectName by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }

    var quoteTypeName by rememberSaveable {
        mutableStateOf(QuoteType.MATERIALS_ONLY.name)
    }

    val quoteType = QuoteType.valueOf(quoteTypeName)

    val canContinue = customerName.isNotBlank() &&
            phone.isNotBlank() &&
            projectName.isNotBlank() &&
            area.isNotBlank() &&
            (area.toDoubleOrNull() ?: 0.0) > 0.0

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

        SectionTitle("1. Datos del cliente")

        QuoteInput(
            value = customerName,
            onValueChange = { customerName = it },
            label = "Nombre del cliente"
        )

        Spacer(modifier = Modifier.height(12.dp))

        QuoteInput(
            value = phone,
            onValueChange = { phone = it },
            label = "Teléfono",
            keyboardType = KeyboardType.Phone
        )

        Spacer(modifier = Modifier.height(12.dp))

        QuoteInput(
            value = address,
            onValueChange = { address = it },
            label = "Dirección del proyecto",
            singleLine = false
        )

        Spacer(modifier = Modifier.height(24.dp))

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
                quoteTypeName = QuoteType.MATERIALS_AND_INSTALLATION.name
            }
        )

        Spacer(modifier = Modifier.height(28.dp))
        Spacer(modifier = Modifier.height(24.dp))

        SectionTitle("4. Materiales seleccionados")

        if (selectedMaterials.isEmpty()) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CardColor
                ),
                border = BorderStroke(1.dp, BorderGray)
            ) {
                Text(
                    text = "Todavía no has seleccionado materiales. Continúa para elegir los productos que necesitas.",
                    color = Gray,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }

        } else {

            selectedMaterials.forEach { item ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = CardColor
                    ),
                    border = BorderStroke(1.dp, Gold)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = item.product.articleName,
                            color = White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Código: ${item.product.code}",
                            color = Gray,
                            fontSize = 13.sp
                        )

                        Text(
                            text = "Cantidad: ${item.quantity}",
                            color = GoldLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = "Total de unidades: ${selectedMaterials.sumOf { it.quantity }}",
                color = GoldLight,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Button(
            onClick = {
                onContinueClick(
                    QuoteDraft(
                        customerName = customerName.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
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
                text = if (selectedMaterials.isEmpty()) {
                    "Seleccionar materiales"
                } else {
                    "Actualizar materiales"
                },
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
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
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
                colors = androidx.compose.material3.RadioButtonDefaults.colors(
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
