
package com.epoxicotiza.app.ui.screens.quotation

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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

import com.epoxicotiza.app.data.catalog.CatalogPrice
import com.epoxicotiza.app.data.catalog.PriceRepository
import com.epoxicotiza.app.data.quotes.QuoteRepository
import com.epoxicotiza.app.data.quotes.QuoteSaveRequest
import com.epoxicotiza.app.data.quotes.QuoteLineSnapshot

import com.epoxicotiza.app.ui.screens.materials.SelectedMaterial

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

private val Navy = Color(0xFF071321)
private val CardColor = Color(0xFF172534)
private val Gold = Color(0xFFDDAA35)
private val GoldLight = Color(0xFFF3C65B)
private val White = Color.White
private val Gray = Color(0xFFAAB5C0)
private val Red = Color(0xFFFF7777)
private val Green = Color(0xFF65D69B)

@Composable
fun QuoteReviewScreen(
    draft: QuoteDraft,
    selectedMaterials: List<SelectedMaterial>,
    onEditQuoteClick: () -> Unit,
    onEditMaterialsClick: () -> Unit,
    onQuoteSavedConfirmed: () -> Unit,
    isAdmin: Boolean = false
) {

    // ======================================
    // ESTADOS DE PRECIOS
    // ======================================

    var pricesByProduct by remember {
        mutableStateOf<Map<String, CatalogPrice>>(emptyMap())
    }

    var isLoadingPrices by remember {
        mutableStateOf(false)
    }

    var priceError by remember {
        mutableStateOf<String?>(null)
    }

    // ======================================
    // ESTADOS DE GUARDADO
    // ======================================

    var isSavingQuote by remember {
        mutableStateOf(false)
    }

    var savedQuoteNumber by remember {
        mutableStateOf<String?>(null)
    }

    var saveError by remember {
        mutableStateOf<String?>(null)
    }

    // ======================================
    // CONSULTAR PRECIOS EN FIREBASE
    // ======================================

    val productIds = selectedMaterials
        .map { it.product.id }
        .distinct()
        .sorted()

    LaunchedEffect(productIds) {

        if (productIds.isEmpty()) {

            pricesByProduct = emptyMap()
            priceError = null
            isLoadingPrices = false

        } else {

            isLoadingPrices = true
            priceError = null
            pricesByProduct = emptyMap()

            PriceRepository.getPricesForProducts(
                productIds = productIds,

                onSuccess = { result ->
                    pricesByProduct = result
                    isLoadingPrices = false
                },

                onError = { exception ->
                    priceError = exception.localizedMessage
                        ?: "No se pudieron consultar los precios."

                    isLoadingPrices = false
                }
            )
        }
    }

    // ======================================
    // IDENTIFICAR PRECIOS
    // ======================================

    val pricedMaterials = selectedMaterials.mapNotNull { item ->

        val price = pricesByProduct[item.product.id]

        if (price != null) {
            item to price
        } else {
            null
        }
    }

    val missingPrices =
        selectedMaterials.size - pricedMaterials.size

    val priceList = pricedMaterials.firstOrNull()?.second

    val hasOnePriceList =
        pricedMaterials.map { it.second.priceListId }
            .distinct()
            .size <= 1

    val hasOneCurrency =
        pricedMaterials.map { it.second.currency }
            .distinct()
            .size <= 1

    val currency = priceList?.currency ?: "MXN"

    // ======================================
    // CALCULAR IMPORTES
    // ======================================

    val subtotal = pricedMaterials.fold(BigDecimal.ZERO) {
            sum, pair ->

        sum.add(
            multiplyMoney(
                pair.second.listPrice,
                pair.first.quantity
            )
        )
    }.setScale(2, RoundingMode.HALF_UP)

    val totalIva = pricedMaterials.fold(BigDecimal.ZERO) {
            sum, pair ->

        sum.add(
            multiplyMoney(
                pair.second.iva,
                pair.first.quantity
            )
        )
    }.setScale(2, RoundingMode.HALF_UP)

    val total = pricedMaterials.fold(BigDecimal.ZERO) {
            sum, pair ->

        sum.add(
            multiplyMoney(
                pair.second.total,
                pair.first.quantity
            )
        )
    }.setScale(2, RoundingMode.HALF_UP)

    val totalUnits = selectedMaterials.sumOf {
        it.quantity
    }

    // Descuento editable: usuarios normales hasta 20%; administradores sin límite.
    var discountInput by remember { mutableStateOf("0") }
    val enteredDiscount = discountInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val maximumDiscount = if (isAdmin) BigDecimal("100") else BigDecimal("20")
    val discountPercent = enteredDiscount.coerceIn(BigDecimal.ZERO, maximumDiscount)
    val discountAmount = subtotal.multiply(discountPercent)
        .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    val discountedSubtotal = subtotal.subtract(discountAmount)
        .setScale(2, RoundingMode.HALF_UP)
    // El IVA se reduce en la misma proporción que la base gravable.
    val discountedIva = totalIva.multiply(
        BigDecimal("100").subtract(discountPercent)
    ).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    val finalTotal = discountedSubtotal.add(discountedIva)
        .setScale(2, RoundingMode.HALF_UP)


    // ======================================
    // VALIDACIONES
    // ======================================

    val canSaveQuote =
        selectedMaterials.isNotEmpty() &&
                !isLoadingPrices &&
                priceError == null &&
                missingPrices == 0 &&
                priceList != null &&
                hasOnePriceList &&
                hasOneCurrency &&
                !isSavingQuote &&
                savedQuoteNumber == null

    val quoteTypeText = when (draft.quoteType) {

        QuoteType.MATERIALS_ONLY ->
            "Solo materiales"

        QuoteType.MATERIALS_AND_INSTALLATION ->
            "Materiales + instalación"
    }

    // ======================================
    // GUARDAR COTIZACIÓN
    // ======================================

    fun saveCurrentQuote() {

        val currentPriceList = priceList ?: return

        if (!canSaveQuote) return

        val quoteLines = selectedMaterials.map { item ->

            val price = pricesByProduct[item.product.id]
                ?: return

            QuoteLineSnapshot(
                productId = item.product.id,
                kitId = item.product.kitId,
                code = item.product.code,
                articleName = item.product.articleName,
                description = item.product.description,
                quantity = item.quantity,
                unitListPrice = price.listPrice,
                unitIva = price.iva,
                unitTotal = price.total
            )
        }

        val request = QuoteSaveRequest(

            customerName = draft.customerName,
            phone = draft.phone,
            address = draft.address,
            attendedBy = draft.attendedBy,

            projectName = draft.projectName,

            areaSquareMeters =
                draft.areaSquareMeters.toDoubleOrNull() ?: 0.0,

            quoteType = draft.quoteType.name,

            priceListId = currentPriceList.priceListId,
            priceListName = currentPriceList.priceListName,
            priceListValidFrom = currentPriceList.validFrom,

            currency = currentPriceList.currency,

            installationIncluded =
                draft.quoteType ==
                        QuoteType.MATERIALS_AND_INSTALLATION,

            items = quoteLines,
            discountPercent = discountPercent.toDouble()
        )

        isSavingQuote = true
        saveError = null

        try {
            isSavingQuote = true
            saveError = null

            QuoteRepository.saveQuote(
                request = request,

                onSuccess = { result ->
                    isSavingQuote = false
                    savedQuoteNumber = result.quoteNumber
                    saveError = null
                },

                onError = { exception ->
                    isSavingQuote = false

                    saveError = exception.message
                        ?: "Error desconocido al guardar."

                    android.util.Log.e(
                        "COVERCRETE_SAVE",
                        "Error al guardar cotización",
                        exception
                    )
                }
            )

        } catch (exception: Exception) {
            isSavingQuote = false

            saveError = exception.message
                ?: "Error inesperado al guardar."

            android.util.Log.e(
                "COVERCRETE_SAVE",
                "Excepción al iniciar guardado",
                exception
            )
        }
    }

    // ======================================
    // INTERFAZ
    // ======================================

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .padding(20.dp)
    ) {

        TextButton(onClick = onEditQuoteClick) {
            Text(
                text = "‹  Editar datos",
                color = GoldLight,
                fontSize = 16.sp
            )
        }

        Text(
            text = "Revisión de cotización",
            color = White,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Verifica la información antes de guardar.",
            color = Gray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // DATOS DEL CLIENTE
            item {

                ReviewSection(title = "Datos del cliente") {

                    ReviewField("Cliente", draft.customerName)

                    ReviewField("Teléfono", draft.phone)

                    ReviewField(
                        "Dirección",
                        draft.address.ifBlank {
                            "No especificada"
                        }
                    )

                    ReviewField(
                        "Atención (AT'N)",
                        draft.attendedBy.ifBlank {
                            "No especificada"
                        }
                    )
                }
            }

            // INFORMACIÓN DEL PROYECTO
            item {

                ReviewSection(title = "Información del proyecto") {

                    ReviewField("Proyecto", draft.projectName)

                    ReviewField(
                        "Superficie",
                        "${draft.areaSquareMeters} m²"
                    )

                    ReviewField(
                        "Tipo de cotización",
                        quoteTypeText
                    )
                }
            }

            // ENCABEZADO DE MATERIALES
            item {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(
                        text = "Materiales seleccionados",
                        color = GoldLight,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(onClick = onEditMaterialsClick) {

                        Text(
                            text = "Editar",
                            color = GoldLight
                        )
                    }
                }
            }

            if (selectedMaterials.isEmpty()) {

                item {

                    Text(
                        text = "No hay materiales seleccionados.",
                        color = Gray
                    )
                }

            } else {

                // PRODUCTOS
                items(
                    items = selectedMaterials,
                    key = { it.product.id }
                ) { item ->

                    val price = pricesByProduct[item.product.id]

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = CardColor
                        )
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

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = "Código: ${item.product.code}",
                                color = Gray,
                                fontSize = 13.sp
                            )

                            if (item.product.description.isNotBlank()) {

                                Text(
                                    text = item.product.description,
                                    color = Gray,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Cantidad: ${item.quantity}",
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            when {

                                isLoadingPrices -> {

                                    Text(
                                        text = "Consultando precio...",
                                        color = Gray
                                    )
                                }

                                price != null -> {

                                    ReviewField(
                                        "Precio unitario sin IVA",
                                        moneyText(
                                            BigDecimal.valueOf(
                                                price.listPrice
                                            ),
                                            price.currency
                                        )
                                    )

                                    ReviewField(
                                        "IVA unitario",
                                        moneyText(
                                            BigDecimal.valueOf(
                                                price.iva
                                            ),
                                            price.currency
                                        )
                                    )

                                    ReviewField(
                                        "Total unitario",
                                        moneyText(
                                            BigDecimal.valueOf(
                                                price.total
                                            ),
                                            price.currency
                                        )
                                    )

                                    ReviewField(
                                        "Importe de la línea",
                                        moneyText(
                                            multiplyMoney(
                                                price.total,
                                                item.quantity
                                            ),
                                            price.currency
                                        )
                                    )
                                }

                                else -> {

                                    Text(
                                        text = "Sin precio registrado. No se podrá guardar la cotización hasta asignarle un precio.",
                                        color = Red,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // CANTIDADES
                item {

                    ReviewSection(
                        title = "Resumen de cantidades"
                    ) {

                        ReviewField(
                            "Productos diferentes",
                            selectedMaterials.size.toString()
                        )

                        ReviewField(
                            "Total de unidades",
                            totalUnits.toString()
                        )
                    }
                }
            }

            // ESTADO DE PRECIOS
            if (priceError != null) {

                item {

                    ReviewSection(
                        title = "Error de consulta"
                    ) {

                        Text(
                            text = priceError ?: "",
                            color = Red,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // RESUMEN ECONÓMICO
            if (
                !isLoadingPrices &&
                priceError == null &&
                selectedMaterials.isNotEmpty()
            ) {

                item {

                    ReviewSection(
                        title = "Resumen de importes"
                    ) {

                        if (priceList != null) {

                            ReviewField(
                                "Lista de precios",
                                priceList.priceListName
                            )

                            ReviewField(
                                "Vigencia",
                                priceList.validFrom
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Text(
                            text = if (isAdmin) "Descuento (%) · Administrador (hasta 100%)" else "Descuento (%) · Máximo 20%",
                            color = GoldLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = discountInput,
                            onValueChange = { value ->
                                val normalized = value.replace(',', '.')
                                if (normalized.isBlank() || normalized.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) {
                                    val requested = normalized.toBigDecimalOrNull()
                                    discountInput = if (!isAdmin && requested != null && requested > BigDecimal("20")) {
                                        "20"
                                    } else if (isAdmin && requested != null && requested > BigDecimal("100")) {
                                        "100"
                                    } else {
                                        normalized
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Porcentaje de descuento") },
                            suffix = { Text("%") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = White,
                                unfocusedTextColor = White,
                                focusedBorderColor = Gold,
                                unfocusedBorderColor = Gray,
                                focusedLabelColor = GoldLight,
                                unfocusedLabelColor = Gray,
                                cursorColor = Gold
                            )
                        )
                        if (!isAdmin && enteredDiscount > BigDecimal("20")) {
                            Text("El descuento máximo permitido para tu cuenta es 20%.", color = Red, fontSize = 12.sp)
                        }
                        ReviewField("Subtotal de materiales", moneyText(subtotal, currency))
                        ReviewField("Descuento (${discountPercent.stripTrailingZeros().toPlainString()}%)", "- ${moneyText(discountAmount, currency)}")
                        ReviewField("Subtotal con descuento", moneyText(discountedSubtotal, currency))
                        ReviewField("IVA después del descuento", moneyText(discountedIva, currency))
                        ReviewField(
                            if (draft.quoteType == QuoteType.MATERIALS_AND_INSTALLATION) "Total de materiales" else "TOTAL A PAGAR",
                            moneyText(finalTotal, currency)
                        )

                        if (missingPrices > 0) {

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "$missingPrices producto(s) sin precio. El importe mostrado es parcial.",
                                color = Red,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!hasOnePriceList || !hasOneCurrency) {

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Los materiales tienen listas o monedas diferentes. No se permite guardar una cotización con importes mezclados.",
                                color = Red,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // AVISO DE INSTALACIÓN
            if (
                draft.quoteType ==
                QuoteType.MATERIALS_AND_INSTALLATION
            ) {

                item {

                    ReviewSection(
                        title = "Servicio de instalación"
                    ) {

                        Text(
                            text = "El costo de instalación todavía no está configurado. La cotización se guardará como borrador y el total registrado corresponderá únicamente a los materiales.",
                            color = GoldLight,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // ERROR DE GUARDADO
            if (saveError != null) {

                item {

                    Text(
                        text = saveError ?: "",
                        color = Red,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // CONFIRMACIÓN DE GUARDADO
        if (savedQuoteNumber != null) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CardColor
                )
            ) {

                Column(
                    modifier = Modifier.padding(14.dp)
                ) {

                    Text(
                        text = "¡Cotización guardada!",
                        color = Green,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = savedQuoteNumber ?: "",
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "La copia de los precios quedó almacenada en Firebase.",
                        color = Gray,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onQuoteSavedConfirmed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold,
                            contentColor = Navy
                        )
                    ) {
                        Text(
                            text = "Confirmar y volver al inicio",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

        } else {

            // BOTÓN GUARDAR
            Button(
                onClick = {
                    saveCurrentQuote()
                },
                enabled = canSaveQuote,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy,
                    disabledContainerColor = Color(0xFF435365),
                    disabledContentColor = Gray
                )
            ) {

                if (isSavingQuote) {

                    CircularProgressIndicator(
                        color = Navy,
                        modifier = Modifier.height(22.dp),
                        strokeWidth = 2.dp
                    )

                    Spacer(modifier = Modifier.padding(4.dp))

                    Text("Guardando cotización...")

                } else {

                    Text(
                        text = "Guardar cotización",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                if (saveError != null) {
                    Text(
                        text = "Error al guardar: ${saveError}",
                        color = Red,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // EDITAR MATERIALES
        OutlinedButton(
            onClick = onEditMaterialsClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {

            Text(
                text = "Modificar materiales",
                color = GoldLight,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==========================================
// OPERACIONES MONETARIAS
// ==========================================

private fun multiplyMoney(
    unitPrice: Double,
    quantity: Int
): BigDecimal {

    return BigDecimal.valueOf(unitPrice)
        .multiply(
            BigDecimal.valueOf(quantity.toLong())
        )
        .setScale(2, RoundingMode.HALF_UP)
}

private fun moneyText(
    amount: BigDecimal,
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
// COMPONENTES VISUALES
// ==========================================

@Composable
private fun ReviewSection(
    title: String,
    content: @Composable () -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {

            Text(
                text = title,
                color = GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            content()
        }
    }
}

@Composable
private fun ReviewField(
    label: String,
    value: String
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {

        Text(
            text = label,
            color = Gray,
            fontSize = 12.sp
        )

        Text(
            text = value,
            color = White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

