
package com.epoxicotiza.app.data.quotes

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

// ==========================================
// MODELO DE MATERIAL DEL HISTORIAL
// ==========================================

data class QuoteHistoryLine(
    val articleName: String,
    val code: String,
    val quantity: Int,
    val unitTotal: Double,
    val lineTotal: Double
)

// ==========================================
// MODELO DE COTIZACIÓN DEL HISTORIAL
// ==========================================

data class QuoteHistoryItem(
    val id: String,
    val quoteNumber: String,
    val customerName: String,
    val phone: String,
    val projectName: String,
    val status: String,
    val total: Double,
    val currency: String,
    val createdAtMillis: Long,
    val items: List<QuoteHistoryLine>
)

// ==========================================
// REPOSITORIO DEL HISTORIAL
// ==========================================

object QuoteHistoryRepository {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

    // ======================================
    // CONSULTAR COTIZACIONES
    // ======================================

    fun getQuotes(
        onSuccess: (List<QuoteHistoryItem>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        val uid = FirebaseAuth
            .getInstance()
            .currentUser
            ?.uid

        if (uid.isNullOrBlank()) {
            onError(
                IllegalStateException(
                    "Debes iniciar sesión para consultar el historial."
                )
            )
            return
        }

        // Primero verificar el rol del usuario.
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { profile ->

                if (!profile.exists()) {
                    onError(
                        IllegalStateException(
                            "No se encontró el perfil del usuario."
                        )
                    )
                    return@addOnSuccessListener
                }

                val role = profile.getString("role")

                if (role != "admin" && role != "user") {
                    onError(
                        SecurityException(
                            "El usuario no tiene un rol válido."
                        )
                    )
                    return@addOnSuccessListener
                }

                // El administrador consulta todas las cotizaciones.
                // El usuario normal consulta solamente las propias.
                val query: Query = if (role == "admin") {

                    db.collection("quotes")

                } else {

                    db.collection("quotes")
                        .whereEqualTo("createdBy", uid)
                }

                query.get()
                    .addOnSuccessListener { snapshot ->

                        val result: List<QuoteHistoryItem> =
                            snapshot.documents.map { document ->

                                // Obtener los materiales guardados.
                                val rawItems: List<*> =
                                    document.get("items") as? List<*>
                                        ?: emptyList<Any>()

                                val historyLines: List<QuoteHistoryLine> =
                                    rawItems.mapNotNull { rawItem ->

                                        val item =
                                            rawItem as? Map<*, *>
                                                ?: return@mapNotNull null

                                        QuoteHistoryLine(
                                            articleName =
                                                item["articleName"] as? String
                                                    ?: "Material",

                                            code =
                                                item["code"] as? String
                                                    ?: "",

                                            quantity =
                                                (item["quantity"] as? Number)
                                                    ?.toInt()
                                                    ?: 0,

                                            unitTotal =
                                                (item["unitTotal"] as? Number)
                                                    ?.toDouble()
                                                    ?: 0.0,

                                            lineTotal =
                                                (item["lineTotal"] as? Number)
                                                    ?.toDouble()
                                                    ?: 0.0
                                        )
                                    }

                                QuoteHistoryItem(
                                    id = document.id,

                                    quoteNumber =
                                        document.getString("quoteNumber")
                                            ?: document.id,

                                    customerName =
                                        document.getString("customerName")
                                            ?: "Sin cliente",

                                    phone =
                                        document.getString("phone")
                                            ?: "",

                                    projectName =
                                        document.getString("projectName")
                                            ?: "Sin proyecto",

                                    status =
                                        document.getString("status")
                                            ?: "DRAFT",

                                    total =
                                        (document.get("total") as? Number)
                                            ?.toDouble()
                                            ?: 0.0,

                                    currency =
                                        document.getString("currency")
                                            ?: "MXN",

                                    createdAtMillis =
                                        document.getTimestamp("createdAt")
                                            ?.toDate()
                                            ?.time
                                            ?: 0L,

                                    items = historyLines
                                )
                            }

                        // Ordenar de más reciente a más antigua.
                        onSuccess(
                            result.sortedByDescending {
                                it.createdAtMillis
                            }
                        )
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

