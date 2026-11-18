
package com.epoxicotiza.app.data.catalog

import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot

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

object PriceRepository {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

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

        // Obtener la lista de precios activa.
        db.collection("priceLists")
            .whereEqualTo("active", true)
            .get()
            .addOnSuccessListener priceListListener@{ listSnapshot ->

                val activeList = listSnapshot.documents
                    .mapNotNull { document ->

                        val id = document.getString("priceListId")
                            ?: document.id

                        if (id.isBlank()) {
                            return@mapNotNull null
                        }

                        Triple(
                            id,
                            document.getString("name") ?: "Lista de precios",
                            document.getString("validFrom") ?: ""
                        )
                    }
                    .maxByOrNull { it.third }

                if (activeList == null) {
                    onSuccess(emptyMap())
                    return@priceListListener
                }

                val activeListId = activeList.first

                // Consultar los precios por grupos de hasta 30 productos.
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

                                // Solo utilizar precios de la lista activa.
                                if (priceListId != activeListId) {
                                    return@mapNotNull null
                                }

                                if (document.getBoolean("active") == false) {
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
                    .addOnFailureListener { exception ->
                        onError(exception)
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }
}
