
package com.epoxicotiza.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ======================================
// COLORES COVERCRETE
// ======================================

private val Navy = Color(0xFF071321)
private val NavyCard = Color(0xFF102235)
private val Gold = Color(0xFFDDAA35)
private val White = Color(0xFFF5F7FA)
private val Gray = Color(0xFFB8C2CC)
private val GoldDark = Color(0xFF352B19)

// ======================================
// MODELO DE OPCIONES
// ======================================

private data class HomeOption(
    val title: String,
    val description: String,
    val symbol: String,
    val onClick: () -> Unit
)

// ======================================
// PANTALLA PRINCIPAL
// ======================================

@Composable
fun HomeScreen(
    onNewQuoteClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    isAdmin: Boolean = false,
    onAdminPricesClick: () -> Unit = {},
    onAdminDashboardClick: () -> Unit = {},
    onUsersAdminClick: () -> Unit = {},
    onClientsClick: () -> Unit = {},
    onInventoryClick: () -> Unit = {}
) {

    // OPCIONES DEL MENÚ

    val options = buildList {

        add(
            HomeOption(
                title = "Nueva cotización",
                description = "Crear una nueva cotización",
                symbol = "＋",
                onClick = onNewQuoteClick
            )
        )

        add(
            HomeOption(
                title = "Historial",
                description = "Consultar cotizaciones anteriores",
                symbol = "▤",
                onClick = onHistoryClick
            )
        )

        add(
            HomeOption(
                title = "Clientes",
                description = "Directorio de clientes",
                symbol = "♙",
                onClick = onClientsClick
            )
        )

        add(
            HomeOption(
                title = "Inventario",
                description = "Consultar materiales y productos",
                symbol = "▦",
                onClick = onInventoryClick
            )
        )

        if (isAdmin) {

            add(
                HomeOption(
                    title = "Panel administrativo",
                    description = "Estadísticas y actividad comercial",
                    symbol = "▥",
                    onClick = onAdminDashboardClick
                )
            )

            add(
                HomeOption(
                    title = "Administrar precios",
                    description = "Listas de precios y productos",
                    symbol = "$",
                    onClick = onAdminPricesClick
                )
            )

            add(
                HomeOption(
                    title = "Administrar usuarios",
                    description = "Control de cuentas y permisos",
                    symbol = "♙",
                    onClick = onUsersAdminClick
                )
            )
        }
    }

    // CONTENEDOR PRINCIPAL

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(
                horizontal = 20.dp,
                vertical = 14.dp
            )
    ) {

        // ENCABEZADO

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column {

                Text(
                    text = "COVERCRETE",
                    color = Gold,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp
                )

                Spacer(Modifier.height(3.dp))

                Text(
                    text = "CONSTRUCTION PARTNER",
                    color = Gray,
                    fontSize = 9.sp,
                    letterSpacing = 1.7.sp
                )
            }

            Surface(
                color = GoldDark,
                shape = RoundedCornerShape(20.dp)
            ) {

                Text(
                    text = if (isAdmin) "ADMIN" else "USER",
                    color = Gold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(
                        horizontal = 13.dp,
                        vertical = 7.dp
                    )
                )
            }
        }

        Spacer(Modifier.height(30.dp))

        // BIENVENIDA

        Text(
            text = if (isAdmin) {
                "Panel principal"
            } else {
                "Bienvenido"
            },
            color = White,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = if (isAdmin) {
                "Administración y control de COVERCRETE"
            } else {
                "Bienvenido a COVERCRETE"
            },
            color = Gray,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(Modifier.height(24.dp))

        // CUADRÍCULA DE OPCIONES

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
            contentPadding = PaddingValues(
                top = 3.dp,
                bottom = 12.dp
            )
        ) {

            items(
                items = options,
                key = { it.title }
            ) { option ->

                HomeOptionCard(option = option)
            }
        }

        // PIE DE PÁGINA

        Text(
            text = "COVERCRETE S.A. de C.V.",
            color = Gray.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.7.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        // BOTÓN CERRAR SESIÓN FIJO ABAJO

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clickable {
                    onLogoutClick()
                },
            shape = RoundedCornerShape(13.dp),
            color = Color(0xFF192C3E),
            border = BorderStroke(
                1.dp,
                Gold.copy(alpha = 0.75f)
            )
        ) {

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "↪",
                    color = Gold,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.width(9.dp))

                Text(
                    text = "Cerrar sesión",
                    color = White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ======================================
// TARJETA DE OPCIONES
// ======================================

@Composable
private fun HomeOptionCard(
    option: HomeOption
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(185.dp)
            .clickable {
                option.onClick()
            },
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(
            containerColor = NavyCard
        ),
        border = BorderStroke(
            width = 1.dp,
            color = Gold.copy(alpha = 0.38f)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            // ICONO

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GoldDark.copy(alpha = 0.75f)
            ) {

                Box(
                    modifier = Modifier.size(43.dp),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        text = option.symbol,
                        color = Gold,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // INFORMACIÓN

            Column {

                Text(
                    text = option.title,
                    color = White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 21.sp
                )

                Spacer(Modifier.height(7.dp))

                Text(
                    text = option.description,
                    color = Gray,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }

            // INDICADOR

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {

                Text(
                    text = "→",
                    color = Gold,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
