
package com.epoxicotiza.app.data.catalog

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

// ==========================================
// MODELO DE PRECIO PARA LAS COTIZACIONES
// ==========================================

data class CatalogPrice(
    val id: String,
    val productId: String,
    val priceListId: String,
    val priceListName: String,
    val validFrom: String,
    val currency: String,
    val listPrice: Double,
    val iva: Double,
    val total: Double
)

// ==========================================
// REPOSITORIO DE CONSULTA DE PRECIOS
// ==========================================

object PriceRepository {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

    // Obtener los precios de los productos seleccionados.
    fun getPricesForProducts(
        productIds: List<String>,
        onSuccess: (Map<String, CatalogPrice>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        val ids = productIds
            .filter { it.isNotBlank() }
            .distinct()

        if (ids.isEmpty()) {
            onSuccess(emptyMap())
            return
        }

        // Obtener la lista activa.
        db.collection("priceLists")
            .whereEqualTo("active", true)
            .get()
            .addOnSuccessListener priceListListener@{ listSnapshot ->

                val activeList = listSnapshot.documents
                    .mapNotNull { document ->

                        val id =
                            document.getString("priceListId")
                                ?: document.id

                        if (id.isBlank()) {
                            return@mapNotNull null
                        }

                        Triple(
                            id,
                            document.getString("name")
                                ?: "Lista de precios",
                            document.getString("validFrom")
                                ?: ""
                        )
                    }
                    .maxByOrNull { it.third }

                if (activeList == null) {
                    onSuccess(emptyMap())
                    return@priceListListener
                }

                val activeListId = activeList.first

                // Consultar en grupos de máximo 30 productos.
                val tasks = ids.chunked(30).map { chunk ->

                    db.collection("prices")
                        .whereIn("productId", chunk)
                        .get()
                }

                Tasks.whenAllSuccess<QuerySnapshot>(tasks)
                    .addOnSuccessListener resultListener@{ snapshots ->

                        val prices = snapshots
                            .flatMap { it.documents }
                            .mapNotNull { document ->

                                val productId =
                                    document.getString("productId")
                                        ?: return@mapNotNull null

                                val priceListId =
                                    document.getString("priceListId")
                                        ?: return@mapNotNull null

                                // Solo precios de la lista activa.
                                if (priceListId != activeListId) {
                                    return@mapNotNull null
                                }

                                if (
                                    document.getBoolean("active") == false
                                ) {
                                    return@mapNotNull null
                                }

                                val listPrice =
                                    (document.get("listPrice") as? Number)
                                        ?.toDouble()
                                        ?: return@mapNotNull null

                                val iva =
                                    (document.get("iva") as? Number)
                                        ?.toDouble()
                                        ?: return@mapNotNull null

                                val total =
                                    (document.get("total") as? Number)
                                        ?.toDouble()
                                        ?: return@mapNotNull null

                                CatalogPrice(
                                    id = document.getString("priceId")
                                        ?: document.id,

                                    productId = productId,
                                    priceListId = priceListId,
                                    priceListName = activeList.second,
                                    validFrom = activeList.third,

                                    currency = document.getString("currency")
                                        ?: "MXN",

                                    listPrice = listPrice,
                                    iva = iva,
                                    total = total
                                )
                            }
                            .associateBy { it.productId }

                        onSuccess(prices)
                    }
                    .addOnFailureListener(onError)
            }
            .addOnFailureListener(onError)
    }
}


data class AdminPriceList(
    val id: String,
    val name: String,
    val source: String,
    val validFrom: String,
    val scope: String,
    val currency: String
)

data class AdminPriceItem(
    val productId: String,
    val kitId: String,
    val code: String,
    val productName: String,
    val priceDocumentId: String?,
    val listPrice: Double?,
    val iva: Double?,
    val total: Double?,
    val currency: String
) {

    val hasPrice: Boolean
        get() = priceDocumentId != null &&
                listPrice != null &&
                iva != null &&
                total != null
}

data class AdminPriceCatalog(
    val priceList: AdminPriceList,
    val products: List<AdminPriceItem>
)

// ==========================================
// REPOSITORIO ADMINISTRATIVO
// ==========================================

object PriceAdminRepository {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

    // ======================================
    // VERIFICAR ADMINISTRADOR
    // ======================================

    private fun requireAdmin(
        onAdmin: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {

        val uid = FirebaseAuth
            .getInstance()
            .currentUser
            ?.uid

        if (uid.isNullOrBlank()) {
            onError(
                IllegalStateException(
                    "Debes iniciar sesión."
                )
            )
            return
        }

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

                if (document.getString("role") != "admin") {

                    onError(
                        SecurityException(
                            "No tienes permisos de administrador."
                        )
                    )

                } else {
                    onAdmin(uid)
                }
            }
            .addOnFailureListener(onError)
    }

    // ======================================
    // CARGAR CATÁLOGO Y PRECIOS
    // ======================================

    fun loadCurrentCatalog(
        onSuccess: (AdminPriceCatalog) -> Unit,
        onError: (Exception) -> Unit
    ) {

        requireAdmin(
            onAdmin = {

                db.collection("priceLists")
                    .whereEqualTo("active", true)
                    .get()
                    .addOnSuccessListener listListener@{ listSnapshot ->

                        val listDocument = listSnapshot.documents
                            .maxByOrNull {
                                it.getString("validFrom") ?: ""
                            }

                        if (listDocument == null) {

                            onError(
                                IllegalStateException(
                                    "No existe una lista activa."
                                )
                            )

                            return@listListener
                        }

                        val listId =
                            listDocument.getString("priceListId")
                                ?: listDocument.id

                        val priceList = AdminPriceList(
                            id = listId,

                            name = listDocument.getString("name")
                                ?: "Lista de precios",

                            source = listDocument.getString("source")
                                ?: "",

                            validFrom = listDocument.getString("validFrom")
                                ?: "",

                            scope = listDocument.getString("scope")
                                ?: "",

                            currency = listDocument.getString("currency")
                                ?: "MXN"
                        )

                        val productsTask =
                            db.collection("products").get()

                        val pricesTask =
                            db.collection("prices")
                                .whereEqualTo("priceListId", listId)
                                .get()

                        Tasks.whenAllSuccess<QuerySnapshot>(
                            listOf(productsTask, pricesTask)
                        )
                            .addOnSuccessListener dataListener@{ results ->

                                val productSnapshot = results[0]
                                val priceSnapshot = results[1]

                                val pricesByProduct =
                                    priceSnapshot.documents
                                        .filter {
                                            it.getBoolean("active") != false
                                        }
                                        .associateBy {
                                            it.getString("productId") ?: ""
                                        }

                                val products =
                                    productSnapshot.documents
                                        .mapNotNull { document ->

                                            val productId =
                                                document.getString("productId")
                                                    ?: document.id

                                            val productName =
                                                document.getString("articleName")
                                                    ?: return@mapNotNull null

                                            if (
                                                document.getBoolean("active") ==
                                                false
                                            ) {
                                                return@mapNotNull null
                                            }

                                            val price =
                                                pricesByProduct[productId]

                                            AdminPriceItem(
                                                productId = productId,

                                                kitId = document.getString("kitId")
                                                    ?: "",

                                                code = document.getString("code")
                                                    ?: "",

                                                productName = productName,

                                                priceDocumentId = price?.id,

                                                listPrice =
                                                    (price?.get("listPrice")
                                                            as? Number)?.toDouble(),

                                                iva =
                                                    (price?.get("iva")
                                                            as? Number)?.toDouble(),

                                                total =
                                                    (price?.get("total")
                                                            as? Number)?.toDouble(),

                                                currency =
                                                    price?.getString("currency")
                                                        ?: priceList.currency
                                            )
                                        }
                                        .sortedBy {
                                            it.productName.lowercase()
                                        }

                                onSuccess(
                                    AdminPriceCatalog(
                                        priceList = priceList,
                                        products = products
                                    )
                                )
                            }
                            .addOnFailureListener(onError)
                    }
                    .addOnFailureListener(onError)
            },
            onError = onError
        )
    }

    // ======================================
    // GUARDAR O ACTUALIZAR UN PRECIO
    // ======================================

    fun savePrice(
        item: AdminPriceItem,
        priceList: AdminPriceList,
        listPrice: Double,
        iva: Double,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        if (!listPrice.isFinite() || listPrice <= 0.0) {
            onError(
                IllegalArgumentException(
                    "El precio debe ser mayor que cero."
                )
            )
            return
        }

        if (!iva.isFinite() || iva < 0.0) {
            onError(
                IllegalArgumentException(
                    "El IVA no puede ser negativo."
                )
            )
            return
        }

        val roundedPrice = BigDecimal.valueOf(listPrice)
            .setScale(2, RoundingMode.HALF_UP)

        val roundedIva = BigDecimal.valueOf(iva)
            .setScale(2, RoundingMode.HALF_UP)

        val total = roundedPrice
            .add(roundedIva)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()

        requireAdmin(
            onAdmin = { uid ->

                db.collection("priceLists")
                    .document(priceList.id)
                    .get()
                    .addOnSuccessListener listCheck@{ listDocument ->

                        if (
                            !listDocument.exists() ||
                            listDocument.getBoolean("active") != true
                        ) {

                            onError(
                                IllegalStateException(
                                    "La lista ya no está activa."
                                )
                            )

                            return@listCheck
                        }

                        db.collection("products")
                            .document(item.productId)
                            .get()
                            .addOnSuccessListener productCheck@{ productDocument ->

                                if (!productDocument.exists()) {

                                    onError(
                                        IllegalStateException(
                                            "El producto no existe."
                                        )
                                    )

                                    return@productCheck
                                }

                                val documentId =
                                    item.priceDocumentId
                                        ?: "PRC-${item.code}-${priceList.id}"

                                val data = hashMapOf<String, Any>(
                                    "priceId" to documentId,
                                    "productId" to item.productId,
                                    "kitId" to item.kitId,
                                    "code" to item.code,
                                    "productName" to item.productName,
                                    "priceListId" to priceList.id,
                                    "currency" to priceList.currency,
                                    "listPrice" to roundedPrice.toDouble(),
                                    "iva" to roundedIva.toDouble(),
                                    "total" to total,
                                    "active" to true,
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                    "updatedBy" to uid
                                )

                                db.collection("prices")
                                    .document(documentId)
                                    .set(data, SetOptions.merge())
                                    .addOnSuccessListener {
                                        onSuccess()
                                    }
                                    .addOnFailureListener(onError)
                            }
                            .addOnFailureListener(onError)
                    }
                    .addOnFailureListener(onError)
            },
            onError = onError
        )
    }

    // ======================================
    // CREAR NUEVA LISTA DE PRECIOS
    // ======================================

    fun createNewPriceList(
        name: String,
        source: String,
        validFrom: String,
        scope: String,
        currency: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        val cleanName = name.trim()
        val cleanSource = source.trim()
        val cleanDate = validFrom.trim()
        val cleanScope = scope.trim()
        val cleanCurrency = currency.trim().uppercase()

        if (
            cleanName.isBlank() ||
            cleanSource.isBlank() ||
            cleanScope.isBlank()
        ) {

            onError(
                IllegalArgumentException(
                    "Completa los campos obligatorios."
                )
            )

            return
        }

        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDate)) {

            onError(
                IllegalArgumentException(
                    "La fecha debe tener formato AAAA-MM-DD."
                )
            )

            return
        }

        if (cleanCurrency !in listOf("MXN", "USD")) {

            onError(
                IllegalArgumentException(
                    "La moneda debe ser MXN o USD."
                )
            )

            return
        }

        requireAdmin(
            onAdmin = { uid ->

                db.collection("priceLists")
                    .whereEqualTo("active", true)
                    .get()
                    .addOnSuccessListener activeListsListener@{ activeLists ->

                        val previousList = activeLists.documents
                            .maxByOrNull {
                                it.getString("validFrom") ?: ""
                            }

                        val previousListId =
                            previousList?.getString("priceListId")
                                ?: previousList?.id

                        // No interpretar precios de una moneda
                        // como si fueran de otra.
                        val previousCurrency =
                            previousList?.getString("currency")

                        if (
                            previousCurrency != null &&
                            previousCurrency != cleanCurrency
                        ) {

                            onError(
                                IllegalArgumentException(
                                    "No puedes cambiar la moneda al copiar una lista. Crea una lista independiente para la otra moneda."
                                )
                            )

                            return@activeListsListener
                        }

                        fun commitNewList(
                            previousPrices: List<DocumentSnapshot>
                        ) {

                            val operationCount =
                                activeLists.size() +
                                        previousPrices.size +
                                        1

                            if (operationCount > 500) {

                                onError(
                                    IllegalStateException(
                                        "La lista supera el límite de 500 operaciones de Firebase."
                                    )
                                )

                                return
                            }

                            val newListId =
                                "PL-${cleanDate.replace("-", "")}-" +
                                        UUID.randomUUID()
                                            .toString()
                                            .take(8)
                                            .uppercase()

                            val batch = db.batch()

                            // Desactivar listas anteriores.
                            activeLists.documents.forEach { document ->

                                batch.update(
                                    document.reference,
                                    "active",
                                    false
                                )
                            }

                            // Crear nueva lista.
                            val newListData = hashMapOf<String, Any>(
                                "priceListId" to newListId,
                                "name" to cleanName,
                                "source" to cleanSource,
                                "validFrom" to cleanDate,
                                "scope" to cleanScope,
                                "currency" to cleanCurrency,
                                "active" to true,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "createdBy" to uid,
                                "copiedFromPriceListId" to
                                        (previousListId ?: "")
                            )

                            batch.set(
                                db.collection("priceLists")
                                    .document(newListId),
                                newListData
                            )

                            // Copiar precios anteriores.
                            previousPrices.forEach { oldDocument ->

                                val oldData =
                                    oldDocument.data?.toMutableMap()
                                        ?: return@forEach

                                val productId =
                                    oldDocument.getString("productId")
                                        ?: return@forEach

                                val code =
                                    oldDocument.getString("code")
                                        ?: productId.removePrefix("PRD-")

                                val newPriceId =
                                    "PRC-$code-$newListId"

                                oldData["priceId"] = newPriceId
                                oldData["productId"] = productId
                                oldData["priceListId"] = newListId
                                oldData["active"] = true
                                oldData["updatedAt"] =
                                    FieldValue.serverTimestamp()
                                oldData["updatedBy"] = uid
                                oldData["copiedFromPriceId"] =
                                    oldDocument.id

                                batch.set(
                                    db.collection("prices")
                                        .document(newPriceId),
                                    oldData
                                )
                            }

                            batch.commit()
                                .addOnSuccessListener {
                                    onSuccess()
                                }
                                .addOnFailureListener(onError)
                        }

                        if (previousListId == null) {

                            commitNewList(emptyList())

                        } else {

                            db.collection("prices")
                                .whereEqualTo(
                                    "priceListId",
                                    previousListId
                                )
                                .get()
                                .addOnSuccessListener pricesListener@{ snapshot ->

                                    val validPrices =
                                        snapshot.documents.filter {
                                            it.getBoolean("active") != false
                                        }

                                    commitNewList(validPrices)
                                }
                                .addOnFailureListener(onError)
                        }
                    }
                    .addOnFailureListener(onError)
            },
            onError = onError
        )
    }
}
