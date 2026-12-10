
package com.epoxicotiza.app.data.users

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

data class ManagedUser(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "user",
    val active: Boolean = true,
    val createdAtMillis: Long = 0L
)

object UserManagementRepository {

    private const val SECONDARY_APP_NAME = "CovercreteUserCreation"

    private val db = FirebaseFirestore.getInstance("default")
    private val auth = FirebaseAuth.getInstance()

    private fun getSecondaryAuth(context: Context): FirebaseAuth {
        val existingApp = FirebaseApp.getApps(context)
            .firstOrNull { it.name == SECONDARY_APP_NAME }

        val secondaryApp = existingApp
            ?: FirebaseApp.initializeApp(
                context,
                FirebaseApp.getInstance().options,
                SECONDARY_APP_NAME
            )

        return FirebaseAuth.getInstance(secondaryApp)
    }

    private fun verifyAdmin(
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid.isNullOrBlank()) {
            onError(Exception("No hay una sesión activa."))
            return
        }

        db.collection("users").document(uid).get()
            .addOnSuccessListener { profile ->
                if (profile.getString("role") != "admin" ||
                    profile.getBoolean("active") == false
                ) {
                    onError(Exception("No tienes permisos de administrador."))
                } else {
                    onSuccess()
                }
            }
            .addOnFailureListener { onError(it) }
    }

    fun getUsers(
        onSuccess: (List<ManagedUser>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        verifyAdmin(
            onSuccess = {
                db.collection("users").get()
                    .addOnSuccessListener { snapshot ->
                        val result = snapshot.documents.map { doc ->
                            ManagedUser(
                                uid = doc.id,
                                displayName = doc.getString("displayName") ?: "",
                                email = doc.getString("email") ?: "",
                                role = doc.getString("role") ?: "user",
                                active = doc.getBoolean("active") ?: true,
                                createdAtMillis = doc.getTimestamp("createdAt")
                                    ?.toDate()?.time ?: 0L
                            )
                        }.sortedBy { it.displayName.lowercase() }

                        onSuccess(result)
                    }
                    .addOnFailureListener { onError(it) }
            },
            onError = onError
        )
    }

    fun createUser(
        context: Context,
        email: String,
        password: String,
        displayName: String,
        role: String,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim()

        if (cleanEmail.isBlank() || cleanName.isBlank()) {
            onError(Exception("Completa el nombre y el correo."))
            return
        }

        if (password.length < 12) {
            onError(Exception("La contraseña debe tener al menos 12 caracteres."))
            return
        }

        if (role !in listOf("admin", "user")) {
            onError(Exception("El rol seleccionado no es válido."))
            return
        }

        verifyAdmin(
            onSuccess = {
                val secondaryAuth = try {
                    getSecondaryAuth(context)
                } catch (e: Exception) {
                    onError(e)
                    return@verifyAdmin
                }

                secondaryAuth.createUserWithEmailAndPassword(
                    cleanEmail,
                    password
                ).addOnSuccessListener { result ->

                    val newUser = result.user

                    if (newUser == null) {
                        secondaryAuth.signOut()
                        onError(Exception("No se pudo crear la cuenta."))
                        return@addOnSuccessListener
                    }

                    val uid = newUser.uid

                    val profile = hashMapOf<String, Any>(
                        "uid" to uid,
                        "email" to cleanEmail,
                        "displayName" to cleanName,
                        "role" to role,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "createdBy" to (auth.currentUser?.uid ?: ""),
                        "mustChangePassword" to true
                    )

                    db.collection("users").document(uid)
                        .set(profile)
                        .addOnSuccessListener {
                            secondaryAuth.signOut()
                            onSuccess(uid)
                        }
                        .addOnFailureListener { error ->
                            newUser.delete().addOnCompleteListener {
                                secondaryAuth.signOut()
                                onError(
                                    Exception(
                                        "Se creó la cuenta, pero no se pudo guardar " +
                                                "su perfil. ${error.message}"
                                    )
                                )
                            }
                        }
                }.addOnFailureListener {
                    secondaryAuth.signOut()
                    onError(it)
                }
            },
            onError = onError
        )
    }

    fun updateRole(
        userId: String,
        newRole: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (newRole !in listOf("admin", "user")) {
            onError(Exception("Rol no válido."))
            return
        }

        if (userId == auth.currentUser?.uid) {
            onError(Exception("No puedes cambiar tu propio rol."))
            return
        }

        updateManagedUser(
            userId,
            mapOf("role" to newRole),
            onSuccess,
            onError
        )
    }

    fun updateActive(
        userId: String,
        active: Boolean,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (userId == auth.currentUser?.uid) {
            onError(Exception("No puedes desactivar tu propia cuenta."))
            return
        }

        updateManagedUser(
            userId,
            mapOf("active" to active),
            onSuccess,
            onError
        )
    }

    private fun updateManagedUser(
        userId: String,
        changes: Map<String, Any>,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        verifyAdmin(
            onSuccess = {
                db.collection("users").document(userId)
                    .update(changes + ("updatedAt" to FieldValue.serverTimestamp()))
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onError(it) }
            },
            onError = onError
        )
    }

    fun resetPassword(
        email: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (email.isBlank()) {
            onError(Exception("El usuario no tiene un correo válido."))
            return
        }

        verifyAdmin(
            onSuccess = {
                auth.sendPasswordResetEmail(email.trim())
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onError(it) }
            },
            onError = onError
        )
    }
}
