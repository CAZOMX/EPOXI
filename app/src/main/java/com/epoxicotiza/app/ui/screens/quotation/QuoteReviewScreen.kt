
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
import com.epoxicotiza.app.data.catalog.CatalogPrice
import com.epoxicotiza.app.data.catalog.PriceRepository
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

@Composable
fun QuoteReviewScreen(
    draft: QuoteDraft,
    selectedMaterials: List<SelectedMaterial>,
    onEditQuoteClick: () -> Unit,
    onEditMaterialsClick: () -> Unit
) {

    // Identificadores de los productos seleccionados.
    val productIds = selectedMaterials
        .map { it.product.id }
        .distinct()
        .sorted()

    // Precios obtenidos de Firebase.
    var pricesByProduct by remember {
        mutableStateOf<Map<String, CatalogPrice>>(emptyMap())
    }

    var isLoadingPrices by remember {
        mutableStateOf(false)
    }

    var priceError by remember {
        mutableStateOf<String?>(null)
    }

    // Consultar Firebase cuando cambie la selección.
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
                        ?: "No fue posible consultar los precios."

                    isLoadingPrices = false
                }
            )
        }
    }

    val totalUnits = selectedMaterials.sumOf {
        it.quantity
    }

    val quoteTypeText = when (draft.quoteType) {
        QuoteType.MATERIALS_ONLY -> "Solo materiales"
        QuoteType.MATERIALS_AND_INSTALLATION ->
            "Materiales + instalación"
    }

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

    // Cálculos monetarios con dos decimales.
    val subtotal = pricedMaterials.fold(BigDecimal.ZERO) { sum, pair ->
        sum.add(
            multiplyMoney(
                pair.second.listPrice,
                pair.first.quantity
            )
        )
    }

    val totalIva = pricedMaterials.fold(BigDecimal.ZERO) { sum, pair ->
        sum.add(
            multiplyMoney(
                pair.second.iva,
                pair.first.quantity
            )
        )
    }

    val total = pricedMaterials.fold(BigDecimal.ZERO) { sum, pair ->
        sum.add(
            multiplyMoney(
                pair.second.total,
                pair.first.quantity
            )
        )
    }

    val currency = pricedMaterials.firstOrNull()
        ?.second?.currency ?: "MXN"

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
            text = "Verifica la información antes de continuar.",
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
                }
            }

            // DATOS DEL PROYECTO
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

                            Text(
                                text = "Cantidad: ${item.quantity}",
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            if (isLoadingPrices) {

                                Text(
                                    text = "Consultando precio...",
                                    color = Gray,
                                    fontSize = 13.sp
                                )

                            } else if (price != null) {

                                ReviewField(
                                    "Precio unitario sin IVA",
                                    moneyText(
                                        BigDecimal.valueOf(price.listPrice),
                                        price.currency
                                    )
                                )

                                ReviewField(
                                    "IVA unitario",
                                    moneyText(
                                        BigDecimal.valueOf(price.iva),
                                        price.currency
                                    )
                                )

                                ReviewField(
                                    "Precio unitario con IVA",
                                    moneyText(
                                        BigDecimal.valueOf(price.total),
                                        price.currency
                                    )
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                ReviewField(
                                    "Importe sin IVA",
                                    moneyText(
                                        multiplyMoney(
                                            price.listPrice,
                                            item.quantity
                                        ),
                                        price.currency
                                    )
                                )

                                ReviewField(
                                    "IVA",
                                    moneyText(
                                        multiplyMoney(
                                            price.iva,
                                            item.quantity
                                        ),
                                        price.currency
                                    )
                                )

                                ReviewField(
                                    "Total con IVA",
                                    moneyText(
                                        multiplyMoney(
                                            price.total,
                                            item.quantity
                                        ),
                                        price.currency
                                    )
                                )

                            } else {

                                Text(
                                    text = "Sin precio registrado. Este producto no se incluirá en el total.",
                                    color = Red,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // RESUMEN DE CANTIDADES
                item {
                    ReviewSection(title = "Resumen de cantidades") {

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

            // ESTADO DE CARGA O ERROR
            if (isLoadingPrices) {

                item {
                    ReviewSection(title = "Lista de precios") {
                        Text(
                            text = "Consultando los precios de Firebase...",
                            color = Gray,
                            fontSize = 14.sp
                        )
                    }
                }

            } else if (priceError != null) {

                item {
                    ReviewSection(title = "Error al consultar precios") {
                        Text(
                            text = priceError ?: "",
                            color = Red,
                            fontSize = 14.sp
                        )
                    }
                }

            } else if (selectedMaterials.isNotEmpty()) {

                // RESUMEN ECONÓMICO
                item {

                    ReviewSection(title = "Resumen de importes") {

                        val listPrice = pricedMaterials
                            .firstOrNull()?.second

                        if (listPrice != null) {
                            ReviewField(
                                "Lista aplicada",
                                listPrice.priceListName
                            )

                            ReviewField(
                                "Vigencia",
                                listPrice.validFrom
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        ReviewField(
                            if (missingPrices > 0)
                                "Subtotal parcial"
                            else
                                "Subtotal",
                            moneyText(subtotal, currency)
                        )

                        ReviewField(
                            "IVA",
                            moneyText(totalIva, currency)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        ReviewField(
                            if (missingPrices > 0)
                                "Total parcial"
                            else
                                "TOTAL",
                            moneyText(total, currency)
                        )

                        if (missingPrices > 0) {

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "$missingPrices producto(s) no tienen precio. El importe mostrado es parcial y no representa el total definitivo.",
                                color = Red,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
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
                    ReviewSection(title = "Servicio de instalación") {
                        Text(
                            text = "El costo de instalación todavía no está configurado. No está incluido en los importes mostrados.",
                            color = Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onEditMaterialsClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Gold,
                contentColor = Navy
            )
        ) {
            Text(
                text = "Modificar materiales",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

private fun multiplyMoney(
    unitPrice: Double,
    quantity: Int
): BigDecimal {

    return BigDecimal.valueOf(unitPrice)
        .multiply(BigDecimal.valueOf(quantity.toLong()))
        .setScale(2, RoundingMode.HALF_UP)
}

private fun moneyText(
    amount: BigDecimal,
    currency: String
): String {

    val formatter = NumberFormat.getNumberInstance(
        Locale("es", "MX")
    ).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    return "$currency ${formatter.format(amount.toDouble())}"
}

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
