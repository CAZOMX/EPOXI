
package com.epoxicotiza.app.data.quotes

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

data class QuoteStatusChange(
    val id: String = "",
    val status: String = "",
    val note: String = "",
    val changedBy: String = "",
    val changedByName: String = "",
    val createdAtMillis: Long = 0L
)

object QuoteTrackingRepository {

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance("default")

    val availableStatuses = listOf(
        "DRAFT",
        "SENT",
        "IN_REVIEW",
        "ACCEPTED",
        "REJECTED",
        "CANCELLED"
    )

    // CAMBIAR ESTADO DE UNA COTIZACIÓN
    fun updateStatus(
        quoteId: String,
        newStatus: String,
        note: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val user = FirebaseAuth.getInstance().currentUser
        val uid = user?.uid

        if (uid.isNullOrBlank()) {
            onError(IllegalStateException("Debes iniciar sesión."))
            return
        }

        if (newStatus !in availableStatuses) {
            onError(IllegalArgumentException("Estado no válido."))
            return
        }

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { profile ->

                val isAdmin = profile.getString("role") == "admin"
                val userName = profile.getString("displayName")
                    ?: user.email
                    ?: "Usuario"

                val quoteRef = db.collection("quotes")
                    .document(quoteId)

                quoteRef.get()
                    .addOnSuccessListener { quote ->

                        if (!quote.exists()) {
                            onError(
                                IllegalStateException("La cotización no existe.")
                            )
                            return@addOnSuccessListener
                        }

                        val owner = quote.getString("createdBy")

                        if (!isAdmin && owner != uid) {
                            onError(
                                SecurityException(
                                    "Solo puedes modificar tus propias cotizaciones."
                                )
                            )
                            return@addOnSuccessListener
                        }

                        val historyRef = quoteRef
                            .collection("statusHistory")
                            .document()

                        val batch = db.batch()

                        batch.update(
                            quoteRef,
                            mapOf(
                                "status" to newStatus,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )

                        batch.set(
                            historyRef,
                            mapOf(
                                "status" to newStatus,
                                "note" to note.trim(),
                                "changedBy" to uid,
                                "changedByName" to userName,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )

                        batch.commit()
                            .addOnSuccessListener {
                                onSuccess()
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

    // CONSULTAR HISTORIAL DE CAMBIOS
    fun getStatusHistory(
        quoteId: String,
        onSuccess: (List<QuoteStatusChange>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid.isNullOrBlank()) {
            onError(IllegalStateException("Debes iniciar sesión."))
            return
        }

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { profile ->

                val isAdmin = profile.getString("role") == "admin"

                val quoteRef = db.collection("quotes")
                    .document(quoteId)

                quoteRef.get()
                    .addOnSuccessListener { quote ->

                        if (!quote.exists()) {
                            onError(
                                IllegalStateException("La cotización no existe.")
                            )
                            return@addOnSuccessListener
                        }

                        if (
                            !isAdmin &&
                            quote.getString("createdBy") != uid
                        ) {
                            onError(
                                SecurityException(
                                    "No tienes permiso para consultar esta cotización."
                                )
                            )
                            return@addOnSuccessListener
                        }

                        quoteRef.collection("statusHistory")
                            .orderBy("createdAt")
                            .get()
                            .addOnSuccessListener { result ->

                                val history = result.documents.map { document ->
                                    QuoteStatusChange(
                                        id = document.id,
                                        status = document.getString("status") ?: "",
                                        note = document.getString("note") ?: "",
                                        changedBy = document.getString("changedBy") ?: "",
                                        changedByName = document.getString("changedByName") ?: "",
                                        createdAtMillis = document
                                            .getTimestamp("createdAt")
                                            ?.toDate()?.time ?: 0L
                                    )
                                }

                                onSuccess(history)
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
}
