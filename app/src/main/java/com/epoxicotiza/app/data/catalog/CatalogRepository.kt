
package com.epoxicotiza.app.data.catalog

import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot

// ==========================================
// MODELO DE FUNCIONALIDAD
// ==========================================

data class CatalogFunctionality(
    val id: String,
    val name: String,
    val prefix: String,
    val sortOrder: Int,
    val active: Boolean
)

// ==========================================
// MODELO DE KIT COMERCIAL
// ==========================================

data class CatalogKit(
    val id: String,
    val functionalityId: String,
    val name: String,
    val sortOrder: Int,
    val active: Boolean
)

// ==========================================
// MODELO DE PRODUCTO
// ==========================================

data class CatalogProduct(
    val id: String,
    val kitId: String,
    val code: String,
    val articleName: String,
    val description: String,
    val active: Boolean
)

// ==========================================
// REPOSITORIO DE CONSULTA DEL CATÁLOGO
// ==========================================

object CatalogRepository {

    private const val TAG = "CATALOG_DEBUG"

    // IMPORTANTE: Base de datos Enterprise default
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

    // ======================================
    // 1. OBTENER FUNCIONALIDADES
    // ======================================

    fun getFunctionalities(
        onSuccess: (List<CatalogFunctionality>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        Log.d(TAG, "Consultando funcionalidades...")

        db.collection("functionalities")
            .get()
            .addOnSuccessListener { snapshot ->

                Log.d(
                    TAG,
                    "Funcionalidades encontradas: ${snapshot.size()}"
                )

                val functionalities = snapshot.documents
                    .mapNotNull { document ->

                        val name = document.getString("name")
                            ?: return@mapNotNull null

                        CatalogFunctionality(
                            id = document.getString("functionalityId")
                                ?: document.id,

                            name = name,

                            prefix = document.getString("prefix")
                                ?: "",

                            sortOrder = (
                                    document.getLong("sortOrder") ?: 0L
                                    ).toInt(),

                            active = document.getBoolean("active")
                                ?: false
                        )
                    }
                    .filter { it.active }
                    .sortedBy { it.sortOrder }

                functionalities.forEach {
                    Log.d(
                        TAG,
                        "Funcionalidad: ${it.name} | ID: [${it.id}]"
                    )
                }

                onSuccess(functionalities)
            }
            .addOnFailureListener { exception ->

                Log.e(
                    TAG,
                    "Error al consultar funcionalidades",
                    exception
                )

                onError(exception)
            }
    }

    // ======================================
    // 2. OBTENER KITS DE UNA FUNCIONALIDAD
    // ======================================


    fun getKits(
        functionalityId: String,
        onSuccess: (List<CatalogKit>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val cleanId = functionalityId.trim()

        Log.d("CATALOG_DEBUG", "================================")
        Log.d("CATALOG_DEBUG", "Funcionalidad seleccionada: [$cleanId]")

        if (cleanId.isBlank()) {
            onError(
                IllegalArgumentException(
                    "El ID de la funcionalidad está vacío."
                )
            )
            return
        }

        // Consultar todos los kits para diagnosticar
        // la correspondencia de functionalityId.
        db.collection("kits")
            .get()
            .addOnSuccessListener { snapshot ->

                Log.d(
                    "CATALOG_DEBUG",
                    "Total de documentos en kits: ${snapshot.size()}"
                )

                val matchingDocuments = snapshot.documents.filter { document ->

                    val storedId = document
                        .getString("functionalityId")
                        ?.trim()

                    Log.d(
                        "CATALOG_DEBUG",
                        "Documento: ${document.id} | " +
                                "functionalityId: [$storedId] | " +
                                "active: ${document.getBoolean("active")}"
                    )

                    storedId.equals(cleanId, ignoreCase = true)
                }

                Log.d(
                    "CATALOG_DEBUG",
                    "Kits relacionados con [$cleanId]: ${matchingDocuments.size}"
                )

                val kits = matchingDocuments
                    .mapNotNull { document ->

                        val name = document.getString("name")
                            ?: return@mapNotNull null

                        CatalogKit(
                            id = document.getString("kitId")
                                ?: document.id,

                            functionalityId = document.getString(
                                "functionalityId"
                            ) ?: "",

                            name = name,

                            sortOrder = (
                                    document.getLong("sortOrder") ?: 0L
                                    ).toInt(),

                            active = document.getBoolean("active")
                                ?: false
                        )
                    }
                    .filter { it.active }
                    .sortedBy { it.sortOrder }

                Log.d(
                    "CATALOG_DEBUG",
                    "Kits activos encontrados: ${kits.size}"
                )

                onSuccess(kits)
            }
            .addOnFailureListener { exception ->

                Log.e(
                    "CATALOG_DEBUG",
                    "Error consultando la colección kits",
                    exception
                )

                onError(exception)
            }
    }

    // ======================================
    // 3. OBTENER PRODUCTOS DE UN KIT
    // ======================================

    fun getProducts(
        kitId: String,
        onSuccess: (List<CatalogProduct>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        val cleanKitId = kitId.trim()

        Log.d(
            TAG,
            "Buscando productos del kit: [$cleanKitId]"
        )

        if (cleanKitId.isBlank()) {
            onError(
                IllegalArgumentException(
                    "El identificador del kit está vacío."
                )
            )
            return
        }

        db.collection("products")
            .whereEqualTo("kitId", cleanKitId)
            .get()
            .addOnSuccessListener { snapshot ->

                Log.d(
                    TAG,
                    "Productos encontrados: ${snapshot.size()}"
                )

                val products = snapshot.documents
                    .mapNotNull { document ->

                        val articleName = document.getString("articleName")
                            ?: return@mapNotNull null

                        CatalogProduct(
                            id = document.getString("productId")
                                ?: document.id,

                            kitId = document.getString("kitId")
                                ?: "",

                            code = document.getString("code")
                                ?: "",

                            articleName = articleName,

                            description = document.getString("description")
                                ?: "",

                            active = document.getBoolean("active")
                                ?: false
                        )
                    }
                    .filter { it.active }
                    .sortedBy { it.articleName.lowercase() }

                Log.d(
                    TAG,
                    "Productos activos: ${products.size}"
                )

                onSuccess(products)
            }
            .addOnFailureListener { exception ->

                Log.e(
                    TAG,
                    "Error al consultar productos del kit $cleanKitId",
                    exception
                )

                onError(exception)
            }
    }

    // ======================================
    // 4. OBTENER TODOS LOS PRODUCTOS
    // DE UNA FUNCIONALIDAD
    // SIN AGRUPARLOS POR KIT
    // ======================================

    fun getProductsByFunctionality(
        functionalityId: String,
        onSuccess: (List<CatalogProduct>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        val cleanFunctionalityId = functionalityId.trim()

        Log.d(
            TAG,
            "Buscando todos los productos de: [$cleanFunctionalityId]"
        )

        if (cleanFunctionalityId.isBlank()) {
            onError(
                IllegalArgumentException(
                    "El identificador de la funcionalidad está vacío."
                )
            )
            return
        }

        // Primero consultar los kits de la funcionalidad.
        db.collection("kits")
            .whereEqualTo(
                "functionalityId",
                cleanFunctionalityId
            )
            .get()
            .addOnSuccessListener { kitsSnapshot ->

                val kitIds = kitsSnapshot.documents
                    .filter {
                        it.getBoolean("active") != false
                    }
                    .mapNotNull { document ->
                        document.getString("kitId")
                            ?: document.id
                    }
                    .distinct()

                Log.d(
                    TAG,
                    "Kits encontrados para productos: ${kitIds.size}"
                )

                if (kitIds.isEmpty()) {
                    onSuccess(emptyList())
                    return@addOnSuccessListener
                }

                // Firestore admite hasta 30 valores en whereIn.
                // Dividimos la consulta en grupos de 30.

                val productTasks = kitIds.chunked(30).map { ids ->

                    db.collection("products")
                        .whereIn("kitId", ids)
                        .get()
                }

                Tasks.whenAllSuccess<QuerySnapshot>(productTasks)
                    .addOnSuccessListener { snapshots ->

                        val products = snapshots
                            .flatMap { it.documents }
                            .distinctBy { it.id }
                            .mapNotNull { document ->

                                val articleName =
                                    document.getString("articleName")
                                        ?: return@mapNotNull null

                                CatalogProduct(
                                    id = document.getString("productId")
                                        ?: document.id,

                                    kitId = document.getString("kitId")
                                        ?: "",

                                    code = document.getString("code")
                                        ?: "",

                                    articleName = articleName,

                                    description = document.getString(
                                        "description"
                                    ) ?: "",

                                    active = document.getBoolean("active")
                                        ?: false
                                )
                            }
                            .filter { it.active }
                            .sortedBy {
                                it.articleName.lowercase()
                            }

                        Log.d(
                            TAG,
                            "Productos de la funcionalidad: ${products.size}"
                        )

                        onSuccess(products)
                    }
                    .addOnFailureListener { exception ->

                        Log.e(
                            TAG,
                            "Error al consultar productos por funcionalidad",
                            exception
                        )

                        onError(exception)
                    }
            }
            .addOnFailureListener { exception ->

                Log.e(
                    TAG,
                    "Error al consultar kits de la funcionalidad",
                    exception
                )

                onError(exception)
            }
    }
}
