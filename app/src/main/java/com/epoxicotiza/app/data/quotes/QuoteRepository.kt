
package com.epoxicotiza.app.data.quotes

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ==========================================
// MODELOS
// ==========================================

data class QuoteLineSnapshot(
    val productId: String,
    val kitId: String,
    val code: String,
    val articleName: String,
    val description: String,
    val quantity: Int,
    val unitListPrice: Double,
    val unitIva: Double,
    val unitTotal: Double
)

data class QuoteSaveRequest(
    val customerName: String,
    val phone: String,
    val address: String,
    val projectName: String,
    val areaSquareMeters: Double,
    val quoteType: String,
    val priceListId: String,
    val priceListName: String,
    val priceListValidFrom: String,
    val currency: String,
    val installationIncluded: Boolean,
    val items: List<QuoteLineSnapshot>,
    val attendedBy: String = ""
)

data class SavedQuote(
    val quoteId: String,
    val quoteNumber: String
)

// ==========================================
// REPOSITORIO DE COTIZACIONES
// ==========================================

object QuoteRepository {

    private const val TAG = "COVERCRETE_CLIENTS"

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance("default")

    // ======================================
    // CÁLCULO DE IMPORTES
    // ======================================

    private fun calculateLineAmount(
        unitPrice: Double,
        quantity: Int
    ): BigDecimal {
        return BigDecimal.valueOf(unitPrice)
            .multiply(BigDecimal.valueOf(quantity.toLong()))
            .setScale(2, RoundingMode.HALF_UP)
    }

    // ======================================
    // GUARDAR COTIZACIÓN
    // ======================================

    fun saveQuote(
        request: QuoteSaveRequest,
        onSuccess: (SavedQuote) -> Unit,
        onError: (Exception) -> Unit
    ) {

        Log.d(TAG, "ENTRÓ A saveQuote")

        val uid = FirebaseAuth
            .getInstance()
            .currentUser
            ?.uid

        if (uid.isNullOrBlank()) {
            onError(
                IllegalStateException(
                    "Debes iniciar sesión para guardar la cotización."
                )
            )
            return
        }

        // ======================================
        // VALIDAR DATOS DEL CLIENTE
        // ======================================

        if (
            request.customerName.isBlank() ||
            request.phone.isBlank() ||
            request.projectName.isBlank()
        ) {
            onError(
                IllegalArgumentException(
                    "Faltan datos obligatorios del cliente o proyecto."
                )
            )
            return
        }

        if (
            !request.areaSquareMeters.isFinite() ||
            request.areaSquareMeters <= 0.0
        ) {
            onError(
                IllegalArgumentException(
                    "La superficie del proyecto no es válida."
                )
            )
            return
        }

        if (request.items.isEmpty()) {
            onError(
                IllegalArgumentException(
                    "La cotización debe contener al menos un material."
                )
            )
            return
        }

        if (
            request.priceListId.isBlank() ||
            request.priceListName.isBlank()
        ) {
            onError(
                IllegalArgumentException(
                    "No se identificó la lista de precios utilizada."
                )
            )
            return
        }

        if (request.currency !in listOf("MXN", "USD")) {
            onError(
                IllegalArgumentException(
                    "La moneda de la cotización no es válida."
                )
            )
            return
        }

        // ======================================
        // VALIDAR MATERIALES
        // ======================================

        for (item in request.items) {

            if (
                item.productId.isBlank() ||
                item.code.isBlank() ||
                item.articleName.isBlank() ||
                item.quantity <= 0
            ) {
                onError(
                    IllegalArgumentException(
                        "Hay un material con información incompleta."
                    )
                )
                return
            }

            if (
                !item.unitListPrice.isFinite() ||
                item.unitListPrice <= 0.0 ||
                !item.unitIva.isFinite() ||
                item.unitIva < 0.0 ||
                !item.unitTotal.isFinite() ||
                item.unitTotal <= 0.0
            ) {
                onError(
                    IllegalArgumentException(
                        "Hay un material con precios inválidos."
                    )
                )
                return
            }
        }

        // ======================================
        // EVITAR PRODUCTOS DUPLICADOS
        // ======================================

        if (
            request.items.map { it.productId }.distinct().size !=
            request.items.size
        ) {
            onError(
                IllegalArgumentException(
                    "La cotización contiene productos duplicados."
                )
            )
            return
        }

        // ======================================
        // CALCULAR IMPORTES
        // ======================================

        val subtotal = request.items.fold(BigDecimal.ZERO) { sum, item ->
            sum.add(
                calculateLineAmount(
                    item.unitListPrice,
                    item.quantity
                )
            )
        }.setScale(2, RoundingMode.HALF_UP)

        val ivaTotal = request.items.fold(BigDecimal.ZERO) { sum, item ->
            sum.add(
                calculateLineAmount(
                    item.unitIva,
                    item.quantity
                )
            )
        }.setScale(2, RoundingMode.HALF_UP)

        val total = request.items.fold(BigDecimal.ZERO) { sum, item ->
            sum.add(
                calculateLineAmount(
                    item.unitTotal,
                    item.quantity
                )
            )
        }.setScale(2, RoundingMode.HALF_UP)

        val totalUnits = request.items.sumOf {
            it.quantity
        }

        // ======================================
        // GENERAR NÚMERO DE COTIZACIÓN
        // ======================================

        val date = SimpleDateFormat(
            "yyyyMMdd",
            Locale.US
        ).format(Date())

        val suffix = UUID.randomUUID()
            .toString()
            .replace("-", "")
            .take(6)
            .uppercase()

        val quoteNumber = "COT-$date-$suffix"

        val quoteReference = db.collection("quotes")
            .document()

        // ======================================
        // PREPARAR MATERIALES
        // ======================================

        val itemsData = request.items.map { item ->

            val lineSubtotal = calculateLineAmount(
                item.unitListPrice,
                item.quantity
            )

            val lineIva = calculateLineAmount(
                item.unitIva,
                item.quantity
            )

            val lineTotal = calculateLineAmount(
                item.unitTotal,
                item.quantity
            )

            hashMapOf<String, Any>(
                "productId" to item.productId,
                "kitId" to item.kitId,
                "code" to item.code,
                "articleName" to item.articleName,
                "description" to item.description,

                "quantity" to item.quantity,

                // PRECIOS UNITARIOS CONGELADOS
                "unitListPrice" to item.unitListPrice,
                "unitIva" to item.unitIva,
                "unitTotal" to item.unitTotal,

                // IMPORTES POR CANTIDAD
                "lineSubtotal" to lineSubtotal.toDouble(),
                "lineIva" to lineIva.toDouble(),
                "lineTotal" to lineTotal.toDouble(),

                "currency" to request.currency,

                // REFERENCIA HISTÓRICA
                "priceListId" to request.priceListId,
                "priceListName" to request.priceListName,
                "priceListValidFrom" to request.priceListValidFrom
            )
        }

        // ======================================
        // DOCUMENTO PRINCIPAL DE COTIZACIÓN
        // ======================================

        val quoteData = hashMapOf<String, Any>(
            "quoteId" to quoteReference.id,
            "quoteNumber" to quoteNumber,

            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),

            "status" to "DRAFT",

            // CLIENTE
            "customerName" to request.customerName.trim(),
            "phone" to request.phone.trim(),
            "address" to request.address.trim(),
            "attendedBy" to request.attendedBy.trim(),

            // PROYECTO
            "projectName" to request.projectName.trim(),
            "areaSquareMeters" to request.areaSquareMeters,
            "quoteType" to request.quoteType,

            // LISTA DE PRECIOS
            "priceListId" to request.priceListId,
            "priceListName" to request.priceListName,
            "priceListValidFrom" to request.priceListValidFrom,

            // MATERIALES
            "items" to itemsData,
            "itemsCount" to request.items.size,
            "totalUnits" to totalUnits,

            // IMPORTES
            "currency" to request.currency,
            "subtotal" to subtotal.toDouble(),
            "iva" to ivaTotal.toDouble(),
            "total" to total.toDouble(),

            // INSTALACIÓN
            "installationIncluded" to request.installationIncluded,
            "installationPending" to request.installationIncluded,
            "totalIncludesInstallation" to false
        )

        // ======================================
        // GUARDAR CLIENTE Y COTIZACIÓN
        // ======================================

        val clientsCollection = db.collection("clients")
        val cleanPhone = request.phone.trim()

        Log.d(
            TAG,
            "Buscando cliente con teléfono: $cleanPhone"
        )

        clientsCollection
            .whereEqualTo("createdBy", uid)
            .whereEqualTo("phone", cleanPhone)
            .limit(1)
            .get()
            .addOnSuccessListener { result ->

                Log.d(
                    TAG,
                    "Búsqueda completada. Coincidencias: ${result.size()}"
                )

                val batch = db.batch()

                // Si existe, actualizarlo.
                // Si no existe, crear uno nuevo.
                val clientReference =
                    if (result.isEmpty) {
                        clientsCollection.document()
                    } else {
                        result.documents.first().reference
                    }

                val clientData = hashMapOf<String, Any>(
                    "name" to request.customerName.trim(),
                    "phone" to cleanPhone,
                    "address" to request.address.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                // DATOS INICIALES DE CLIENTE NUEVO
                if (result.isEmpty) {
                    clientData["email"] = ""
                    clientData["notes"] = ""
                    clientData["createdBy"] = uid
                    clientData["createdAt"] =
                        FieldValue.serverTimestamp()
                }

                // GUARDAR O ACTUALIZAR CLIENTE
                batch.set(
                    clientReference,
                    clientData,
                    SetOptions.merge()
                )

                // GUARDAR COTIZACIÓN
                batch.set(
                    quoteReference,
                    quoteData
                )

                // CONFIRMAR AMBAS OPERACIONES
                batch.commit()
                    .addOnSuccessListener {

                        Log.d(
                            TAG,
                            "Cliente y cotización guardados correctamente."
                        )

                        Log.d(
                            TAG,
                            "ID del cliente: ${clientReference.id}"
                        )

                        onSuccess(
                            SavedQuote(
                                quoteId = quoteReference.id,
                                quoteNumber = quoteNumber
                            )
                        )
                    }
                    .addOnFailureListener { exception ->

                        Log.e(
                            TAG,
                            "Error al guardar cliente y cotización",
                            exception
                        )

                        onError(exception)
                    }
            }
            .addOnFailureListener { exception ->

                Log.e(
                    TAG,
                    "Error al consultar clientes",
                    exception
                )

                onError(exception)
            }
    }
}
