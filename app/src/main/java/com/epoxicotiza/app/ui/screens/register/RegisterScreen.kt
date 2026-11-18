
package com.epoxicotiza.app.ui.screens.register

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.epoxicotiza.app.ui.components.CovercreteLogo
import com.epoxicotiza.app.ui.theme.EpoxiCotizaTheme

// COLORES CORPORATIVOS

private val Navy = Color(0xFF071321)
private val CardDark = Color(0xFF172534)
private val Orange = Color(0xFFFF7417)
private val White = Color(0xFFFFFFFF)
private val Gray = Color(0xFFAAB5C0)
private val Border = Color(0xFF344353)

@Composable
fun RegisterScreen(
    onRegisterClick: (String, String, String) -> Unit = { _, _, _ -> },
    onLoginClick: () -> Unit = {}
) {

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Navy
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 27.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(Modifier.height(25.dp))

            // BOTÓN REGRESAR

            TextButton(
                onClick = onLoginClick,
                modifier = Modifier.align(Alignment.Start)
            ) {
                Text(
                    text = "‹  Volver",
                    color = Gray,
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            // LOGOTIPO

            CovercreteLogo()

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Crear cuenta",
                color = White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Registra una nueva cuenta en\nEpoxiCotiza",
                color = Gray,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )

            Spacer(Modifier.height(30.dp))

            // NOMBRE COMPLETO

            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    errorMessage = ""
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Nombre completo", color = Gray, fontSize = 13.sp)
                },
                leadingIcon = {
                    Text("♙", color = White)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text
                ),
                shape = RoundedCornerShape(10.dp),
                colors = registerFieldColors()
            )

            Spacer(Modifier.height(13.dp))

            // CORREO ELECTRÓNICO

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = ""
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Correo electrónico", color = Gray, fontSize = 13.sp)
                },
                leadingIcon = {
                    Text("✉", color = White)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                ),
                shape = RoundedCornerShape(10.dp),
                colors = registerFieldColors()
            )

            Spacer(Modifier.height(13.dp))

            // CONTRASEÑA

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = ""
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Contraseña", color = Gray, fontSize = 13.sp)
                },
                leadingIcon = {
                    Text("♙", color = White)
                },
                trailingIcon = {
                    TextButton(
                        onClick = {
                            showPassword = !showPassword
                        }
                    ) {
                        Text(
                            if (showPassword) "Ocultar" else "Ver",
                            color = Gray,
                            fontSize = 10.sp
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (showPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                shape = RoundedCornerShape(10.dp),
                colors = registerFieldColors()
            )

            Spacer(Modifier.height(13.dp))

            // CONFIRMAR CONTRASEÑA

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    errorMessage = ""
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Confirmar contraseña", color = Gray, fontSize = 13.sp)
                },
                leadingIcon = {
                    Text("♙", color = White)
                },
                trailingIcon = {
                    TextButton(
                        onClick = {
                            showConfirmPassword = !showConfirmPassword
                        }
                    ) {
                        Text(
                            if (showConfirmPassword) "Ocultar" else "Ver",
                            color = Gray,
                            fontSize = 10.sp
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (showConfirmPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                shape = RoundedCornerShape(10.dp),
                colors = registerFieldColors()
            )

            // MENSAJE DE ERROR

            if (errorMessage.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))

                Text(
                    text = errorMessage,
                    color = Color(0xFFFF7777),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(25.dp))

            // BOTÓN REGISTRARSE

            Button(
                onClick = {

                    when {
                        fullName.isBlank() ||
                                email.isBlank() ||
                                password.isBlank() ||
                                confirmPassword.isBlank() -> {
                            errorMessage = "Completa todos los campos"
                        }

                        !android.util.Patterns.EMAIL_ADDRESS
                            .matcher(email.trim()).matches() -> {
                            errorMessage = "Ingresa un correo válido"
                        }

                        password.length < 8 -> {
                            errorMessage = "La contraseña debe tener al menos 8 caracteres"
                        }

                        password != confirmPassword -> {
                            errorMessage = "Las contraseñas no coinciden"
                        }

                        else -> {
                            errorMessage = ""
                            onRegisterClick(
                                fullName.trim(),
                                email.trim(),
                                password
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Orange,
                    contentColor = White
                )
            ) {
                Text(
                    text = "Registrarse",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(22.dp))

            // REGRESAR AL LOGIN

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "¿Ya tienes una cuenta?",
                    color = Gray,
                    fontSize = 11.sp
                )

                TextButton(
                    onClick = onLoginClick,
                    contentPadding = PaddingValues(
                        start = 5.dp,
                        end = 0.dp
                    )
                ) {
                    Text(
                        text = "Iniciar sesión",
                        color = Orange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(25.dp))
        }
    }
}

// LOGOTIPO

@Composable
private fun CovercreteLogo() {

    Canvas(
        modifier = Modifier.size(58.dp)
    ) {

        val stroke = 7.dp.toPx()

        drawLine(
            color = Orange,
            start = Offset(size.width * .25f, size.height * .35f),
            end = Offset(size.width * .48f, size.height * .12f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        drawLine(
            color = Orange,
            start = Offset(size.width * .18f, size.height * .65f),
            end = Offset(size.width * .78f, size.height * .05f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        drawLine(
            color = Orange,
            start = Offset(size.width * .48f, size.height * .85f),
            end = Offset(size.width * .82f, size.height * .51f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

// ESTILO DE CAMPOS

@Composable
private fun registerFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = White,
        unfocusedTextColor = White,
        focusedContainerColor = CardDark,
        unfocusedContainerColor = CardDark,
        focusedBorderColor = Orange,
        unfocusedBorderColor = Border,
        cursorColor = Orange
    )

// PREVIEW

@Preview(
    showBackground = true,
    showSystemUi = true,
    name = "EpoxiCotiza - Registro"
)
@Composable
private fun RegisterScreenPreview() {
    EpoxiCotizaTheme {
        RegisterScreen()
    }
}
