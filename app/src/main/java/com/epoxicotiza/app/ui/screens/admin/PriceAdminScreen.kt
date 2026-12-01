
package com.epoxicotiza.app.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.epoxicotiza.app.data.catalog.AdminPriceCatalog
import com.epoxicotiza.app.data.catalog.AdminPriceItem
import com.epoxicotiza.app.data.catalog.PriceAdminRepository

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
fun PriceAdminScreen(
    onBackClick: () -> Unit
) {

    // ==========================================
    // ESTADOS DEL CATÁLOGO
    // ==========================================

    var catalog by remember {
        mutableStateOf<AdminPriceCatalog?>(null)
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var statusMessage by remember {
        mutableStateOf<String?>(null)
    }

    // ==========================================
    // ESTADOS DE EDICIÓN DE PRECIOS
    // ==========================================

    var selectedItem by remember {
        mutableStateOf<AdminPriceItem?>(null)
    }

    var listPriceText by remember {
        mutableStateOf("")
    }

    var ivaText by remember {
        mutableStateOf("")
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    // ==========================================
    // ESTADOS DE NUEVA LISTA
    // ==========================================

    var showNewListDialog by remember {
        mutableStateOf(false)
    }

    var isCreatingList by remember {
        mutableStateOf(false)
    }

    var newListName by remember {
        mutableStateOf("")
    }

    var newSource by remember {
        mutableStateOf("")
    }

    var newValidFrom by remember {
        mutableStateOf("")
    }

    var newScope by remember {
        mutableStateOf("")
    }

    var newCurrency by remember {
        mutableStateOf("MXN")
    }

    // ==========================================
    // CARGAR CATÁLOGO DESDE FIREBASE
    // ==========================================

    fun loadCatalog() {

        isLoading = true
        errorMessage = null

        PriceAdminRepository.loadCurrentCatalog(

            onSuccess = { result ->

                catalog = result
                isLoading = false
            },

            onError = { exception ->

                errorMessage = exception.localizedMessage
                    ?: "No se pudo cargar el catálogo."

                isLoading = false
            }
        )
    }

    LaunchedEffect(Unit) {
        loadCatalog()
    }

    // ==========================================
    // PANTALLA PRINCIPAL
    // ==========================================

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .padding(18.dp)
    ) {

        // BOTÓN REGRESAR

        TextButton(
            onClick = onBackClick
        ) {
            Text(
                text = "‹  Volver",
                color = GoldLight,
                fontSize = 16.sp
            )
        }

        // ENCABEZADO

        Text(
            text = "Administración de precios",
            color = White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Consulta y actualiza los precios del catálogo.",
            color = Gray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ======================================
        // ESTADO DE CARGA
        // ======================================

        if (isLoading) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(30.dp),
                verticalArrangement = Arrangement.Center
            ) {

                CircularProgressIndicator(
                    color = Gold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Cargando catálogo...",
                    color = Gray
                )
            }

        } else if (catalog == null) {

            // ERROR AL CARGAR EL CATÁLOGO

            Text(
                text = errorMessage
                    ?: "No se pudo obtener la lista de precios.",
                color = Red,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    loadCatalog()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy
                )
            ) {
                Text("Reintentar")
            }

        } else {

            val data = catalog!!

            // ==================================
            // INFORMACIÓN DE LA LISTA ACTIVA
            // ==================================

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
                        text = data.priceList.name,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "Vigencia: ${data.priceList.validFrom}",
                        color = Gray,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "Fuente: ${data.priceList.source}",
                        color = Gray,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "Ámbito: ${data.priceList.scope}",
                        color = Gray,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "Moneda: ${data.priceList.currency}",
                        color = Gray,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "${data.products.size} productos en catálogo",
                        color = White,
                        fontWeight = FontWeight.Bold
                    )

                    val pricedCount =
                        data.products.count { it.hasPrice }

                    Text(
                        text = "$pricedCount con precio registrado",
                        color = Green,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "${data.products.size - pricedCount} sin precio",
                        color = Red,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ==================================
            // CREAR NUEVA LISTA
            // ==================================

            Button(
                onClick = {

                    newListName = ""
                    newSource = data.priceList.source
                    newValidFrom = ""
                    newScope = data.priceList.scope

                    // Conservar la moneda de la lista actual.
                    // No convertir importes automáticamente.
                    newCurrency = data.priceList.currency

                    errorMessage = null
                    statusMessage = null

                    showNewListDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy
                )
            ) {

                Text(
                    text = "＋ Crear nueva lista de precios",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ==================================
            // MENSAJES
            // ==================================

            if (statusMessage != null) {

                Text(
                    text = statusMessage ?: "",
                    color = Green,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(8.dp))
            }

            if (errorMessage != null) {

                Text(
                    text = errorMessage ?: "",
                    color = Red,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(8.dp))
            }

            // ==================================
            // LISTADO DE PRODUCTOS
            // ==================================

            Text(
                text = "Productos y precios",
                color = GoldLight,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                items(
                    items = data.products,
                    key = { it.productId }
                ) { item ->

                    PriceProductCard(
                        item = item,
                        onEditClick = {

                            selectedItem = item

                            listPriceText =
                                item.listPrice?.toString() ?: ""

                            ivaText =
                                item.iva?.toString() ?: ""

                            errorMessage = null
                        }
                    )
                }
            }
        }
    }

    // ==========================================
    // DIÁLOGO PARA EDITAR O AGREGAR PRECIO
    // ==========================================

    selectedItem?.let { item ->

        val parsedPrice =
            listPriceText.replace(",", ".").toDoubleOrNull()

        val parsedIva =
            ivaText.replace(",", ".").toDoubleOrNull()

        val canSave =
            parsedPrice != null &&
                    parsedPrice.isFinite() &&
                    parsedPrice > 0.0 &&
                    parsedIva != null &&
                    parsedIva.isFinite() &&
                    parsedIva >= 0.0 &&
                    !isSaving

        AlertDialog(

            onDismissRequest = {
                if (!isSaving) {
                    selectedItem = null
                }
            },

            containerColor = CardColor,

            title = {
                Text(
                    text = if (item.hasPrice) {
                        "Editar precio"
                    } else {
                        "Agregar precio"
                    },
                    color = White,
                    fontWeight = FontWeight.Bold
                )
            },

            text = {

                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {

                    Text(
                        text = item.productName,
                        color = Gray,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Código: ${item.code}",
                        color = Gray,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = listPriceText,
                        onValueChange = {
                            listPriceText = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("Precio antes de IVA")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        colors = adminFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = ivaText,
                        onValueChange = {
                            ivaText = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("IVA")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        colors = adminFieldColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val previewTotal =
                        (parsedPrice ?: 0.0) +
                                (parsedIva ?: 0.0)

                    Text(
                        text = "Total con IVA: ${
                            formatMoney(
                                previewTotal,
                                catalog?.priceList?.currency ?: "MXN"
                            )
                        }",
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Moneda: ${catalog?.priceList?.currency ?: "MXN"}",
                        color = Gray,
                        fontSize = 12.sp
                    )
                }
            },

            confirmButton = {

                TextButton(
                    enabled = canSave,
                    onClick = {

                        val currentCatalog = catalog
                        val currentItem = selectedItem

                        if (
                            currentCatalog != null &&
                            currentItem != null &&
                            parsedPrice != null &&
                            parsedIva != null
                        ) {

                            isSaving = true
                            errorMessage = null

                            PriceAdminRepository.savePrice(
                                item = currentItem,
                                priceList = currentCatalog.priceList,
                                listPrice = parsedPrice,
                                iva = parsedIva,

                                onSuccess = {

                                    isSaving = false
                                    selectedItem = null

                                    statusMessage =
                                        "Precio guardado correctamente."

                                    loadCatalog()
                                },

                                onError = { exception ->

                                    isSaving = false

                                    errorMessage =
                                        exception.localizedMessage
                                            ?: "No se pudo guardar el precio."
                                }
                            )
                        }
                    }
                ) {

                    Text(
                        text = if (isSaving) {
                            "Guardando..."
                        } else {
                            "Guardar"
                        },
                        color = GoldLight
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        selectedItem = null
                    }
                ) {

                    Text(
                        text = "Cancelar",
                        color = Gray
                    )
                }
            }
        )
    }

    // ==========================================
    // DIÁLOGO PARA CREAR NUEVA LISTA
    // ==========================================

    if (showNewListDialog) {

        val canCreateList =
            newListName.isNotBlank() &&
                    newSource.isNotBlank() &&
                    newValidFrom.isNotBlank() &&
                    newScope.isNotBlank() &&
                    newCurrency in listOf("MXN", "USD") &&
                    !isCreatingList

        AlertDialog(

            onDismissRequest = {
                if (!isCreatingList) {
                    showNewListDialog = false
                }
            },

            containerColor = CardColor,

            title = {

                Text(
                    text = "Nueva lista de precios",
                    color = White,
                    fontWeight = FontWeight.Bold
                )
            },

            text = {

                Column(
                    modifier = Modifier
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                ) {

                    Text(
                        text = "Los precios actuales se copiarán a esta nueva lista. Podrás modificar los productos que hayan cambiado.",
                        color = Gray,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = newListName,
                        onValueChange = {
                            newListName = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("Nombre de la lista")
                        },
                        singleLine = true,
                        colors = adminFieldColors()
                    )

                    Spacer(modifier = Modifier.height(9.dp))

                    OutlinedTextField(
                        value = newSource,
                        onValueChange = {
                            newSource = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("Fuente")
                        },
                        singleLine = true,
                        colors = adminFieldColors()
                    )

                    Spacer(modifier = Modifier.height(9.dp))

                    OutlinedTextField(
                        value = newValidFrom,
                        onValueChange = {
                            newValidFrom = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("Fecha de vigencia (AAAA-MM-DD)")
                        },
                        singleLine = true,
                        colors = adminFieldColors()
                    )

                    Spacer(modifier = Modifier.height(9.dp))

                    OutlinedTextField(
                        value = newScope,
                        onValueChange = {
                            newScope = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("Ámbito o región")
                        },
                        singleLine = true,
                        colors = adminFieldColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Moneda de la lista: $newCurrency",
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "La moneda se conserva de la lista anterior para evitar interpretar importes MXN como USD o viceversa.",
                        color = Gray,
                        fontSize = 12.sp
                    )
                }
            },

            confirmButton = {

                TextButton(
                    enabled = canCreateList,
                    onClick = {

                        isCreatingList = true
                        errorMessage = null

                        PriceAdminRepository.createNewPriceList(
                            name = newListName,
                            source = newSource,
                            validFrom = newValidFrom,
                            scope = newScope,
                            currency = newCurrency,

                            onSuccess = {

                                isCreatingList = false
                                showNewListDialog = false

                                statusMessage =
                                    "Nueva lista creada correctamente. Los precios anteriores se conservaron."

                                loadCatalog()
                            },

                            onError = { exception ->

                                isCreatingList = false

                                errorMessage =
                                    exception.localizedMessage
                                        ?: "No se pudo crear la lista."
                            }
                        )
                    }
                ) {

                    Text(
                        text = if (isCreatingList) {
                            "Creando..."
                        } else {
                            "Crear lista"
                        },
                        color = GoldLight
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !isCreatingList,
                    onClick = {
                        showNewListDialog = false
                    }
                ) {

                    Text(
                        text = "Cancelar",
                        color = Gray
                    )
                }
            }
        )
    }
}

// ==============================================
// TARJETA INDIVIDUAL DE PRODUCTO
// ==============================================

@Composable
private fun PriceProductCard(
    item: AdminPriceItem,
    onEditClick: () -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {

            Text(
                text = item.productName,
                color = White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "Código: ${item.code}",
                color = Gray,
                fontSize = 12.sp
            )

            Text(
                text = "ID: ${item.productId}",
                color = Gray,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(9.dp))

            if (item.hasPrice) {

                Text(
                    text = "Precio sin IVA: ${
                        formatMoney(
                            item.listPrice ?: 0.0,
                            item.currency
                        )
                    }",
                    color = GoldLight,
                    fontSize = 14.sp
                )

                Text(
                    text = "IVA: ${
                        formatMoney(
                            item.iva ?: 0.0,
                            item.currency
                        )
                    }",
                    color = Gray,
                    fontSize = 13.sp
                )

                Text(
                    text = "Total: ${
                        formatMoney(
                            item.total ?: 0.0,
                            item.currency
                        )
                    }",
                    color = White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

            } else {

                Text(
                    text = "Sin precio registrado",
                    color = Red,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onEditClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy
                )
            ) {

                Text(
                    text = if (item.hasPrice) {
                        "Editar precio"
                    } else {
                        "Agregar precio"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ==============================================
// CAMPOS DE TEXTO CON ESTILO COVERCRETE
// ==============================================

@Composable
private fun adminFieldColors() =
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

// ==============================================
// FORMATO MONETARIO
// ==============================================

private fun formatMoney(
    value: Double,
    currency: String
): String {

    val formatter = NumberFormat.getNumberInstance(
        Locale.forLanguageTag("es-MX")
    ).apply {

        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    return "$currency ${formatter.format(value)}"
}
