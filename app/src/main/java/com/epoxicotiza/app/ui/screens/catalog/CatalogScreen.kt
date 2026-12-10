
package com.epoxicotiza.app.ui.screens.catalog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.epoxicotiza.app.data.catalog.*

private val Navy = Color(0xFF071321)
private val Background = Color(0xFF0B1726)
private val CardColor = Color(0xFF142438)
private val Orange = Color(0xFFFF7417)
private val Muted = Color(0xFFADB9C8)
private val MainText = Color(0xFFF5F7FA)
private val BorderDark = Color(0xFF26394F)

private enum class CatalogLevel {
    FUNCTIONALITIES, KITS, PRODUCTS
}

private enum class EditorType {
    FUNCTIONALITY, KIT, PRODUCT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    isAdmin: Boolean,
    onBackClick: () -> Unit
) {
    var functionalities by remember {
        mutableStateOf<List<CatalogFunctionality>>(emptyList())
    }
    var kits by remember {
        mutableStateOf<List<CatalogKit>>(emptyList())
    }
    var products by remember {
        mutableStateOf<List<CatalogProduct>>(emptyList())
    }

    var selectedFunctionality by remember {
        mutableStateOf<CatalogFunctionality?>(null)
    }
    var selectedKit by remember {
        mutableStateOf<CatalogKit?>(null)
    }

    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var searchText by remember { mutableStateOf("") }

    var editorType by remember { mutableStateOf<EditorType?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingName by remember { mutableStateOf("") }
    var editingExtra by remember { mutableStateOf("") }
    var editingDescription by remember { mutableStateOf("") }
    var editingOrder by remember { mutableStateOf("0") }

    var deleteType by remember { mutableStateOf<EditorType?>(null) }
    var deleteId by remember { mutableStateOf("") }
    var deleteName by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    fun loadFunctionalities() {
        loading = true
        error = null
        functionalities = emptyList()
        kits = emptyList()
        products = emptyList()

        CatalogRepository.getFunctionalities(
            onSuccess = { result ->
                functionalities = result
                loading = false
            },
            onError = { exception ->
                error = exception.localizedMessage
                    ?: "Error al cargar funcionalidades."
                loading = false
            }
        )
    }

    fun loadKits(functionalityId: String) {
        loading = true
        error = null
        kits = emptyList()
        products = emptyList()

        CatalogRepository.getKits(
            functionalityId = functionalityId,
            onSuccess = { result ->
                kits = result
                loading = false
            },
            onError = { exception ->
                error = exception.localizedMessage ?: "Error al cargar kits."
                loading = false
            }
        )
    }

    fun loadProducts(kitId: String) {
        loading = true
        error = null
        products = emptyList()

        CatalogRepository.getProducts(
            kitId = kitId,
            onSuccess = { result ->
                products = result
                loading = false
            },
            onError = { exception ->
                error = exception.localizedMessage ?: "Error al cargar materiales."
                loading = false
            }
        )
    }

    fun refreshCurrent() {
        when {
            selectedKit != null -> loadProducts(selectedKit!!.id)
            selectedFunctionality != null ->
                loadKits(selectedFunctionality!!.id)
            else -> loadFunctionalities()
        }
    }

    LaunchedEffect(Unit) {
        loadFunctionalities()
    }

    LaunchedEffect(message) {
        val current = message
        if (current != null) {
            snackbarHostState.showSnackbar(current)
            message = null
        }
    }

    val level = when {
        selectedKit != null -> CatalogLevel.PRODUCTS
        selectedFunctionality != null -> CatalogLevel.KITS
        else -> CatalogLevel.FUNCTIONALITIES
    }

    fun openEditor(type: EditorType, id: String? = null) {
        editingId = id
        editingName = ""
        editingExtra = ""
        editingDescription = ""
        editingOrder = "0"

        when (type) {
            EditorType.FUNCTIONALITY -> {
                functionalities.find { it.id == id }?.let {
                    editingName = it.name
                    editingExtra = it.prefix
                    editingOrder = it.sortOrder.toString()
                }
            }

            EditorType.KIT -> {
                kits.find { it.id == id }?.let {
                    editingName = it.name
                    editingOrder = it.sortOrder.toString()
                }
            }

            EditorType.PRODUCT -> {
                products.find { it.id == id }?.let {
                    editingName = it.articleName
                    editingExtra = it.code
                    editingDescription = it.description
                }
            }
        }

        editorType = type
    }

    fun saveEditor(
        type: EditorType,
        id: String,
        name: String,
        extra: String,
        description: String,
        order: Int
    ) {
        loading = true
        error = null

        val success: () -> Unit = {
            editorType = null
            message = "Registro guardado correctamente."
            refreshCurrent()
        }

        val failure: (Exception) -> Unit = {
            loading = false
            error = it.localizedMessage ?: "No se pudo guardar el registro."
        }

        when (type) {
            EditorType.FUNCTIONALITY -> {
                CatalogAdminRepository.saveFunctionality(
                    id = id,
                    name = name,
                    prefix = extra,
                    sortOrder = order,
                    onSuccess = success,
                    onError = failure
                )
            }

            EditorType.KIT -> {
                val parent = selectedFunctionality
                if (parent == null) {
                    loading = false
                    error = "Selecciona una funcionalidad."
                    return
                }

                CatalogAdminRepository.saveKit(
                    id = id,
                    functionalityId = parent.id,
                    name = name,
                    sortOrder = order,
                    onSuccess = success,
                    onError = failure
                )
            }

            EditorType.PRODUCT -> {
                val parent = selectedKit
                if (parent == null) {
                    loading = false
                    error = "Selecciona un kit."
                    return
                }

                CatalogAdminRepository.saveProduct(
                    id = id,
                    kitId = parent.id,
                    code = extra,
                    articleName = name,
                    description = description,
                    onSuccess = success,
                    onError = failure
                )
            }
        }
    }

    fun deactivate(type: EditorType, id: String) {
        loading = true

        val success: () -> Unit = {
            deleteType = null
            message = "Registro desactivado."
            refreshCurrent()
        }

        val failure: (Exception) -> Unit = {
            loading = false
            error = it.localizedMessage ?: "No se pudo desactivar."
        }

        when (type) {
            EditorType.FUNCTIONALITY ->
                CatalogAdminRepository.deactivateFunctionality(
                    id, success, failure
                )

            EditorType.KIT ->
                CatalogAdminRepository.deactivateKit(
                    id, success, failure
                )

            EditorType.PRODUCT ->
                CatalogAdminRepository.deactivateProduct(
                    id, success, failure
                )
        }
    }

    Scaffold(
        containerColor = Background,
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Catálogo COVERCRETE",
                        color = MainText,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            when {
                                selectedKit != null -> {
                                    selectedKit = null
                                    products = emptyList()
                                    searchText = ""
                                }

                                selectedFunctionality != null -> {
                                    selectedFunctionality = null
                                    searchText = ""
                                }

                                else -> onBackClick()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint = Orange
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Navy
                )
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 17.dp)
        ) {
            Spacer(Modifier.height(15.dp))

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CardColor
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(19.dp)) {
                    Text(
                        "COVERCRETE",
                        color = MainText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        if (isAdmin) "Administración del catálogo"
                        else "Consulta de materiales y productos",
                        color = Muted
                    )

                    Spacer(Modifier.height(12.dp))

                    Surface(
                        color = Color(0xFF352719),
                        shape = RoundedCornerShape(30.dp)
                    ) {
                        Text(
                            if (isAdmin) "ADMINISTRADOR"
                            else "CONSULTA",
                            color = Orange,
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 6.dp
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(17.dp))

            // RUTA DE NAVEGACIÓN
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        CardColor,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Funcionalidades",
                    color = if (level == CatalogLevel.FUNCTIONALITIES)
                        Orange else Muted,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        selectedFunctionality = null
                        selectedKit = null
                        kits = emptyList()
                        products = emptyList()
                        searchText = ""
                    }
                )

                if (selectedFunctionality != null) {
                    Text("  /  ", color = Muted)

                    Text(
                        selectedFunctionality!!.name,
                        color = if (level == CatalogLevel.KITS)
                            Orange else Muted,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            selectedKit = null
                            products = emptyList()
                            searchText = ""
                        },
                        maxLines = 1
                    )
                }

                if (selectedKit != null) {
                    Text("  /  ", color = Muted)
                    Text(
                        selectedKit!!.name,
                        color = Orange,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(17.dp))

            AnimatedContent(
                targetState = level,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 10 })
                        .togetherWith(
                            fadeOut() + slideOutHorizontally { -it / 10 }
                        )
                },
                label = "catalog_content"
            ) { currentLevel ->

                Column(Modifier.fillMaxSize()) {
                    val title = when (currentLevel) {
                        CatalogLevel.FUNCTIONALITIES -> "Funcionalidades"
                        CatalogLevel.KITS -> "Kits comerciales"
                        CatalogLevel.PRODUCTS -> "Materiales"
                    }

                    val subtitle = when (currentLevel) {
                        CatalogLevel.FUNCTIONALITIES ->
                            "Selecciona una categoría."
                        CatalogLevel.KITS ->
                            "Selecciona un kit para ver sus materiales."
                        CatalogLevel.PRODUCTS ->
                            "Productos registrados en este kit."
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                title,
                                color = MainText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                subtitle,
                                color = Muted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        if (isAdmin) {
                            FilledIconButton(
                                onClick = {
                                    when (currentLevel) {
                                        CatalogLevel.FUNCTIONALITIES ->
                                            openEditor(EditorType.FUNCTIONALITY)

                                        CatalogLevel.KITS ->
                                            openEditor(EditorType.KIT)

                                        CatalogLevel.PRODUCTS ->
                                            openEditor(EditorType.PRODUCT)
                                    }
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = Orange,
                                    contentColor = Navy
                                )
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Agregar"
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (currentLevel == CatalogLevel.PRODUCTS) {
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    "Buscar por nombre o código",
                                    color = Muted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = Orange
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(13.dp),
                            colors = darkFieldColors()
                        )

                        Spacer(Modifier.height(12.dp))
                    }

                    if (loading) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Orange)
                        }
                    } else if (error != null) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(15.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                error ?: "",
                                color = Color(0xFFFF8A80)
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    error = null
                                    refreshCurrent()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Orange
                                )
                            ) {
                                Text("Reintentar", color = Navy)
                            }
                        }
                    } else {
                        when (currentLevel) {
                            CatalogLevel.FUNCTIONALITIES -> {
                                if (functionalities.isEmpty()) {
                                    EmptyState("No hay funcionalidades activas.")
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(13.dp),
                                        contentPadding = PaddingValues(bottom = 25.dp)
                                    ) {
                                        items(functionalities, key = { it.id }) { item ->
                                            CatalogCard(
                                                title = item.name,
                                                subtitle = "Código: ${item.prefix}",
                                                identifier = item.id,
                                                admin = isAdmin,
                                                onClick = {
                                                    selectedFunctionality = item
                                                    selectedKit = null
                                                    kits = emptyList()
                                                    products = emptyList()
                                                    searchText = ""
                                                    loadKits(item.id)
                                                },
                                                onEdit = {
                                                    openEditor(
                                                        EditorType.FUNCTIONALITY,
                                                        item.id
                                                    )
                                                },
                                                onDelete = {
                                                    deleteType = EditorType.FUNCTIONALITY
                                                    deleteId = item.id
                                                    deleteName = item.name
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            CatalogLevel.KITS -> {
                                if (kits.isEmpty()) {
                                    EmptyState("No hay kits activos.")
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(13.dp),
                                        contentPadding = PaddingValues(bottom = 25.dp)
                                    ) {
                                        items(kits, key = { it.id }) { item ->
                                            CatalogCard(
                                                title = item.name,
                                                subtitle = "Kit comercial",
                                                identifier = item.id,
                                                admin = isAdmin,
                                                onClick = {
                                                    selectedKit = item
                                                    products = emptyList()
                                                    searchText = ""
                                                    loadProducts(item.id)
                                                },
                                                onEdit = {
                                                    openEditor(
                                                        EditorType.KIT,
                                                        item.id
                                                    )
                                                },
                                                onDelete = {
                                                    deleteType = EditorType.KIT
                                                    deleteId = item.id
                                                    deleteName = item.name
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            CatalogLevel.PRODUCTS -> {
                                val filtered = products.filter {
                                    it.articleName.contains(
                                        searchText,
                                        ignoreCase = true
                                    ) || it.code.contains(
                                        searchText,
                                        ignoreCase = true
                                    )
                                }

                                if (filtered.isEmpty()) {
                                    EmptyState("No se encontraron materiales.")
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(bottom = 25.dp)
                                    ) {
                                        items(filtered, key = { it.id }) { item ->
                                            ProductCard(
                                                product = item,
                                                admin = isAdmin,
                                                onEdit = {
                                                    openEditor(
                                                        EditorType.PRODUCT,
                                                        item.id
                                                    )
                                                },
                                                onDelete = {
                                                    deleteType = EditorType.PRODUCT
                                                    deleteId = item.id
                                                    deleteName = item.articleName
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // FORMULARIO DE ALTA Y EDICIÓN
    if (editorType != null) {
        CatalogEditorDialog(
            type = editorType!!,
            editingId = editingId,
            initialName = editingName,
            initialExtra = editingExtra,
            initialDescription = editingDescription,
            initialOrder = editingOrder,
            onDismiss = { editorType = null },
            onSave = { id, name, extra, description, order ->
                saveEditor(
                    editorType!!,
                    id,
                    name,
                    extra,
                    description,
                    order
                )
            }
        )
    }

    // CONFIRMACIÓN DE DESACTIVACIÓN
    if (deleteType != null) {
        AlertDialog(
            onDismissRequest = { deleteType = null },
            containerColor = CardColor,
            title = {
                Text("Desactivar registro", color = MainText)
            },
            text = {
                Text(
                    "¿Deseas desactivar \"$deleteName\"? No se eliminará físicamente de la base de datos.",
                    color = Muted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deactivate(deleteType!!, deleteId)
                    }
                ) {
                    Text("Desactivar", color = Orange)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteType = null }) {
                    Text("Cancelar", color = Muted)
                }
            }
        )
    }
}

@Composable
private fun CatalogCard(
    title: String,
    subtitle: String,
    identifier: String,
    admin: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        ),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .background(
                        Color(0xFF352719),
                        RoundedCornerShape(13.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "CC",
                    color = Orange,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.width(13.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = MainText,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = Muted)
                Text(
                    identifier,
                    color = Orange,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            if (admin) {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Editar",
                        tint = Muted
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Desactivar",
                        tint = Color(0xFFFF8179)
                    )
                }
            } else {
                Text(
                    "›",
                    color = Orange,
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: CatalogProduct,
    admin: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        product.articleName,
                        color = MainText,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(7.dp))
                    Surface(
                        color = Color(0xFF352719),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            "Código: ${product.code}",
                            color = Orange,
                            modifier = Modifier.padding(
                                horizontal = 9.dp,
                                vertical = 5.dp
                            ),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                if (admin) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = Muted
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Desactivar",
                            tint = Color(0xFFFF8179)
                        )
                    }
                }
            }

            if (product.description.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = BorderDark)
                Spacer(Modifier.height(10.dp))
                Text(
                    product.description,
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun CatalogEditorDialog(
    type: EditorType,
    editingId: String?,
    initialName: String,
    initialExtra: String,
    initialDescription: String,
    initialOrder: String,
    onDismiss: () -> Unit,
    onSave: (
        String,
        String,
        String,
        String,
        Int
    ) -> Unit
) {
    var id by remember { mutableStateOf(editingId ?: "") }
    var name by remember { mutableStateOf(initialName) }
    var extra by remember { mutableStateOf(initialExtra) }
    var description by remember { mutableStateOf(initialDescription) }
    var order by remember { mutableStateOf(initialOrder) }
    var validation by remember { mutableStateOf<String?>(null) }

    val title = when (type) {
        EditorType.FUNCTIONALITY -> "Funcionalidad"
        EditorType.KIT -> "Kit comercial"
        EditorType.PRODUCT -> "Material"
    }

    val extraLabel = when (type) {
        EditorType.FUNCTIONALITY -> "Prefijo"
        EditorType.KIT -> null
        EditorType.PRODUCT -> "Código del material"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardColor,
        title = {
            Text(
                if (editingId == null) "Agregar $title"
                else "Editar $title",
                color = MainText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it },
                    label = { Text("Identificador") },
                    enabled = editingId == null,
                    singleLine = true,
                    colors = darkFieldColors()
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = {
                        Text(
                            when (type) {
                                EditorType.PRODUCT -> "Nombre del material"
                                else -> "Nombre"
                            }
                        )
                    },
                    singleLine = true,
                    colors = darkFieldColors()
                )

                if (extraLabel != null) {
                    OutlinedTextField(
                        value = extra,
                        onValueChange = { extra = it },
                        label = { Text(extraLabel) },
                        singleLine = true,
                        colors = darkFieldColors()
                    )
                }

                if (type != EditorType.PRODUCT) {
                    OutlinedTextField(
                        value = order,
                        onValueChange = { order = it },
                        label = { Text("Orden de visualización") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        colors = darkFieldColors()
                    )
                }

                if (type == EditorType.PRODUCT) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Descripción") },
                        minLines = 2,
                        colors = darkFieldColors()
                    )
                }

                validation?.let {
                    Text(it, color = Color(0xFFFF8179))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        id.isBlank() -> validation = "Ingresa un identificador."
                        name.isBlank() -> validation = "Ingresa un nombre."
                        type == EditorType.PRODUCT && extra.isBlank() ->
                            validation = "Ingresa el código del material."
                        type == EditorType.FUNCTIONALITY && extra.isBlank() ->
                            validation = "Ingresa el prefijo."
                        order.toIntOrNull() == null ->
                            validation = "El orden debe ser un número."
                        else -> onSave(
                            id.trim(),
                            name.trim(),
                            extra.trim(),
                            description.trim(),
                            order.toInt()
                        )
                    }
                }
            ) {
                Text("Guardar", color = Orange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Muted)
            }
        }
    )
}

@Composable
private fun EmptyState(message: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 35.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = Muted)
    }
}

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MainText,
    unfocusedTextColor = MainText,
    focusedBorderColor = Orange,
    unfocusedBorderColor = BorderDark,
    focusedLabelColor = Orange,
    unfocusedLabelColor = Muted,
    cursorColor = Orange,
    focusedContainerColor = Navy,
    unfocusedContainerColor = Navy
)