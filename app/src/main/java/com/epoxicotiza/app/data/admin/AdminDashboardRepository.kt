
package com.epoxicotiza.app.data.admin

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp

data class AdminDashboardQuote(
    val id: String,
    val quoteNumber: String,
    val customerName: String,
    val projectName: String,
    val status: String,
    val total: Double,
    val currency: String,
    val createdAtMillis: Long,
    val createdBy: String
)

data class AdminUserActivity(
    val uid: String,
    val displayName: String,
    val email: String,
    val quoteCount: Int
)

data class AdminDashboardData(
    val totalQuotes: Int,
    val statusCounts: Map<String, Int>,
    val totalsByCurrency: Map<String, Double>,
    val recentQuotes: List<AdminDashboardQuote>,
    val userActivity: List<AdminUserActivity>
)

object AdminDashboardRepository {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

    private val statuses = listOf(
        "DRAFT",
        "SENT",
        "IN_REVIEW",
        "ACCEPTED",
        "REJECTED",
        "CANCELLED"
    )

    fun loadDashboard(
        onSuccess: (AdminDashboardData) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance()
            .currentUser?.uid

        if (uid.isNullOrBlank()) {
            onError(
                IllegalStateException(
                    "Debes iniciar sesión."
                )
            )
            return
        }

        // Verificar el rol directamente en Firestore.
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { profile ->

                if (!profile.exists() ||
                    profile.getString("role") != "admin"
                ) {
                    onError(
                        SecurityException(
                            "No tienes permisos de administrador."
                        )
                    )
                    return@addOnSuccessListener
                }

                // Consultar todas las cotizaciones.
                db.collection("quotes")
                    .get()
                    .addOnSuccessListener { quoteDocuments ->

                        val quotes = quoteDocuments.documents.mapNotNull { doc ->

                            val createdAt = doc.getTimestamp("createdAt")

                            AdminDashboardQuote(
                                id = doc.id,
                                quoteNumber = doc.getString("quoteNumber") ?: doc.id,
                                customerName = doc.getString("customerName") ?: "",
                                projectName = doc.getString("projectName") ?: "",
                                status = doc.getString("status") ?: "DRAFT",
                                total = doc.getDouble("total") ?: 0.0,
                                currency = doc.getString("currency") ?: "MXN",
                                createdAtMillis = createdAt?.toDate()?.time ?: 0L,
                                createdBy = doc.getString("createdBy") ?: ""
                            )
                        }

                        // Contar cotizaciones por estado.
                        val statusCounts = statuses.associateWith { status ->
                            quotes.count {
                                it.status.equals(status, ignoreCase = true)
                            }
                        }

                        // Sumar importes por moneda.
                        // Nunca mezclar MXN con USD.
                        val totalsByCurrency = quotes
                            .groupBy { it.currency }
                            .mapValues { (_, currencyQuotes) ->
                                currencyQuotes.sumOf { it.total }
                            }

                        // Consultar nombres de los usuarios.
                        db.collection("users")
                            .get()
                            .addOnSuccessListener { userDocuments ->

                                val userNames = userDocuments.documents.associate { user ->
                                    user.id to (
                                            user.getString("displayName")
                                                ?.takeIf { it.isNotBlank() }
                                                ?: user.getString("email")
                                                ?: "Usuario sin nombre"
                                            )
                                }

                                val userEmails = userDocuments.documents.associate { user ->
                                    user.id to (user.getString("email") ?: "")
                                }

                                // Agrupar cotizaciones por creador.
                                val userActivity = quotes
                                    .filter { it.createdBy.isNotBlank() }
                                    .groupBy { it.createdBy }
                                    .map { (userId, userQuotes) ->

                                        AdminUserActivity(
                                            uid = userId,
                                            displayName = userNames[userId]
                                                ?: "Usuario desconocido",
                                            email = userEmails[userId] ?: "",
                                            quoteCount = userQuotes.size
                                        )
                                    }
                                    .sortedByDescending { it.quoteCount }

                                val dashboard = AdminDashboardData(
                                    totalQuotes = quotes.size,
                                    statusCounts = statusCounts,
                                    totalsByCurrency = totalsByCurrency,
                                    recentQuotes = quotes
                                        .sortedByDescending {
                                            it.createdAtMillis
                                        }
                                        .take(8),
                                    userActivity = userActivity
                                )

                                onSuccess(dashboard)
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
