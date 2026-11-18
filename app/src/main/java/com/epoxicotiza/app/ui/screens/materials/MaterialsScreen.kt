
package com.epoxicotiza.app.ui.screens.materials

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.epoxicotiza.app.data.catalog.CatalogRepository
import com.epoxicotiza.app.data.catalog.CatalogFunctionality
import com.epoxicotiza.app.data.catalog.CatalogKit
import com.epoxicotiza.app.data.catalog.CatalogProduct

// COLORES COVERCRETE

private val Navy = Color(0xFF071321)
private val CardDark = Color(0xFF172534)
private val Orange = Color(0xFFFF7417)
private val White = Color.White
private val Gray = Color(0xFFAAB5C0)
private val Border = Color(0xFF344353)

// MODOS DE SELECCIÓN

private enum class CatalogMode {
    KITS,
    INDIVIDUAL
}

// PRODUCTOS SELECCIONADOS PARA LA COTIZACIÓN

data class SelectedMaterial(
    val product: CatalogProduct,
    val quantity: Int
)

// PANTALLA PRINCIPAL

@Composable
fun MaterialsScreen(
    onBackClick: () -> Unit,
    onSelectionComplete: (List<SelectedMaterial>) -> Unit = {}
) {

    // DATOS DEL CATÁLOGO

    var functionalities by remember {
        mutableStateOf<List<CatalogFunctionality>>(emptyList())
    }

    var kits by remember {
        mutableStateOf<List<CatalogKit>>(emptyList())
    }

    var products by remember {
        mutableStateOf<List<CatalogProduct>>(emptyList())
    }

    // NAVEGACIÓN INTERNA

    var selectedFunctionality by remember {
        mutableStateOf<CatalogFunctionality?>(null)
    }

    var selectedKit by remember {
        mutableStateOf<CatalogKit?>(null)
    }

    var selectedMode by remember {
        mutableStateOf<CatalogMode?>(null)
    }

    // SELECCIÓN DE PRODUCTOS

    val selectedProducts = remember {
        mutableStateMapOf<String, CatalogProduct>()
    }

    val quantities = remember {
        mutableStateMapOf<String, Int>()
    }

    // ESTADOS

    var isLoading by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    // CARGAR FUNCIONALIDADES

    fun loadFunctionalities() {

        isLoading = true
        errorMessage = null

        CatalogRepository.getFunctionalities(

            onSuccess = { result ->
                functionalities = result
                isLoading = false
            },

            onError = { exception ->
                errorMessage = exception.localizedMessage
                    ?: "No se pudieron cargar las funcionalidades."
                isLoading = false
            }
        )
    }

    // CARGAR KITS

    fun loadKits(functionality: CatalogFunctionality) {

        selectedFunctionality = functionality
        selectedMode = CatalogMode.KITS
        selectedKit = null

        kits = emptyList()
        products = emptyList()

        isLoading = true
        errorMessage = null

        CatalogRepository.getKits(
            functionalityId = functionality.id,

            onSuccess = { result ->
                kits = result
                isLoading = false
            },

            onError = { exception ->
                errorMessage = exception.localizedMessage
                    ?: "No se pudieron cargar los kits."
                isLoading = false
            }
        )
    }

    // CARGAR PRODUCTOS DE UN KIT

    fun loadProducts(kit: CatalogKit) {

        selectedKit = kit
        products = emptyList()

        isLoading = true
        errorMessage = null

        CatalogRepository.getProducts(
            kitId = kit.id,

            onSuccess = { result ->
                products = result
                isLoading = false
            },

            onError = { exception ->
                errorMessage = exception.localizedMessage
                    ?: "No se pudieron cargar los productos."
                isLoading = false
            }
        )
    }

    // CARGAR TODOS LOS MATERIALES DE UNA FUNCIONALIDAD
    // SIN AGRUPARLOS POR KIT

    fun loadIndividualProducts(
        functionality: CatalogFunctionality
    ) {

        selectedFunctionality = functionality
        selectedMode = CatalogMode.INDIVIDUAL
        selectedKit = null

        kits = emptyList()
        products = emptyList()

        isLoading = true
        errorMessage = null

        CatalogRepository.getProductsByFunctionality(

            functionalityId = functionality.id,

            onSuccess = { result ->
                products = result
                isLoading = false
            },

            onError = { exception ->
                errorMessage = exception.localizedMessage
                    ?: "No se pudieron cargar los materiales."
                isLoading = false
            }
        )
    }

    // AGREGAR PRODUCTO

    fun addProduct(product: CatalogProduct) {

        selectedProducts[product.id] = product
        quantities[product.id] = 1
    }

    // CAMBIAR CANTIDAD

    fun increaseQuantity(productId: String) {

        val current = quantities[productId] ?: 1

        quantities[productId] = current + 1
    }

    // DISMINUIR CANTIDAD

    fun decreaseQuantity(productId: String) {

        val current = quantities[productId] ?: 1

        if (current <= 1) {
            selectedProducts.remove(productId)
            quantities.remove(productId)
        } else {
            quantities[productId] = current - 1
        }
    }

    // ELIMINAR PRODUCTO

    fun removeProduct(productId: String) {

        selectedProducts.remove(productId)
        quantities.remove(productId)
    }

    // REGRESAR AL NIVEL ANTERIOR

    fun goBack() {

        when {

            selectedKit != null -> {
                selectedKit = null
                products = emptyList()
            }

            selectedMode != null -> {
                selectedMode = null
                selectedKit = null
                kits = emptyList()
                products = emptyList()
            }

            selectedFunctionality != null -> {
                selectedFunctionality = null
                kits = emptyList()
                products = emptyList()
            }

            else -> {
                onBackClick()
            }
        }
    }

    // CARGA INICIAL

    LaunchedEffect(Unit) {
        loadFunctionalities()
    }

    // BOTÓN ATRÁS DEL DISPOSITIVO

    BackHandler(
        enabled = selectedFunctionality != null
    ) {
        goBack()
    }

    // TOTAL DE MATERIALES Y UNIDADES

    val selectedCount = selectedProducts.size

    val totalQuantity = quantities.values.sum()

    // ENCABEZADO DINÁMICO

    val screenTitle = when {

        selectedKit != null ->
            "Productos del kit"

        selectedMode == CatalogMode.INDIVIDUAL ->
            "Materiales individuales"

        selectedMode == CatalogMode.KITS ->
            "Kits comerciales"

        selectedFunctionality != null ->
            "Tipo de cotización"

        else ->
            "Funcionalidades"
    }

    // INTERFAZ

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
    ) {

        // ENCABEZADO

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {

            Spacer(Modifier.height(18.dp))

            TextButton(
                onClick = { goBack() },
                contentPadding = PaddingValues(
                    horizontal = 0.dp,
                    vertical = 5.dp
                )
            ) {

                Text(
                    text = if (selectedFunctionality != null) {
                        "← Atrás"
                    } else {
                        "← Regresar a cotización"
                    },
                    color = Orange,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "COVERCRETE",
                color = Orange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(5.dp))

            Text(
                text = screenTitle,
                color = White,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            val subtitle = when {

                selectedKit != null ->
                    selectedKit!!.name

                selectedFunctionality != null ->
                    selectedFunctionality!!.name

                else ->
                    "Selecciona una categoría de productos."
            }

            Text(
                text = subtitle,
                color = Gray,
                fontSize = 12.sp
            )

            Spacer(Modifier.height(16.dp))

            HorizontalDivider(color = Border)

            Spacer(Modifier.height(12.dp))
        }

        // CONTENIDO

        when {

            // CARGANDO

            isLoading -> {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        CircularProgressIndicator(color = Orange)

                        Spacer(Modifier.height(15.dp))

                        Text(
                            "Consultando catálogo...",
                            color = Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // ERROR

            errorMessage != null -> {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {

                    Text(
                        text = errorMessage ?: "Error desconocido",
                        color = Color(0xFFFF8A80),
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.height(15.dp))

                    Button(
                        onClick = {

                            when {

                                selectedKit != null ->
                                    loadProducts(selectedKit!!)

                                selectedMode == CatalogMode.INDIVIDUAL ->
                                    selectedFunctionality?.let {
                                        loadIndividualProducts(it)
                                    }

                                selectedMode == CatalogMode.KITS ->
                                    selectedFunctionality?.let {
                                        loadKits(it)
                                    }

                                else ->
                                    loadFunctionalities()
                            }
                        },

                        colors = ButtonDefaults.buttonColors(
                            containerColor = Orange,
                            contentColor = White
                        )
                    ) {
                        Text("Reintentar")
                    }
                }
            }

            // FUNCIONALIDADES

            selectedFunctionality == null -> {

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        horizontal = 20.dp,
                        vertical = 5.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    items(
                        items = functionalities,
                        key = { it.id }
                    ) { functionality ->

                        CatalogOptionCard(
                            title = functionality.name,
                            subtitle = "Prefijo: ${functionality.prefix}",
                            onClick = {
                                selectedFunctionality = functionality
                            }
                        )
                    }
                }
            }

            // ELEGIR MODALIDAD

            selectedMode == null -> {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp)
                ) {

                    Text(
                        text = "¿Cómo deseas cotizar?",
                        color = White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(16.dp))

                    CatalogModeCard(
                        title = "Por kits comerciales",
                        subtitle = "Consulta los grupos comerciales y sus productos.",
                        icon = "▦",
                        onClick = {
                            selectedFunctionality?.let {
                                loadKits(it)
                            }
                        }
                    )

                    Spacer(Modifier.height(12.dp))

                    CatalogModeCard(
                        title = "Materiales individuales",
                        subtitle = "Consulta todos los materiales de esta categoría en una sola lista, sin entrar a los kits.",
                        icon = "▤",
                        onClick = {
                            selectedFunctionality?.let {
                                loadIndividualProducts(it)
                            }
                        }
                    )
                }
            }

            // KITS COMERCIALES

            selectedMode == CatalogMode.KITS &&
                    selectedKit == null -> {

                if (kits.isEmpty()) {

                    EmptyCatalogMessage(
                        modifier = Modifier.weight(1f),
                        message = "No hay kits activos en esta funcionalidad."
                    )

                } else {

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            horizontal = 20.dp,
                            vertical = 5.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        items(
                            items = kits,
                            key = { it.id }
                        ) { kit ->

                            CatalogOptionCard(
                                title = kit.name,
                                subtitle = "ID de Kit: ${kit.id}",
                                onClick = {
                                    loadProducts(kit)
                                }
                            )
                        }
                    }
                }
            }

            // PRODUCTOS DEL KIT O MATERIALES INDIVIDUALES

            else -> {

                if (products.isEmpty()) {

                    EmptyCatalogMessage(
                        modifier = Modifier.weight(1f),
                        message = if (
                            selectedMode == CatalogMode.INDIVIDUAL
                        ) {
                            "No hay materiales disponibles en esta funcionalidad."
                        } else {
                            "Este kit no tiene productos activos."
                        }
                    )

                } else {

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            horizontal = 20.dp,
                            vertical = 5.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        items(
                            items = products,
                            key = { it.id }
                        ) { product ->

                            ProductSelectionCard(
                                product = product,
                                quantity = quantities[product.id],

                                onAdd = {
                                    addProduct(product)
                                },

                                onIncrease = {
                                    increaseQuantity(product.id)
                                },

                                onDecrease = {
                                    decreaseQuantity(product.id)
                                },

                                onRemove = {
                                    removeProduct(product.id)
                                }
                            )
                        }
                    }
                }
            }
        }

        // RESUMEN DE SELECCIÓN

        if (selectedProducts.isNotEmpty()) {

            SelectionFooter(
                selectedCount = selectedCount,
                totalQuantity = totalQuantity,

                onContinue = {

                    val selection = selectedProducts.values.mapNotNull { product ->

                        quantities[product.id]?.let { quantity ->
                            SelectedMaterial(
                                product = product,
                                quantity = quantity
                            )
                        }
                    }

                    onSelectionComplete(selection)
                }
            )
        }
    }
}

// TARJETA DE MODALIDAD

@Composable
private fun CatalogModeCard(
    title: String,
    subtitle: String,
    icon: String,
    onClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },

        shape = RoundedCornerShape(13.dp),

        colors = CardDefaults.cardColors(
            containerColor = CardDark
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = icon,
                color = Orange,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.width(15.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = title,
                    color = White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = subtitle,
                    color = Gray,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }

            Text(
                text = "›",
                color = Orange,
                fontSize = 27.sp
            )
        }
    }
}

// TARJETA DE FUNCIONALIDAD Y KIT

@Composable
private fun CatalogOptionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },

        shape = RoundedCornerShape(12.dp),

        colors = CardDefaults.cardColors(
            containerColor = CardDark
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = title,
                    color = White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = subtitle,
                    color = Gray,
                    fontSize = 11.sp
                )
            }

            Text(
                text = "›",
                color = Orange,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// TARJETA DE PRODUCTO SELECCIONABLE

@Composable
private fun ProductSelectionCard(
    product: CatalogProduct,
    quantity: Int?,
    onAdd: () -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(12.dp),

        colors = CardDefaults.cardColors(
            containerColor = CardDark
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = product.articleName,
                color = White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Código: ${product.code}",
                color = Orange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(7.dp))

            if (product.description.isNotBlank()) {

                Text(
                    text = product.description,
                    color = Gray,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )

                Spacer(Modifier.height(8.dp))
            }

            Text(
                text = "ID de Kit: ${product.kitId}",
                color = Gray,
                fontSize = 10.sp
            )

            Spacer(Modifier.height(12.dp))

            if (quantity == null) {

                Button(
                    onClick = onAdd,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange,
                        contentColor = White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Agregar a la cotización")
                }

            } else {

                HorizontalDivider(color = Border)

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "Cantidad",
                        color = Gray,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = onDecrease) {
                        Text(
                            "−",
                            color = Orange,
                            fontSize = 23.sp
                        )
                    }

                    Text(
                        text = quantity.toString(),
                        color = White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(onClick = onIncrease) {
                        Text(
                            "+",
                            color = Orange,
                            fontSize = 23.sp
                        )
                    }

                    TextButton(onClick = onRemove) {
                        Text(
                            "Quitar",
                            color = Color(0xFFFF8A80),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

// RESUMEN INFERIOR DE SELECCIÓN

@Composable
private fun SelectionFooter(
    selectedCount: Int,
    totalQuantity: Int,
    onContinue: () -> Unit
) {

    Surface(
        color = CardDark,
        shadowElevation = 8.dp
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 13.dp)
        ) {

            Text(
                text = "$selectedCount materiales seleccionados · $totalQuantity unidades",
                color = White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(45.dp),

                shape = RoundedCornerShape(9.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = Orange,
                    contentColor = White
                )
            ) {

                Text(
                    "Continuar con materiales seleccionados",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// MENSAJE SIN RESULTADOS

@Composable
private fun EmptyCatalogMessage(
    modifier: Modifier = Modifier,
    message: String
) {

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {

        Text(
            text = message,
            color = Gray,
            fontSize = 13.sp
        )
    }
}
