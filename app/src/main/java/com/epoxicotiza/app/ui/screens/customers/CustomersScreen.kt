
package com.epoxicotiza.app.ui.screens.customers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.epoxicotiza.app.data.clients.Client
import com.epoxicotiza.app.data.clients.ClientRepository

private val Navy = Color(0xFF071321)
private val CardColor = Color(0xFF172534)
private val Gold = Color(0xFFDDAA35)
private val GoldLight = Color(0xFFF3C65B)
private val White = Color.White
private val Gray = Color(0xFFAAB5C0)
private val Red = Color(0xFFFF7777)
private val BorderGray = Color(0xFF435365)

@Composable
fun CustomersScreen(
    onBackClick: () -> Unit
) {
    var clients by remember {
        mutableStateOf<List<Client>>(emptyList())
    }

    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<Client?>(null) }
    var clientToDelete by remember { mutableStateOf<Client?>(null) }

    fun loadClients() {
        isLoading = true
        errorMessage = null

        ClientRepository.getClients(
            onSuccess = {
                clients = it
                isLoading = false
            },
            onError = {
                errorMessage = it.localizedMessage
                    ?: "No se pudieron consultar los clientes."
                isLoading = false
            }
        )
    }

    LaunchedEffect(Unit) {
        loadClients()
    }

    val search = searchText.trim().lowercase()

    val filteredClients = clients.filter { client ->
        search.isBlank() ||
                client.name.lowercase().contains(search) ||
                client.phone.lowercase().contains(search) ||
                client.email.lowercase().contains(search) ||
                client.address.lowercase().contains(search)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        TextButton(onClick = onBackClick) {
            Text("‹  Volver", color = GoldLight)
        }

        Text(
            "Clientes",
            color = White,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Directorio de clientes de COVERCRETE",
            color = Gray,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Buscar cliente") },
            placeholder = {
                Text("Nombre, teléfono, correo o domicilio")
            },
            shape = RoundedCornerShape(12.dp),
            colors = customerFieldColors()
        )

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                editingClient = null
                showEditor = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Gold,
                contentColor = Navy
            )
        ) {
            Text(
                "+ Registrar cliente",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        when {
            isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = Gold)
                    Spacer(Modifier.height(10.dp))
                    Text("Cargando clientes...", color = Gray)
                }
            }

            errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(errorMessage.orEmpty(), color = Red)

                    TextButton(onClick = { loadClients() }) {
                        Text("Reintentar", color = GoldLight)
                    }
                }
            }

            filteredClients.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (clients.isEmpty()) {
                            "Todavía no hay clientes registrados."
                        } else {
                            "No se encontraron clientes."
                        },
                        color = White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        "Registra un cliente para tener sus datos disponibles al cotizar.",
                        color = Gray,
                        fontSize = 13.sp
                    )
                }
            }

            else -> {
                Text(
                    "${filteredClients.size} cliente(s)",
                    color = GoldLight,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(7.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        filteredClients,
                        key = { it.id }
                    ) { client ->

                        CustomerCard(
                            client = client,
                            onEdit = {
                                editingClient = client
                                showEditor = true
                            },
                            onDelete = {
                                clientToDelete = client
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        CustomerEditorDialog(
            client = editingClient,
            isSaving = isSaving,
            onDismiss = {
                if (!isSaving) showEditor = false
            },
            onSave = { name, phone, email, address, notes ->

                isSaving = true
                errorMessage = null

                ClientRepository.saveClient(
                    clientId = editingClient?.id,
                    name = name,
                    phone = phone,
                    email = email,
                    address = address,
                    notes = notes,
                    onSuccess = {
                        isSaving = false
                        showEditor = false
                        editingClient = null
                        loadClients()
                    },
                    onError = {
                        isSaving = false
                        errorMessage = it.localizedMessage
                            ?: "No se pudo guardar el cliente."
                    }
                )
            }
        )
    }

    clientToDelete?.let { client ->
        AlertDialog(
            onDismissRequest = {
                clientToDelete = null
            },
            title = {
                Text("Eliminar cliente")
            },
            text = {
                Text("¿Deseas eliminar a ${client.name} del directorio?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ClientRepository.deleteClient(
                            clientId = client.id,
                            onSuccess = {
                                clientToDelete = null
                                loadClients()
                            },
                            onError = {
                                clientToDelete = null
                                errorMessage = it.localizedMessage
                                    ?: "No se pudo eliminar el cliente."
                            }
                        )
                    }
                ) {
                    Text("Eliminar", color = Red)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        clientToDelete = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CustomerCard(
    client: Client,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                client.name,
                color = GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            if (client.phone.isNotBlank()) {
                CustomerDetail("Teléfono", client.phone)
            }

            if (client.email.isNotBlank()) {
                CustomerDetail("Correo", client.email)
            }

            if (client.address.isNotBlank()) {
                CustomerDetail("Domicilio", client.address)
            }

            if (client.notes.isNotBlank()) {
                CustomerDetail("Notas", client.notes)
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEdit) {
                    Text("Editar", color = GoldLight)
                }

                TextButton(onClick = onDelete) {
                    Text("Eliminar", color = Red)
                }
            }
        }
    }
}

@Composable
private fun CustomerDetail(
    label: String,
    value: String
) {
    Spacer(Modifier.height(4.dp))

    Text(
        "$label: $value",
        color = Gray,
        fontSize = 12.sp
    )
}

@Composable
private fun CustomerEditorDialog(
    client: Client?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        String,
        String,
        String,
        String,
        String
    ) -> Unit
) {
    var name by rememberSaveable(client?.id) {
        mutableStateOf(client?.name.orEmpty())
    }

    var phone by rememberSaveable(client?.id) {
        mutableStateOf(client?.phone.orEmpty())
    }

    var email by rememberSaveable(client?.id) {
        mutableStateOf(client?.email.orEmpty())
    }

    var address by rememberSaveable(client?.id) {
        mutableStateOf(client?.address.orEmpty())
    }

    var notes by rememberSaveable(client?.id) {
        mutableStateOf(client?.notes.orEmpty())
    }

    var validationError by remember {
        mutableStateOf<String?>(null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (client == null) {
                    "Registrar cliente"
                } else {
                    "Editar cliente"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nombre del cliente *") },
                    singleLine = true,
                    colors = dialogFieldColors()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Teléfono") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    ),
                    colors = dialogFieldColors()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    colors = dialogFieldColors()
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Domicilio") },
                    minLines = 2,
                    colors = dialogFieldColors()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notas (opcional)") },
                    minLines = 2,
                    colors = dialogFieldColors()
                )

                validationError?.let {
                    Text(it, color = Red, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        validationError =
                            "El nombre del cliente es obligatorio."
                    } else {
                        onSave(
                            name.trim(),
                            phone,
                            email,
                            address,
                            notes
                        )
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Navy,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Guardar")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun customerFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = White,
        unfocusedTextColor = White,
        focusedLabelColor = GoldLight,
        unfocusedLabelColor = Gray,
        cursorColor = Gold,
        focusedBorderColor = Gold,
        unfocusedBorderColor = BorderGray,
        focusedContainerColor = CardColor,
        unfocusedContainerColor = CardColor
    )

@Composable
private fun dialogFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Gold,
        unfocusedBorderColor = BorderGray,
        focusedLabelColor = Gold,
        cursorColor = Gold
    )
