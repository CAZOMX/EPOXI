
package com.epoxicotiza.app.data.quotes

import java.math.BigDecimal
import java.math.RoundingMode

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Renglón de una cotización histórica.
 */
data class QuoteHistoryLine(
    val productId: String = "",
    val kitId: String = "",
    val articleName: String = "",
    val code: String = "",
    val description: String = "",
    val quantity: Int = 0,
    val unitListPrice: Double = 0.0,
    val unitIva: Double = 0.0,
    val unitTotal: Double = 0.0,
    val lineSubtotal: Double = 0.0,
    val lineIva: Double = 0.0,
    val lineTotal: Double = 0.0
)

/**
 * Datos de una cotización histórica.
 */
data class QuoteHistoryItem(
    val id: String = "",
    val quoteNumber: String = "",
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val attendedBy: String = "",
    val projectName: String = "",
    val areaSquareMeters: Double = 0.0,
    val quoteType: String = "",
    val status: String = "DRAFT",
    val priceListId: String = "",
    val priceListName: String = "",
    val priceListValidFrom: String = "",
    val subtotal: Double = 0.0,
    val iva: Double = 0.0,
    val total: Double = 0.0,
    val currency: String = "MXN",
    val installationIncluded: Boolean = false,
    val installationPending: Boolean = false,
    val totalIncludesInstallation: Boolean = false,
    val createdAtMillis: Long = 0L,
    val items: List<QuoteHistoryLine> = emptyList()
)

object QuoteHistoryRepository {

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance("default")

    // ==========================================
    // CONSULTAR COTIZACIONES
    // ==========================================

    fun getQuotes(
        onSuccess: (List<QuoteHistoryItem>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid.isNullOrBlank()) {
            onError(IllegalStateException("No hay una sesión iniciada."))
            return
        }

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { profile ->

                val isAdmin = profile.getString("role") == "admin"

                val query = if (isAdmin) {
                    db.collection("quotes")
                } else {
                    db.collection("quotes")
                        .whereEqualTo("createdBy", uid)
                }

                query.get()
                    .addOnSuccessListener { result ->

                        val quotes = result.documents
                            .map { document ->
                                document.toHistoryItem()
                            }
                            .sortedByDescending {
                                it.createdAtMillis
                            }

                        onSuccess(quotes)
                    }
                    .addOnFailureListener { exception ->
                        onError(exception)
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    // ==========================================
    // ELIMINAR COTIZACIÓN
    // SOLO ADMIN: DRAFT O CANCELLED
    // ==========================================

    fun deleteQuote(
        quoteId: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid.isNullOrBlank()) {
            onError(
                IllegalStateException("No hay una sesión iniciada.")
            )
            return
        }

        // Verificar rol del usuario.
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { profile ->

                if (profile.getString("role") != "admin") {
                    onError(
                        SecurityException(
                            "Solo un administrador puede eliminar cotizaciones."
                        )
                    )
                    return@addOnSuccessListener
                }

                val quoteRef = db.collection("quotes")
                    .document(quoteId)

                // Verificar que exista y que su estado permita eliminarla.
                quoteRef.get()
                    .addOnSuccessListener { quote ->

                        if (!quote.exists()) {
                            onError(
                                IllegalStateException(
                                    "La cotización ya no existe."
                                )
                            )
                            return@addOnSuccessListener
                        }

                        val status = quote.getString("status")

                        if (status != "DRAFT" && status != "CANCELLED") {
                            onError(
                                SecurityException(
                                    "Solo se pueden eliminar cotizaciones en borrador o canceladas."
                                )
                            )
                            return@addOnSuccessListener
                        }

                        // Consultar historial de cambios.
                        quoteRef.collection("statusHistory")
                            .get()
                            .addOnSuccessListener { history ->

                                val historyDocs = history.documents

                                fun deleteHistoryChunk(startIndex: Int) {

                                    if (startIndex >= historyDocs.size) {

                                        // Eliminar documento principal al final.
                                        quoteRef.delete()
                                            .addOnSuccessListener {
                                                onSuccess()
                                            }
                                            .addOnFailureListener { exception ->
                                                onError(exception)
                                            }

                                        return
                                    }

                                    val endIndex = minOf(
                                        startIndex + 450,
                                        historyDocs.size
                                    )

                                    val batch = db.batch()

                                    for (index in startIndex until endIndex) {
                                        batch.delete(
                                            historyDocs[index].reference
                                        )
                                    }

                                    batch.commit()
                                        .addOnSuccessListener {
                                            deleteHistoryChunk(endIndex)
                                        }
                                        .addOnFailureListener { exception ->
                                            onError(exception)
                                        }
                                }

                                deleteHistoryChunk(0)
                            }
                            .addOnFailureListener { exception ->
                                onError(exception)
                            }
                    }
                    .addOnFailureListener { exception ->
                        onError(exception)
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    // ==========================================
    // CONVERTIR DOCUMENTO A MODELO
    // ==========================================

    private fun DocumentSnapshot.toHistoryItem(): QuoteHistoryItem {

        val itemMaps = (get("items") as? List<*>)
            .orEmpty()
            .mapNotNull { it as? Map<*, *> }

        val historyLines = itemMaps.map { item ->

            val quantity = item.intValue("quantity")

            val storedUnitTotal = item.doubleValue("unitTotal")

            val unitListPrice = item.doubleValue(
                "unitListPrice",
                fallback = storedUnitTotal
            )

            val unitIva = item.doubleValue("unitIva")

            val unitTotal = roundMoney(
                unitListPrice + unitIva
            )

            val lineSubtotal = item.doubleValue(
                "lineSubtotal",
                fallback = unitListPrice * quantity
            )

            val lineIva = item.doubleValue(
                "lineIva",
                fallback = unitIva * quantity
            )

            val lineTotal = roundMoney(
                lineSubtotal + lineIva
            )

            QuoteHistoryLine(
                productId = item.stringValue("productId"),
                kitId = item.stringValue("kitId"),
                articleName = item.stringValue("articleName"),
                code = item.stringValue("code"),
                description = item.stringValue("description"),
                quantity = quantity,
                unitListPrice = unitListPrice,
                unitIva = unitIva,
                unitTotal = unitTotal,
                lineSubtotal = lineSubtotal,
                lineIva = lineIva,
                lineTotal = lineTotal
            )
        }

        val calculatedSubtotal = historyLines.sumOf {
            it.lineSubtotal
        }

        val calculatedIva = historyLines.sumOf {
            it.lineIva
        }

        val createdAtMillis = getTimestamp("createdAt")
            ?.toDate()
            ?.time
            ?: (get("createdAtMillis") as? Number)?.toLong()
            ?: 0L

        val subtotal = getDouble("subtotal")
            ?: calculatedSubtotal

        val iva = getDouble("iva")
            ?: calculatedIva

        val consistentTotal = roundMoney(
            subtotal + iva
        )

        return QuoteHistoryItem(
            id = id,
            quoteNumber = getString("quoteNumber") ?: id,
            customerName = getString("customerName") ?: "",
            phone = getString("phone") ?: "",
            address = getString("address") ?: "",
            attendedBy = getString("attendedBy") ?: "",
            projectName = getString("projectName") ?: "",
            areaSquareMeters = getDouble("areaSquareMeters") ?: 0.0,
            quoteType = getString("quoteType") ?: "",
            status = getString("status") ?: "DRAFT",
            priceListId = getString("priceListId") ?: "",
            priceListName = getString("priceListName") ?: "",
            priceListValidFrom = getString("priceListValidFrom") ?: "",
            subtotal = subtotal,
            iva = iva,
            total = consistentTotal,
            currency = getString("currency")
                ?: itemMaps.firstOrNull()?.stringValue("currency")
                ?: "MXN",
            installationIncluded = getBoolean("installationIncluded") ?: false,
            installationPending = getBoolean("installationPending") ?: false,
            totalIncludesInstallation = getBoolean("totalIncludesInstallation") ?: false,
            createdAtMillis = createdAtMillis,
            items = historyLines
        )
    }

    // ==========================================
    // CONVERSIONES
    // ==========================================

    private fun Map<*, *>.stringValue(key: String): String {
        return this[key] as? String ?: ""
    }

    private fun Map<*, *>.intValue(key: String): Int {
        return (this[key] as? Number)?.toInt() ?: 0
    }

    private fun Map<*, *>.doubleValue(
        key: String,
        fallback: Double = 0.0
    ): Double {
        return (this[key] as? Number)?.toDouble() ?: fallback
    }

    private fun roundMoney(value: Double): Double {
        return BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
    }
}
