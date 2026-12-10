package com.epoxicotiza.app.ui.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.functions.FirebaseFunctions

private val ChangeNavy = Color(0xFF071321)
private val ChangeCard = Color(0xFF172534)
private val ChangeGold = Color(0xFFDDAA35)
private val ChangeWhite = Color.White
private val ChangeGray = Color(0xFFAAB5C0)

@Composable
fun ChangeTemporaryPasswordScreen(
    onPasswordChanged: () -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ChangeNavy
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "COVERCRETE",
                color = ChangeGold,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(24.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = ChangeCard),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "Crea tu contraseña definitiva",
                        color = ChangeWhite,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Por seguridad, debes reemplazar la contraseña temporal antes de continuar.",
                        color = ChangeGray
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Nueva contraseña") },
                        visualTransformation = PasswordVisualTransformation()
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Confirmar contraseña") },
                        visualTransformation = PasswordVisualTransformation()
                    )

                    Text(
                        "Utiliza al menos 12 caracteres.",
                        color = ChangeGray,
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (error != null) {
                        Text(error!!, color = Color(0xFFFF8A80))
                    }

                    Button(
                        onClick = {
                            when {
                                newPassword.length < 12 ->
                                    error = "La contraseña debe tener al menos 12 caracteres."

                                newPassword.length > 128 ->
                                    error = "La contraseña no puede superar 128 caracteres."

                                newPassword != confirmPassword ->
                                    error = "Las contraseñas no coinciden."

                                else -> {
                                    loading = true
                                    error = null

                                    FirebaseFunctions.getInstance("us-central1")
                                        .getHttpsCallable("completeTemporaryPasswordChange")
                                        .call(mapOf("newPassword" to newPassword))
                                        .addOnSuccessListener { result ->
                                            val response = result.data as? Map<*, *>
                                            if (response?.get("success") == true) {
                                                loading = false
                                                onPasswordChanged()
                                            } else {
                                                loading = false
                                                error = response?.get("message")?.toString()
                                                    ?: "No se pudo actualizar la contraseña."
                                            }
                                        }
                                        .addOnFailureListener { exception ->
                                            loading = false
                                            error = exception.localizedMessage
                                                ?: "No se pudo actualizar la contraseña."
                                        }
                                }
                            }
                        },
                        enabled = !loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChangeGold,
                            contentColor = ChangeNavy
                        )
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(21.dp),
                                color = ChangeNavy,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Guardar contraseña", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
