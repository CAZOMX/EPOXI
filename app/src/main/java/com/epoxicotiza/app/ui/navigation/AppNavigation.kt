package com.epoxicotiza.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

import com.epoxicotiza.app.data.auth.FirebaseAuthManager
import com.epoxicotiza.app.data.auth.LoginResult
import com.epoxicotiza.app.data.quotes.QuoteHistoryItem

import com.epoxicotiza.app.ui.screens.home.HomeScreen
import com.epoxicotiza.app.ui.screens.login.LoginScreen
import com.epoxicotiza.app.ui.screens.login.ForgotPasswordScreen
import com.epoxicotiza.app.ui.screens.register.RegisterScreen

import com.epoxicotiza.app.ui.screens.quotation.QuotationScreen
import com.epoxicotiza.app.ui.screens.quotation.QuoteDraft
import com.epoxicotiza.app.ui.screens.quotation.QuoteReviewScreen
import com.epoxicotiza.app.ui.screens.quotation.QuoteDetailScreen

import com.epoxicotiza.app.ui.screens.materials.MaterialsScreen
import com.epoxicotiza.app.ui.screens.materials.SelectedMaterial

import com.epoxicotiza.app.ui.screens.admin.PriceAdminScreen
import com.epoxicotiza.app.ui.screens.admin.UsersAdminScreen
import com.epoxicotiza.app.ui.screens.admin.AdminDashboardScreen

import com.epoxicotiza.app.ui.screens.customers.CustomersScreen
import java.util.Locale

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    // MATERIALES SELECCIONADOS
    val selectedMaterials = remember {
        mutableStateOf<List<SelectedMaterial>>(emptyList())
    }

    // DATOS DE LA COTIZACIÓN
    val quoteDraft = remember {
        mutableStateOf<QuoteDraft?>(null)
    }

    // COTIZACIÓN SELECCIONADA DEL HISTORIAL
    val selectedHistoryQuote = remember {
        mutableStateOf<QuoteHistoryItem?>(null)
    }

    // ESTADOS DE LOGIN
    val isLoading = remember {
        mutableStateOf(false)
    }

    val loginError = remember {
        mutableStateOf<String?>(null)
    }

    val isAdmin = remember {
        mutableStateOf(false)
    }

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {

        // --------------------------------------------------
        // LOGIN
        // --------------------------------------------------

        composable("login") {

            LoginScreen(
                isLoading = isLoading.value,
                errorMessage = loginError.value,

                onLoginClick = { email, password ->

                    if (!isLoading.value) {

                        isLoading.value = true
                        loginError.value = null
                        isAdmin.value = false

                        FirebaseAuthManager.login(
                            email = email,
                            password = password
                        ) { result ->

                            isLoading.value = false

                            when (result) {

                                is LoginResult.Success -> {

                                    val uid = FirebaseAuth
                                        .getInstance()
                                        .currentUser?.uid

                                    if (uid.isNullOrBlank()) {

                                        loginError.value =
                                            "No se pudo identificar al usuario."

                                        FirebaseAuthManager.logout()

                                    } else {

                                        FirebaseFirestore
                                            .getInstance("default")
                                            .collection("users")
                                            .document(uid)
                                            .get()
                                            .addOnSuccessListener { document ->

                                                // Normalizar el rol para aceptar admin/ADMIN/Administrador,
                                                // evitando que mayúsculas o espacios conviertan al admin en usuario normal.
                                                val role = document.getString("role")
                                                    ?.trim()
                                                    ?.lowercase(Locale.ROOT)

                                                val active =
                                                    document.getBoolean("active") ?: true

                                                val adminRole = role in setOf("admin", "administrador")
                                                val userRole = role in setOf("user", "usuario")

                                                if (
                                                    !document.exists() ||
                                                    (!adminRole && !userRole)
                                                ) {

                                                    loginError.value =
                                                        "El perfil no tiene un rol válido."

                                                    FirebaseAuthManager.logout()
                                                    isAdmin.value = false

                                                } else if (!active) {

                                                    loginError.value =
                                                        "Tu cuenta está desactivada. Contacta al administrador."

                                                    FirebaseAuthManager.logout()
                                                    isAdmin.value = false

                                                } else {

                                                    isAdmin.value = adminRole

                                                    navController.navigate("home") {
                                                        popUpTo("login") {
                                                            inclusive = true
                                                        }
                                                        launchSingleTop = true
                                                    }
                                                }
                                            }
                                            .addOnFailureListener { exception ->

                                                loginError.value =
                                                    exception.localizedMessage
                                                        ?: "No se pudo verificar el usuario."

                                                FirebaseAuthManager.logout()
                                                isAdmin.value = false
                                            }
                                    }
                                }

                                is LoginResult.Failure -> {
                                    loginError.value = result.message
                                }
                            }
                        }
                    }
                },

                onForgotPasswordClick = {
                    navController.navigate("forgotPassword")
                }
            )
        }

        // --------------------------------------------------
        // RECUPERAR CONTRASEÑA
        // --------------------------------------------------

        composable("forgotPassword") {
            ForgotPasswordScreen(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // --------------------------------------------------
        // REGISTRO
        // --------------------------------------------------

        composable("register") {

            RegisterScreen(

                onRegisterClick = { _, _, _ ->

                    navController.navigate("login") {
                        popUpTo("register") {
                            inclusive = true
                        }
                    }
                },

                onLoginClick = {
                    navController.popBackStack()
                }
            )
        }

        // --------------------------------------------------
        // HOME
        // --------------------------------------------------

        composable("home") {

            HomeScreen(

                onNewQuoteClick = {

                    selectedMaterials.value = emptyList()
                    quoteDraft.value = null

                    navController.navigate("quotation")
                },

                onHistoryClick = {
                    navController.navigate("quoteHistory")
                },

                onClientsClick = {
                    navController.navigate("customers")
                },

                onInventoryClick = {
                    // Inventario se conectará posteriormente.
                },

                isAdmin = isAdmin.value,

                // PANEL ADMINISTRATIVO
                onAdminDashboardClick = {

                    if (isAdmin.value) {
                        navController.navigate("adminDashboard")
                    }
                },

                // ADMINISTRACIÓN DE PRECIOS
                onAdminPricesClick = {

                    if (isAdmin.value) {
                        navController.navigate("priceAdmin")
                    }
                },

                // ADMINISTRACIÓN DE USUARIOS
                onUsersAdminClick = {

                    if (isAdmin.value) {
                        navController.navigate("usersAdmin")
                    }
                },

                // CERRAR SESIÓN
                onLogoutClick = {

                    FirebaseAuthManager.logout()

                    isAdmin.value = false
                    selectedMaterials.value = emptyList()
                    quoteDraft.value = null
                    selectedHistoryQuote.value = null

                    navController.navigate("login") {
                        popUpTo("home") {
                            inclusive = true
                        }
                    }
                }
            )
        }

        // --------------------------------------------------
        // CLIENTES
        // --------------------------------------------------

        composable("customers") {

            CustomersScreen(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // --------------------------------------------------
        // HISTORIAL DE COTIZACIONES
        // --------------------------------------------------

        composable("quoteHistory") {

            com.epoxicotiza.app.ui.screens.quotation.QuoteHistoryScreen(

                onBackClick = {
                    navController.popBackStack()
                },

                onViewDetail = { quote ->

                    selectedHistoryQuote.value = quote

                    navController.navigate("quoteDetail")
                }
            )
        }

        // --------------------------------------------------
        // DETALLE DE COTIZACIÓN
        // --------------------------------------------------

        composable("quoteDetail") {

            val quote = selectedHistoryQuote.value

            if (quote != null) {

                QuoteDetailScreen(
                    quote = quote,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

            } else {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF071321))
                        .padding(24.dp)
                ) {

                    Text(
                        text = "No se encontró la cotización seleccionada.",
                        color = Color.White
                    )

                    TextButton(
                        onClick = {
                            navController.popBackStack()
                        }
                    ) {
                        Text(
                            "Regresar",
                            color = Color(0xFFDDAA35)
                        )
                    }
                }
            }
        }

        // --------------------------------------------------
        // PANEL ADMINISTRATIVO
        // --------------------------------------------------

        composable("adminDashboard") {

            if (isAdmin.value) {

                AdminDashboardScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

            } else {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF071321))
                        .padding(24.dp)
                ) {

                    Text(
                        text = "Acceso no autorizado",
                        color = Color.Red
                    )

                    TextButton(
                        onClick = {
                            navController.popBackStack()
                        }
                    ) {
                        Text(
                            "Regresar",
                            color = Color(0xFFDDAA35)
                        )
                    }
                }
            }
        }

        // --------------------------------------------------
        // ADMINISTRACIÓN DE PRECIOS
        // --------------------------------------------------

        composable("priceAdmin") {

            if (isAdmin.value) {

                PriceAdminScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

            } else {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF071321))
                        .padding(24.dp)
                ) {

                    Text(
                        text = "Acceso no autorizado",
                        color = Color.Red
                    )

                    TextButton(
                        onClick = {
                            navController.popBackStack()
                        }
                    ) {
                        Text(
                            "Regresar",
                            color = Color(0xFFDDAA35)
                        )
                    }
                }
            }
        }

        // --------------------------------------------------
        // ADMINISTRACIÓN DE USUARIOS
        // --------------------------------------------------

        composable("usersAdmin") {

            if (isAdmin.value) {

                UsersAdminScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

            } else {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF071321))
                        .padding(24.dp)
                ) {

                    Text(
                        text = "Acceso no autorizado",
                        color = Color.Red
                    )

                    TextButton(
                        onClick = {
                            navController.popBackStack()
                        }
                    ) {
                        Text(
                            "Regresar",
                            color = Color(0xFFDDAA35)
                        )
                    }
                }
            }
        }

        // --------------------------------------------------
        // DATOS DE COTIZACIÓN
        // --------------------------------------------------

        composable("quotation") {

            QuotationScreen(

                onBackClick = {
                    navController.popBackStack()
                },

                onContinueClick = { draft ->

                    quoteDraft.value = draft

                    navController.navigate("materials")
                }
            )
        }

        // --------------------------------------------------
        // SELECCIÓN DE MATERIALES
        // --------------------------------------------------

        composable("materials") {

            MaterialsScreen(

                onBackClick = {
                    navController.popBackStack()
                },

                onSelectionComplete = { selection ->

                    selectedMaterials.value = selection

                    navController.navigate("quoteReview")
                }
            )
        }

        // --------------------------------------------------
        // REVISIÓN DE COTIZACIÓN
        // --------------------------------------------------

        composable("quoteReview") {

            val currentDraft = quoteDraft.value

            if (currentDraft != null) {

                QuoteReviewScreen(

                    draft = currentDraft,

                    selectedMaterials = selectedMaterials.value,

                    onEditQuoteClick = {
                        navController.popBackStack(
                            "quotation",
                            inclusive = false
                        )
                    },

                    onEditMaterialsClick = {
                        navController.popBackStack(
                            "materials",
                            inclusive = false
                        )
                    },

                    isAdmin = isAdmin.value,

                    onQuoteSavedConfirmed = {
                        // Limpiar los datos temporales de la cotización finalizada.
                        selectedMaterials.value = emptyList()
                        quoteDraft.value = null

                        // Regresar al Home existente y quitar las pantallas del proceso.
                        navController.navigate("home") {
                            popUpTo("home") {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    }
                )

            } else {

                Text(
                    text = "No se encontraron los datos de la cotización."
                )
            }
        }
    }
}