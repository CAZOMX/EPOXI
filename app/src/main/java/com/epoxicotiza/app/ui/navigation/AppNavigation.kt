
package com.epoxicotiza.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.material3.Text

import com.epoxicotiza.app.data.auth.FirebaseAuthManager
import com.epoxicotiza.app.data.auth.LoginResult
import com.epoxicotiza.app.ui.screens.home.HomeScreen
import com.epoxicotiza.app.ui.screens.login.LoginScreen
import com.epoxicotiza.app.ui.screens.register.RegisterScreen
import com.epoxicotiza.app.ui.screens.quotation.QuotationScreen
import com.epoxicotiza.app.ui.screens.quotation.QuoteDraft
import com.epoxicotiza.app.ui.screens.materials.MaterialsScreen
import com.epoxicotiza.app.ui.screens.materials.SelectedMaterial
import com.epoxicotiza.app.ui.screens.quotation.QuoteReviewScreen

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    // Materiales seleccionados para la cotización actual
    val selectedMaterials = remember {
        mutableStateOf<List<SelectedMaterial>>(emptyList())
    }

    // Datos generales de la cotización
    val quoteDraft = remember {
        mutableStateOf<QuoteDraft?>(null)
    }

    val isLoading = remember {
        mutableStateOf(false)
    }

    val loginError = remember {
        mutableStateOf<String?>(null)
    }

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {

        // LOGIN
        composable("login") {

            LoginScreen(
                isLoading = isLoading.value,
                errorMessage = loginError.value,

                onLoginClick = { email, password ->

                    if (!isLoading.value) {

                        isLoading.value = true
                        loginError.value = null

                        FirebaseAuthManager.login(
                            email = email,
                            password = password
                        ) { result ->

                            isLoading.value = false

                            when (result) {

                                is LoginResult.Success -> {

                                    navController.navigate("home") {
                                        popUpTo("login") {
                                            inclusive = true
                                        }
                                        launchSingleTop = true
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

        // REGISTRO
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

        // INICIO
        composable("home") {

            HomeScreen(
                onNewQuoteClick = {

                    // Limpiar información de la cotización anterior
                    selectedMaterials.value = emptyList()
                    quoteDraft.value = null

                    navController.navigate("quotation")
                },

                onLogoutClick = {

                    FirebaseAuthManager.logout()

                    navController.navigate("login") {
                        popUpTo("home") {
                            inclusive = true
                        }
                    }
                }
            )
        }

        // DATOS DE LA COTIZACIÓN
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

        // SELECCIÓN DE MATERIALES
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

                Text(
                    text = "No se encontraron los datos de la cotización."
                )
            }
        }
    }
}
