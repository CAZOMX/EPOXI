
package com.epoxicotiza.app.data.clients

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

data class Client(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    val createdBy: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

object ClientRepository {

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance("default")

    private fun currentUid(): String? =
        FirebaseAuth.getInstance().currentUser?.uid

    // CONSULTAR CLIENTES
    // Administrador: todos.
    // Usuario normal: solamente los propios.
    fun getClients(
        onSuccess: (List<Client>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = currentUid()

        if (uid.isNullOrBlank()) {
            onError(
                IllegalStateException("Debes iniciar sesión.")
            )
            return
        }

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { profile ->

                val isAdmin =
                    profile.getString("role") == "admin"

                val collection = db.collection("clients")

                val query: Query =
                    if (isAdmin) {
                        collection
                    } else {
                        collection.whereEqualTo("createdBy", uid)
                    }

                query.get()
                    .addOnSuccessListener { result ->

                        val clientList = result.documents.map { document ->

                            Client(
                                id = document.id,
                                name = document.getString("name").orEmpty(),
                                phone = document.getString("phone").orEmpty(),
                                email = document.getString("email").orEmpty(),
                                address = document.getString("address").orEmpty(),
                                notes = document.getString("notes").orEmpty(),
                                createdBy = document.getString("createdBy").orEmpty(),
                                createdAtMillis = document
                                    .getTimestamp("createdAt")
                                    ?.toDate()?.time ?: 0L,
                                updatedAtMillis = document
                                    .getTimestamp("updatedAt")
                                    ?.toDate()?.time ?: 0L
                            )
                        }.sortedBy { it.name.lowercase() }

                        onSuccess(clientList)
                    }
                    .addOnFailureListener { onError(it) }
            }
            .addOnFailureListener { onError(it) }
    }

    // REGISTRAR O EDITAR CLIENTE
    fun saveClient(
        clientId: String?,
        name: String,
        phone: String,
        email: String,
        address: String,
        notes: String,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = currentUid()

        if (uid.isNullOrBlank()) {
            onError(IllegalStateException("Debes iniciar sesión."))
            return
        }

        val cleanName = name.trim()

        if (cleanName.isBlank()) {
            onError(
                IllegalArgumentException("El nombre es obligatorio.")
            )
            return
        }

        val collection = db.collection("clients")

        val values = hashMapOf<String, Any>(
            "name" to cleanName,
            "phone" to phone.trim(),
            "email" to email.trim(),
            "address" to address.trim(),
            "notes" to notes.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        if (clientId.isNullOrBlank()) {

            val document = collection.document()

            values["createdBy"] = uid
            values["createdAt"] = FieldValue.serverTimestamp()

            document.set(values)
                .addOnSuccessListener {
                    onSuccess(document.id)
                }
                .addOnFailureListener { onError(it) }

        } else {

            collection.document(clientId)
                .set(values, SetOptions.merge())
                .addOnSuccessListener {
                    onSuccess(clientId)
                }
                .addOnFailureListener { onError(it) }
        }
    }

    // ELIMINAR CLIENTE
    fun deleteClient(
        clientId: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = currentUid()

        if (uid.isNullOrBlank()) {
            onError(IllegalStateException("Debes iniciar sesión."))
            return
        }

        val clientRef = db.collection("clients").document(clientId)

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { profile ->

                val isAdmin =
                    profile.getString("role") == "admin"

                clientRef.get()
                    .addOnSuccessListener { document ->

                        if (!document.exists()) {
                            onError(
                                IllegalStateException("El cliente no existe.")
                            )
                            return@addOnSuccessListener
                        }

                        val owner = document.getString("createdBy")

                        if (!isAdmin && owner != uid) {
                            onError(
                                SecurityException(
                                    "No tienes permiso para eliminar este cliente."
                                )
                            )
                            return@addOnSuccessListener
                        }

                        clientRef.delete()
                            .addOnSuccessListener { onSuccess() }
                            .addOnFailureListener { onError(it) }
                    }
                    .addOnFailureListener { onError(it) }
            }
            .addOnFailureListener { onError(it) }
    }
}
