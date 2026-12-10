
package com.epoxicotiza.app.ui.screens.login

import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epoxicotiza.app.R

private val Navy = Color(0xFF071321)
private val CardDark = Color(0xFF172534)
private val Orange = Color(0xFFFF7417)
private val White = Color.White
private val Gray = Color(0xFFAAB5C0)
private val Border = Color(0xFF344353)

@Composable
fun LoginScreen(
    onLoginClick: (String, String) -> Unit,
    onForgotPasswordClick: () -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val passwordFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    fun login() {
        if (email.isNotBlank() && password.isNotBlank() && !isLoading) {
            focusManager.clearFocus()
            onLoginClick(email.trim(), password)
        }
    }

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
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(20.dp))

                Image(
                    painter = painterResource(R.drawable.covercrete_logo),
                    contentDescription = "COVERCRETE",
                    modifier = Modifier
                        .width(210.dp)
                        .height(145.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "Cotizaciones de\nSuelos Epóxicos",
                    color = Gray,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(30.dp))

                // CORREO

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text("Correo electrónico", color = Gray)
                    },
                    leadingIcon = {
                        Text("✉", color = Gray)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            passwordFocus.requestFocus()
                        }
                    ),
                    shape = RoundedCornerShape(13.dp),
                    colors = loginFieldColors()
                )

                Spacer(Modifier.height(13.dp))

                // CONTRASEÑA

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(passwordFocus),
                    placeholder = {
                        Text("Contraseña", color = Gray)
                    },
                    leadingIcon = {
                        Text("♙", color = Gray)
                    },
                    trailingIcon = {
                        TextButton(
                            onClick = {
                                showPassword = !showPassword
                            },
                            enabled = !isLoading
                        ) {
                            Text(
                                if (showPassword) "◉" else "◌",
                                color = Gray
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
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { login() }
                    ),
                    shape = RoundedCornerShape(13.dp),
                    colors = loginFieldColors()
                )

                // RECUPERAR CONTRASEÑA

                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onForgotPasswordClick()
                    },
                    enabled = !isLoading,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        "¿Olvidaste tu contraseña?",
                        color = Gray,
                        fontSize = 12.sp
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFFF8A80),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 5.dp)
                    )
                }

                Spacer(Modifier.height(15.dp))
            }

            // BOTÓN FIJO

            Button(
                onClick = { login() },
                enabled = !isLoading &&
                        email.isNotBlank() &&
                        password.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Orange,
                    contentColor = White
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        "Iniciar sesión",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun loginFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = White,
        unfocusedTextColor = White,
        focusedContainerColor = CardDark,
        unfocusedContainerColor = CardDark,
        focusedBorderColor = Orange,
        unfocusedBorderColor = Border,
        cursorColor = Orange
    )
