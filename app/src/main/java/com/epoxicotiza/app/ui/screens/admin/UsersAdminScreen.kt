
package com.epoxicotiza.app.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.epoxicotiza.app.data.users.ManagedUser
import com.epoxicotiza.app.data.users.UserManagementRepository

private val UserNavy = Color(0xFF071321)
private val UserCard = Color(0xFF102235)
private val UserGold = Color(0xFFDDAA35)
private val UserWhite = Color.White
private val UserGray = Color(0xFFB9C3CE)

@Composable
fun UsersAdminScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current

    var users by remember { mutableStateOf<List<ManagedUser>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }

    var search by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    var selectedUser by remember { mutableStateOf<ManagedUser?>(null) }
    var passwordUser by remember { mutableStateOf<ManagedUser?>(null) }

    var showRoleDialog by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    var newName by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var newRole by remember { mutableStateOf("user") }

    fun showMessage(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    fun loadUsers() {
        loading = true
        error = ""

        UserManagementRepository.getUsers(
            onSuccess = {
                users = it
                loading = false
            },
            onError = {
                error = it.message ?: "No se pudieron cargar los usuarios."
                loading = false
            }
        )
    }

    LaunchedEffect(Unit) {
        loadUsers()
    }

    val filteredUsers = users.filter {
        it.displayName.contains(search, ignoreCase = true) ||
                it.email.contains(search, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UserNavy)
            .padding(16.dp)
    ) {
        // ENCABEZADO
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            TextButton(onClick = onBackClick) {
                Text("← Volver", color = UserGold)
            }

            Spacer(Modifier.width(8.dp))

            Text(
                "Administración de usuarios",
                color = UserWhite,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        }

        Spacer(Modifier.height(16.dp))

        // CREAR USUARIO
        Button(
            onClick = {
                newName = ""
                newEmail = ""
                newPassword = ""
                confirmPassword = ""
                passwordVisible = false
                confirmPasswordVisible = false
                newRole = "user"
                showCreateDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = UserGold,
                contentColor = UserNavy
            )
        ) {
            Text(
                "+ Crear nuevo usuario",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            "Usuarios registrados: ${users.size}",
            color = UserGold,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Buscar usuario o correo") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = UserWhite,
                unfocusedTextColor = UserWhite,
                focusedBorderColor = UserGold,
                unfocusedBorderColor = UserGray,
                focusedLabelColor = UserGold,
                unfocusedLabelColor = UserGray,
                cursorColor = UserGold
            )
        )

        Spacer(Modifier.height(12.dp))

        // LISTA DE USUARIOS
        when {
            loading -> {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = UserGold)
                }
            }

            error.isNotBlank() -> {
                Column {
                    Text(error, color = UserWhite)

                    Spacer(Modifier.height(8.dp))

                    Button(onClick = { loadUsers() }) {
                        Text("Reintentar")
                    }
                }
            }

            filteredUsers.isEmpty() -> {
                Text(
                    "No hay usuarios registrados.",
                    color = UserGray
                )
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredUsers, key = { it.uid }) { user ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = UserCard
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                Modifier.padding(16.dp)
                            ) {
                                Text(
                                    user.displayName.ifBlank { "Sin nombre" },
                                    color = UserGold,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    user.email,
                                    color = UserWhite
                                )

                                Text(
                                    "ID: ${user.uid}",
                                    color = UserGray,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    "Rol: ${
                                        if (user.role == "admin")
                                            "Administrador"
                                        else
                                            "Usuario"
                                    }",
                                    color = UserWhite
                                )

                                Text(
                                    if (user.active)
                                        "Cuenta activa"
                                    else
                                        "Cuenta desactivada",
                                    color = if (user.active)
                                        Color(0xFF55D69E)
                                    else
                                        Color(0xFFFF7777)
                                )

                                Spacer(Modifier.height(12.dp))

                                // CAMBIAR ROL
                                OutlinedButton(
                                    onClick = {
                                        selectedUser = user
                                        showRoleDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, UserGold)
                                ) {
                                    Text(
                                        "Cambiar rol",
                                        color = UserGold
                                    )
                                }

                                // ACTIVAR / DESACTIVAR
                                Button(
                                    onClick = {
                                        if (!busy) {
                                            busy = true

                                            UserManagementRepository.updateActive(
                                                userId = user.uid,
                                                active = !user.active,
                                                onSuccess = {
                                                    busy = false
                                                    showMessage("Estado actualizado.")
                                                    loadUsers()
                                                },
                                                onError = {
                                                    busy = false
                                                    showMessage(
                                                        it.message
                                                            ?: "Error al actualizar."
                                                    )
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (user.active)
                                            Color(0xFF8B3030)
                                        else
                                            Color(0xFF176B45)
                                    )
                                ) {
                                    Text(
                                        if (user.active)
                                            "Desactivar cuenta"
                                        else
                                            "Activar cuenta"
                                    )
                                }

                                // ENVIAR RECUPERACIÓN DE CONTRASEÑA
                                OutlinedButton(
                                    onClick = {
                                        passwordUser = user
                                        showPasswordDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, UserGray)
                                ) {
                                    Text(
                                        "Enviar recuperación de contraseña",
                                        color = UserWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --------------------------------------------------
    // DIÁLOGO CREAR USUARIO
    // --------------------------------------------------

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!busy) showCreateDialog = false
            },
            containerColor = UserCard,
            title = {
                Text(
                    "Crear usuario",
                    color = UserGold,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nombre completo") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = newEmail,
                        onValueChange = { newEmail = it },
                        label = { Text("Correo electrónico") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        )
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Contraseña inicial") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = { passwordVisible = !passwordVisible },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    if (passwordVisible) "Ocultar" else "Ver",
                                    color = UserGold
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        )
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirmar contraseña") },
                        singleLine = true,
                        visualTransformation = if (confirmPasswordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    confirmPasswordVisible = !confirmPasswordVisible
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    if (confirmPasswordVisible) "Ocultar" else "Ver",
                                    color = UserGold
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        )
                    )

                    if (confirmPassword.isNotEmpty()) {
                        Text(
                            text = if (newPassword == confirmPassword) {
                                "Las contraseñas coinciden."
                            } else {
                                "Las contraseñas no coinciden."
                            },
                            color = if (newPassword == confirmPassword) {
                                Color(0xFF55D69E)
                            } else {
                                Color(0xFFFF7777)
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Text(
                        "La contraseña debe tener al menos 12 caracteres.",
                        color = UserGray,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        "Tipo de cuenta",
                        color = UserWhite,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = newRole == "user",
                            onClick = { newRole = "user" },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = UserGold
                            )
                        )

                        Text("Usuario", color = UserWhite)

                        Spacer(Modifier.width(12.dp))

                        RadioButton(
                            selected = newRole == "admin",
                            onClick = { newRole = "admin" },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = UserGold
                            )
                        )

                        Text("Administrador", color = UserWhite)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        if (
                            newName.isBlank() ||
                            newEmail.isBlank() ||
                            newPassword.length < 12 ||
                            confirmPassword.isBlank() ||
                            newPassword != confirmPassword
                        ) {
                            showMessage(
                                "Completa los campos, utiliza al menos 12 caracteres y verifica que las contraseñas coincidan."
                            )
                            return@Button
                        }

                        busy = true

                        UserManagementRepository.createUser(
                            context = context,
                            email = newEmail.trim(),
                            password = newPassword,
                            displayName = newName.trim(),
                            role = newRole,
                            onSuccess = { uid ->
                                busy = false
                                showCreateDialog = false
                                newPassword = ""
                                confirmPassword = ""
                                passwordVisible = false
                                confirmPasswordVisible = false

                                showMessage(
                                    "Usuario creado correctamente. ID: $uid"
                                )

                                loadUsers()
                            },
                            onError = {
                                busy = false
                                showMessage(
                                    it.message ?: "No se pudo crear el usuario."
                                )
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UserGold,
                        contentColor = UserNavy
                    )
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = UserNavy
                        )
                    } else {
                        Text("Crear cuenta")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        showCreateDialog = false
                        newPassword = ""
                        confirmPassword = ""
                        passwordVisible = false
                        confirmPasswordVisible = false
                    }
                ) {
                    Text("Cancelar", color = UserGray)
                }
            }
        )
    }

    // --------------------------------------------------
    // DIÁLOGO CAMBIAR ROL
    // --------------------------------------------------

    if (showRoleDialog && selectedUser != null) {
        val user = selectedUser!!

        AlertDialog(
            onDismissRequest = {
                if (!busy) {
                    showRoleDialog = false
                    selectedUser = null
                }
            },
            containerColor = UserCard,
            title = {
                Text("Cambiar rol", color = UserGold)
            },
            text = {
                Column {
                    Text(
                        "Selecciona el rol para ${user.displayName}.",
                        color = UserWhite
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            busy = true

                            UserManagementRepository.updateRole(
                                user.uid,
                                "user",
                                onSuccess = {
                                    busy = false
                                    showRoleDialog = false
                                    selectedUser = null
                                    showMessage("Rol actualizado.")
                                    loadUsers()
                                },
                                onError = {
                                    busy = false
                                    showMessage(
                                        it.message ?: "Error al cambiar el rol."
                                    )
                                }
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UserNavy
                        )
                    ) {
                        Text("Usuario")
                    }

                    Button(
                        onClick = {
                            busy = true

                            UserManagementRepository.updateRole(
                                user.uid,
                                "admin",
                                onSuccess = {
                                    busy = false
                                    showRoleDialog = false
                                    selectedUser = null
                                    showMessage("Rol actualizado.")
                                    loadUsers()
                                },
                                onError = {
                                    busy = false
                                    showMessage(
                                        it.message ?: "Error al cambiar el rol."
                                    )
                                }
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UserNavy
                        )
                    ) {
                        Text("Administrador")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        showRoleDialog = false
                        selectedUser = null
                    }
                ) {
                    Text("Cerrar", color = UserGold)
                }
            }
        )
    }

    // --------------------------------------------------
    // DIÁLOGO RECUPERAR CONTRASEÑA
    // --------------------------------------------------

    if (showPasswordDialog && passwordUser != null) {
        val user = passwordUser!!

        AlertDialog(
            onDismissRequest = {
                if (!busy) {
                    showPasswordDialog = false
                    passwordUser = null
                }
            },
            containerColor = UserCard,
            title = {
                Text(
                    "Recuperar contraseña",
                    color = UserGold
                )
            },
            text = {
                Text(
                    "Se enviará un correo de recuperación a:\n\n${user.email}\n\n" +
                            "El usuario podrá establecer una contraseña nueva desde el enlace.",
                    color = UserWhite
                )
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true

                        UserManagementRepository.resetPassword(
                            email = user.email,
                            onSuccess = {
                                busy = false
                                showPasswordDialog = false
                                passwordUser = null

                                showMessage(
                                    "Correo de recuperación enviado."
                                )
                            },
                            onError = {
                                busy = false
                                showMessage(
                                    it.message
                                        ?: "No se pudo enviar el correo."
                                )
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UserGold,
                        contentColor = UserNavy
                    )
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = UserNavy
                        )
                    } else {
                        Text("Enviar correo")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        showPasswordDialog = false
                        passwordUser = null
                    }
                ) {
                    Text("Cancelar", color = UserGray)
                }
            }
        )
    }
}