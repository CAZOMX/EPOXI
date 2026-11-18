
package com.epoxicotiza.app.data.catalog
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.QuerySnapshot

import com.google.firebase.firestore.FirebaseFirestore

// MODELO DE FUNCIONALIDAD

data class CatalogFunctionality(
    val id: String,
    val name: String,
    val prefix: String,
    val sortOrder: Int,
    val active: Boolean
)

// MODELO DE KIT COMERCIAL

data class CatalogKit(
    val id: String,
    val functionalityId: String,
    val name: String,
    val sortOrder: Int,
    val active: Boolean
)

// MODELO DE PRODUCTO

data class CatalogProduct(
    val id: String,
    val kitId: String,
    val code: String,
    val articleName: String,
    val description: String,
    val active: Boolean
)

// REPOSITORIO DE FIRESTORE

object CatalogRepository {

    // IMPORTANTE: utilizamos nuestra base Enterprise "default"

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

    // 1. OBTENER FUNCIONALIDADES

    fun getFunctionalities(
        onSuccess: (List<CatalogFunctionality>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        db.collection("functionalities")
            .get()
            .addOnSuccessListener { snapshot ->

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

                            sortOrder = (document.getLong("sortOrder")
                                ?: 0L).toInt(),

                            active = document.getBoolean("active")
                                ?: false
                        )
                    }
                    .filter { it.active }
                    .sortedBy { it.sortOrder }

                onSuccess(functionalities)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    // 2. OBTENER KITS DE UNA FUNCIONALIDAD

    fun getKits(
        functionalityId: String,
        onSuccess: (List<CatalogKit>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        db.collection("kits")
            .whereEqualTo("functionalityId", functionalityId)
            .get()
            .addOnSuccessListener { snapshot ->

                val kits = snapshot.documents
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

                            sortOrder = (document.getLong("sortOrder")
                                ?: 0L).toInt(),

                            active = document.getBoolean("active")
                                ?: false
                        )
                    }
                    .filter { it.active }
                    .sortedBy { it.sortOrder }

                onSuccess(kits)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    // 3. OBTENER PRODUCTOS DE UN KIT

    fun getProducts(
        kitId: String,
        onSuccess: (List<CatalogProduct>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        db.collection("products")
            .whereEqualTo("kitId", kitId)
            .get()
            .addOnSuccessListener { snapshot ->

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
                    .sortedBy { it.articleName }

                onSuccess(products)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

// OBTENER TODOS LOS MATERIALES DE UNA FUNCIONALIDAD,
// SIN MOSTRARLOS AGRUPADOS POR KIT

    fun getProductsByFunctionality(
        functionalityId: String,
        onSuccess: (List<CatalogProduct>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        // Primero encontramos los kits pertenecientes
        // a la funcionalidad seleccionada.

        db.collection("kits")
            .whereEqualTo("functionalityId", functionalityId)
            .get()
            .addOnSuccessListener { kitsSnapshot ->

                val kitIds = kitsSnapshot.documents
                    .filter { it.getBoolean("active") != false }
                    .mapNotNull { document ->
                        document.getString("kitId") ?: document.id
                    }
                    .distinct()

                if (kitIds.isEmpty()) {
                    onSuccess(emptyList())
                    return@addOnSuccessListener
                }

                // Firestore admite hasta 30 valores en whereIn.
                // Dividimos los IDs en grupos para permitir
                // que el catálogo pueda crecer.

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

                                    description = document.getString("description")
                                        ?: "",

                                    active = document.getBoolean("active")
                                        ?: false
                                )
                            }
                            .filter { it.active }
                            .sortedBy { it.articleName }

                        onSuccess(products)
                    }
                    .addOnFailureListener { exception ->
                        onError(exception)
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

}
