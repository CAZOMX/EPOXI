
package com.epoxicotiza.app.data.catalog

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object CatalogAdminRepository {

    private val db by lazy {
        FirebaseFirestore.getInstance("default")
    }

    private fun requireAdmin(
        onAdmin: (String) -> Unit,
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
            .addOnSuccessListener { user ->
                if (user.getString("role") != "admin") {
                    onError(SecurityException(
                        "No tienes permisos de administrador."
                    ))
                } else {
                    onAdmin(uid)
                }
            }
            .addOnFailureListener(onError)
    }

    private fun validate(
        id: String,
        name: String,
        onError: (Exception) -> Unit
    ): Boolean {
        if (id.isBlank() || name.isBlank()) {
            onError(IllegalArgumentException(
                "El identificador y el nombre son obligatorios."
            ))
            return false
        }
        return true
    }

    // FUNCIONALIDADES

    fun saveFunctionality(
        id: String,
        name: String,
        prefix: String,
        sortOrder: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val cleanId = id.trim()
        val cleanName = name.trim()
        val cleanPrefix = prefix.trim().uppercase()

        if (!validate(cleanId, cleanName, onError)) return

        requireAdmin(
            onAdmin = { uid ->
                val data = hashMapOf<String, Any>(
                    "functionalityId" to cleanId,
                    "name" to cleanName,
                    "prefix" to cleanPrefix,
                    "sortOrder" to sortOrder,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "updatedBy" to uid
                )

                db.collection("functionalities")
                    .document(cleanId)
                    .set(data, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener(onError)
            },
            onError = onError
        )
    }

    fun deactivateFunctionality(
        id: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        updateActive("functionalities", id, false, onSuccess, onError)
    }

    // KITS

    fun saveKit(
        id: String,
        functionalityId: String,
        name: String,
        sortOrder: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val cleanId = id.trim()
        val cleanFunctionalityId = functionalityId.trim()
        val cleanName = name.trim()

        if (!validate(cleanId, cleanName, onError)) return

        if (cleanFunctionalityId.isBlank()) {
            onError(IllegalArgumentException(
                "Debes seleccionar una funcionalidad."
            ))
            return
        }

        requireAdmin(
            onAdmin = { uid ->
                val data = hashMapOf<String, Any>(
                    "kitId" to cleanId,
                    "functionalityId" to cleanFunctionalityId,
                    "name" to cleanName,
                    "sortOrder" to sortOrder,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "updatedBy" to uid
                )

                db.collection("kits")
                    .document(cleanId)
                    .set(data, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener(onError)
            },
            onError = onError
        )
    }

    fun deactivateKit(
        id: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        updateActive("kits", id, false, onSuccess, onError)
    }

    // PRODUCTOS

    fun saveProduct(
        id: String,
        kitId: String,
        code: String,
        articleName: String,
        description: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val cleanId = id.trim()
        val cleanKitId = kitId.trim()
        val cleanCode = code.trim()
        val cleanName = articleName.trim()
        val cleanDescription = description.trim()

        if (!validate(cleanId, cleanName, onError)) return

        if (cleanKitId.isBlank() || cleanCode.isBlank()) {
            onError(IllegalArgumentException(
                "El kit y el código del material son obligatorios."
            ))
            return
        }

        requireAdmin(
            onAdmin = { uid ->
                val data = hashMapOf<String, Any>(
                    "productId" to cleanId,
                    "kitId" to cleanKitId,
                    "code" to cleanCode,
                    "articleName" to cleanName,
                    "description" to cleanDescription,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "updatedBy" to uid
                )

                db.collection("products")
                    .document(cleanId)
                    .set(data, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener(onError)
            },
            onError = onError
        )
    }

    fun deactivateProduct(
        id: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        updateActive("products", id, false, onSuccess, onError)
    }

    // DESACTIVACIÓN COMÚN

    private fun updateActive(
        collection: String,
        id: String,
        active: Boolean,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (id.isBlank()) {
            onError(IllegalArgumentException("Identificador inválido."))
            return
        }

        requireAdmin(
            onAdmin = { uid ->
                db.collection(collection)
                    .document(id)
                    .update(
                        mapOf(
                            "active" to active,
                            "updatedAt" to FieldValue.serverTimestamp(),
                            "updatedBy" to uid
                        )
                    )
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener(onError)
            },
            onError = onError
        )
    }
}
