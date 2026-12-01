
package com.epoxicotiza.app.ui.navigation

import androidx.compose.foundation.layout.Column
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

import com.epoxicotiza.app.ui.screens.home.HomeScreen
import com.epoxicotiza.app.ui.screens.login.LoginScreen
import com.epoxicotiza.app.ui.screens.register.RegisterScreen

import com.epoxicotiza.app.ui.screens.quotation.QuotationScreen
import com.epoxicotiza.app.ui.screens.quotation.QuoteDraft
import com.epoxicotiza.app.ui.screens.quotation.QuoteReviewScreen

import com.epoxicotiza.app.ui.screens.materials.MaterialsScreen
import com.epoxicotiza.app.ui.screens.materials.SelectedMaterial

import com.epoxicotiza.app.ui.screens.admin.PriceAdminScreen
import com.epoxicotiza.app.ui.screens.history.QuoteHistoryScreen

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    // ======================================
    // ESTADOS GENERALES DE LA APLICACIÓN
    // ======================================

    val selectedMaterials = remember {
        mutableStateOf<List<SelectedMaterial>>(emptyList())
    }

    val quoteDraft = remember {
        mutableStateOf<QuoteDraft?>(null)
    }

    val isLoading = remember {
        mutableStateOf(false)
    }

    val loginError = remember {
        mutableStateOf<String?>(null)
    }

    val isAdmin = remember {
        mutableStateOf(false)
    }

    // ======================================
    // NAVEGACIÓN PRINCIPAL
    // ======================================

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {

        // ==================================
        // LOGIN
        // ==================================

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

                                        // Consultar rol en Firestore.
                                        FirebaseFirestore
                                            .getInstance("default")
                                            .collection("users")
                                            .document(uid)
                                            .get()
                                            .addOnSuccessListener { document ->

                                                val role =
                                                    document.getString("role")

                                                if (
                                                    !document.exists() ||
                                                    (role != "admin" && role != "user")
                                                ) {

                                                    loginError.value =
                                                        "El perfil no tiene un rol válido."

                                                    FirebaseAuthManager.logout()

                                                    isAdmin.value = false

                                                } else {

                                                    isAdmin.value =
                                                        role == "admin"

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

                onSignUpClick = {

                    loginError.value = null

                    navController.navigate("register")
                }
            )
        }

        // ==================================
        // REGISTRO DE USUARIOS
        // ==================================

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

        // ==================================
        // MENÚ PRINCIPAL
        // ==================================

        composable("home") {

            HomeScreen(

                isAdmin = isAdmin.value,

                // NUEVA COTIZACIÓN
                onNewQuoteClick = {

                    selectedMaterials.value = emptyList()
                    quoteDraft.value = null

                    navController.navigate("quotation")
                },

                // HISTORIAL DE COTIZACIONES
                onHistoryClick = {

                    navController.navigate("quoteHistory")
                },

                // ADMINISTRACIÓN DE PRECIOS
                onAdminPricesClick = {

                    if (isAdmin.value) {
                        navController.navigate("priceAdmin")
                    }
                },

                // CERRAR SESIÓN
                onLogoutClick = {

                    FirebaseAuthManager.logout()

                    isAdmin.value = false
                    selectedMaterials.value = emptyList()
                    quoteDraft.value = null

                    loginError.value = null

                    navController.navigate("login") {
                        popUpTo("home") {
                            inclusive = true
                        }
                    }
                }
            )
        }

        // ==================================
        // ADMINISTRACIÓN DE PRECIOS
        // ==================================

        composable("priceAdmin") {

            if (isAdmin.value) {

                PriceAdminScreen(
                    onBackClick = {

                        navController.popBackStack()
                    }
                )

            } else {

                Column(
                    modifier = Modifier.padding(24.dp)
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

                        Text("Regresar")
                    }
                }
            }
        }

        // ==================================
        // HISTORIAL DE COTIZACIONES
        // ==================================

        composable("quoteHistory") {

            QuoteHistoryScreen(
                onBackClick = {

                    navController.popBackStack()
                }
            )
        }

        // ==================================
        // DATOS DE LA COTIZACIÓN
        // ==================================

        composable("quotation") {

            QuotationScreen(

                onBackClick = {

                    navController.popBackStack()
                },

                selectedMaterials = selectedMaterials.value,

                onContinueClick = { draft ->

                    quoteDraft.value = draft

                    navController.navigate("materials")
                }
            )
        }

        // ==================================
        // SELECCIÓN DE MATERIALES
        // ==================================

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

        // ==================================
        // REVISIÓN Y GUARDADO
        // ==================================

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
                    }
                )

            } else {

                Column(
                    modifier = Modifier.padding(24.dp)
                ) {

                    Text(
                        text = "No se encontraron los datos de la cotización.",
                        color = Color.White
                    )

                    TextButton(
                        onClick = {

                            navController.popBackStack("home", false)
                        }
                    ) {

                        Text("Regresar al inicio")
                    }
                }
            }
        }
    }
}
