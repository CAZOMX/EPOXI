
package com.epoxicotiza.app.ui.screens.login

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth

private val Navy = Color(0xFF071321)
private val CardDark = Color(0xFF172534)
private val Orange = Color(0xFFFF7417)
private val White = Color.White
private val Gray = Color(0xFFAAB5C0)
private val Border = Color(0xFF344353)

@Composable
fun ForgotPasswordScreen(
    onBackClick: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val auth = remember { FirebaseAuth.getInstance() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Navy
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 27.dp)
        ) {

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(35.dp))

                Text(
                    "COVERCRETE",
                    color = Orange,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp
                )

                Spacer(Modifier.height(45.dp))

                Text(
                    "Restablecer contraseña",
                    color = White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Ingresa el correo electrónico asociado " +
                            "a tu cuenta. Te enviaremos un enlace " +
                            "para crear una nueva contraseña.",
                    color = Gray,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(35.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        error = null
                        success = false
                    },
                    enabled = !loading && !success,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            "Correo electrónico",
                            color = Gray
                        )
                    },
                    leadingIcon = {
                        Text("✉", color = Gray)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (email.isNotBlank() && !loading) {
                                sendResetEmail(
                                    auth = auth,
                                    email = email,
                                    onLoading = { loading = it },
                                    onSuccess = { success = true },
                                    onError = { error = it }
                                )
                            }
                        }
                    ),
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        focusedContainerColor = CardDark,
                        unfocusedContainerColor = CardDark,
                        focusedBorderColor = Orange,
                        unfocusedBorderColor = Border,
                        cursorColor = Orange
                    )
                )

                if (error != null) {
                    Text(
                        text = error!!,
                        color = Color(0xFFFF8A80),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                }

                if (success) {
                    Spacer(Modifier.height(20.dp))

                    Text(
                        "Si la cuenta puede recibir el enlace, " +
                                "recibirás un correo con las instrucciones. " +
                                "Revisa también tu carpeta de spam.",
                        color = Color(0xFF81C784),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(20.dp))
            }

            Button(
                onClick = {
                    sendResetEmail(
                        auth = auth,
                        email = email,
                        onLoading = { loading = it },
                        onSuccess = { success = true },
                        onError = { error = it }
                    )
                },
                enabled = email.isNotBlank() &&
                        !loading &&
                        !success,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Orange,
                    contentColor = White
                )
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        "Enviar enlace de recuperación",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            TextButton(
                onClick = onBackClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    "Volver al inicio de sesión",
                    color = Gray,
                    fontSize = 13.sp
                )
            }
        }
    }
}

private fun sendResetEmail(
    auth: FirebaseAuth,
    email: String,
    onLoading: (Boolean) -> Unit,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanEmail = email.trim()

    if (!android.util.Patterns.EMAIL_ADDRESS
            .matcher(cleanEmail).matches()
    ) {
        onError("Ingresa un correo electrónico válido.")
        return
    }

    onLoading(true)

    auth.sendPasswordResetEmail(cleanEmail)
        .addOnSuccessListener {
            onLoading(false)
            onSuccess()
        }
        .addOnFailureListener { exception ->
            onLoading(false)
            onError(
                exception.localizedMessage
                    ?: "No se pudo enviar el correo. Intenta nuevamente."
            )
        }
}
