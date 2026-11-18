
package com.epoxicotiza.app.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException

data class LoggedInUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val role: String
)

sealed class LoginResult {
    data class Success(val user: LoggedInUser) : LoginResult()
    data class Failure(val message: String) : LoginResult()
}

object FirebaseAuthManager {

    private val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance("default")
    }

    fun login(
        email: String,
        password: String,
        onResult: (LoginResult) -> Unit
    ) {
        val cleanEmail = email.trim()

        if (cleanEmail.isBlank() || password.isBlank()) {
            onResult(LoginResult.Failure(
                "Ingresa tu correo y contraseña."
            ))
            return
        }

        auth.signInWithEmailAndPassword(cleanEmail, password)
            .addOnSuccessListener { result ->

                val firebaseUser = result.user

                if (firebaseUser == null) {
                    auth.signOut()
                    onResult(LoginResult.Failure(
                        "No se pudo identificar al usuario."
                    ))
                    return@addOnSuccessListener
                }

                db.collection("users")
                    .document(firebaseUser.uid)
                    .get()
                    .addOnSuccessListener { document ->

                        if (!document.exists()) {
                            auth.signOut()
                            onResult(LoginResult.Failure(
                                "El usuario no tiene un perfil registrado."
                            ))
                            return@addOnSuccessListener
                        }

                        val role = document.getString("role")
                            ?.lowercase()

                        if (role != "admin" && role != "user") {
                            auth.signOut()
                            onResult(LoginResult.Failure(
                                "El rol del usuario no es válido."
                            ))
                            return@addOnSuccessListener
                        }

                        val user = LoggedInUser(
                            uid = firebaseUser.uid,
                            email = firebaseUser.email ?: cleanEmail,
                            displayName = document.getString("displayName")
                                ?: "Usuario",
                            role = role
                        )

                        onResult(LoginResult.Success(user))
                    }
                    .addOnFailureListener { exception ->
                        auth.signOut()
                        onResult(LoginResult.Failure(
                            "No se pudo consultar el perfil: " +
                                    (exception.localizedMessage ?: "Error desconocido")
                        ))
                    }
            }.addOnFailureListener { exception ->

                Log.e(
                    "COVERCRETE_FIRESTORE",
                    "Error al consultar el perfil del usuario",
                    exception
                )

                val errorCode =
                    (exception as? FirebaseFirestoreException)?.code?.name
                        ?: exception.javaClass.simpleName

                auth.signOut()

                onResult(
                    LoginResult.Failure(
                        "Error Firestore [$errorCode]: " +
                                (exception.localizedMessage ?: "Error desconocido")
                    )
                )
            }
    }

    fun logout() {
        auth.signOut()
    }

    fun currentUserId(): String? {
        return auth.currentUser?.uid
    }
}
