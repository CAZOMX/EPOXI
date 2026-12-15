
package com.epoxicotiza.app.data.quotes

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ==========================================
// PRODUCTO GUARDADO COMO COPIA HISTÓRICA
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

// ==========================================
// INFORMACIÓN DE LA COTIZACIÓN
// ==========================================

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
    val attendedBy: String = "",
    val discountPercent: Double = 0.0
)

// ==========================================
// RESULTADO DEL GUARDADO
// ==========================================

data class SavedQuote(
    val quoteId: String,
    val quoteNumber: String
)

// ==========================================
// REPOSITORIO DE COTIZACIONES
// ==========================================

object QuoteRepository {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

    // Redondear cantidades monetarias a dos decimales.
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

        // Validar datos del cliente.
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

        // Validar los materiales.
        request.items.forEach { item ->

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

        // Evitar productos duplicados en la misma cotización.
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

        // Calcular importes desde los precios unitarios.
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

        val requestedDiscount = request.discountPercent
        if (!requestedDiscount.isFinite() || requestedDiscount < 0.0 || requestedDiscount > 100.0) {
            onError(IllegalArgumentException("El porcentaje de descuento debe estar entre 0 y 100."))
            return
        }
        val discountPercent = BigDecimal.valueOf(requestedDiscount)
            .setScale(2, RoundingMode.HALF_UP)
        val discountAmount = subtotal.multiply(discountPercent)
            .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
        val discountedSubtotal = subtotal.subtract(discountAmount)
            .setScale(2, RoundingMode.HALF_UP)
        val discountedIva = ivaTotal.multiply(BigDecimal("100").subtract(discountPercent))
            .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
        // El descuento se aplica antes del IVA, reduciendo proporcionalmente el impuesto.
        val total = discountedSubtotal.add(discountedIva)
            .setScale(2, RoundingMode.HALF_UP)

        val totalUnits = request.items.sumOf {
            it.quantity
        }

        // Generar número único de cotización.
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

        // Crear referencia de Firestore.
        val quoteReference = db.collection("quotes")
            .document()

        // Copia de cada producto y sus importes.
        val itemsData = request.items.map { item ->

            val lineSubtotal = calculateLineAmount(
                item.unitListPrice,
                item.quantity
            )

            val lineIva = calculateLineAmount(
                item.unitIva,
                item.quantity
            )

            val lineTotal = lineSubtotal.add(lineIva)
                .setScale(2, RoundingMode.HALF_UP)

            val consistentUnitTotal = BigDecimal.valueOf(item.unitListPrice)
                .add(BigDecimal.valueOf(item.unitIva))
                .setScale(2, RoundingMode.HALF_UP)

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
                "unitTotal" to consistentUnitTotal.toDouble(),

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

        val installationPending =
            request.installationIncluded

        // Documento principal de cotización.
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

            // LISTA DE PRECIOS UTILIZADA
            "priceListId" to request.priceListId,
            "priceListName" to request.priceListName,
            "priceListValidFrom" to request.priceListValidFrom,

            // MATERIALES
            "items" to itemsData,
            "itemsCount" to request.items.size,
            "totalUnits" to totalUnits,

            // IMPORTES CONGELADOS
            "currency" to request.currency,
            "subtotal" to subtotal.toDouble(),
            "discountPercent" to discountPercent.toDouble(),
            "discountAmount" to discountAmount.toDouble(),
            "discountedSubtotal" to discountedSubtotal.toDouble(),
            "iva" to discountedIva.toDouble(),
            "originalIva" to ivaTotal.toDouble(),
            "total" to total.toDouble(),

            // INSTALACIÓN
            "installationIncluded" to request.installationIncluded,
            "installationPending" to installationPending,
            "totalIncludesInstallation" to false
        )

        // Guardar una sola vez en Firestore.
        quoteReference
            .set(quoteData)
            .addOnSuccessListener {

                onSuccess(
                    SavedQuote(
                        quoteId = quoteReference.id,
                        quoteNumber = quoteNumber
                    )
                )
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }
}

