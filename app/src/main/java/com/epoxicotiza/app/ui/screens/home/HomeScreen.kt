
package com.epoxicotiza.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epoxicotiza.app.ui.components.CovercreteLogo

private val Navy = Color(0xFF071321)
private val CardColor = Color(0xFF172534)
private val Gold = Color(0xFFDDAA35)
private val White = Color.White
private val Gray = Color(0xFFAAB5C0)

@Composable
fun HomeScreen(
    onNewQuoteClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    isAdmin: Boolean = false,
    onAdminPricesClick: () -> Unit = {}
) {

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {

        // Detectar pantallas compactas.
        val compact = maxWidth < 380.dp || maxHeight < 720.dp

        val horizontalPadding = if (compact) 16.dp else 22.dp
        val cardHeight = if (compact) 145.dp else 165.dp
        val logoHeight = if (compact) 62.dp else 75.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = horizontalPadding,
                    vertical = if (compact) 12.dp else 20.dp
                )
        ) {

            // ENCABEZADO
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(logoHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {

                CovercreteLogo(
                    modifier = Modifier
                        .weight(1f)
                        .height(logoHeight)
                )

                Text(
                    text = "☰",
                    color = White,
                    fontSize = if (compact) 25.sp else 28.sp
                )
            }

            Spacer(
                modifier = Modifier.height(
                    if (compact) 22.dp else 30.dp
                )
            )

            // BIENVENIDA
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    text = "Bienvenido",
                    color = White,
                    fontSize = if (compact) 27.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = "¿Qué deseas hacer hoy?",
                    color = Gray,
                    fontSize = if (compact) 15.sp else 16.sp,
                    maxLines = 1
                )
            }

            Spacer(
                modifier = Modifier.height(
                    if (compact) 20.dp else 28.dp
                )
            )

            // PRIMERA FILA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                HomeCard(
                    title = "Nueva cotización",
                    description = "Crea y calcula presupuestos",
                    modifier = Modifier.weight(1f),
                    onClick = onNewQuoteClick,
                    highlighted = true,
                    cardHeight = cardHeight,
                    compact = compact
                )

                HomeCard(
                    title = "Historial",
                    description = "Consulta tus cotizaciones",
                    modifier = Modifier.weight(1f),
                    onClick = onHistoryClick
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // SEGUNDA FILA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                HomeCard(
                    title = "Clientes",
                    description = "Administra tus contactos",
                    modifier = Modifier.weight(1f),
                    onClick = {},
                    cardHeight = cardHeight,
                    compact = compact
                )

                HomeCard(
                    title = "Inventario",
                    description = "Controla materiales y costos",
                    modifier = Modifier.weight(1f),
                    onClick = {},
                    cardHeight = cardHeight,
                    compact = compact
                )
            }

            // ADMINISTRACIÓN
            if (isAdmin) {

                Spacer(modifier = Modifier.height(12.dp))

                HomeCard(
                    title = "Administrar precios",
                    description = "Actualiza precios y productos",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onAdminPricesClick,
                    highlighted = true,
                    cardHeight = if (compact) 112.dp else 125.dp,
                    compact = compact,
                    horizontal = true
                )
            }

            Spacer(
                modifier = Modifier.height(
                    if (compact) 18.dp else 25.dp
                )
            )

            // CERRAR SESIÓN
            OutlinedButton(
                onClick = onLogoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 48.dp else 54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Gold
                ),
                border = BorderStroke(
                    1.dp,
                    Color(0xFF435365)
                )
            ) {

                Text(
                    text = "Cerrar sesión",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 14.sp else 15.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HomeCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    cardHeight: Dp = 145.dp,
    compact: Boolean = false,
    horizontal: Boolean = false
) {

    Card(
        onClick = onClick,
        modifier = modifier.height(cardHeight),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        ),
        border = BorderStroke(
            1.dp,
            if (highlighted) Gold else Color(0xFF344353)
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (compact) 13.dp else 16.dp,
                    vertical = if (compact) 11.dp else 15.dp
                ),
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = "◆",
                color = Gold,
                fontSize = if (compact) 20.sp else 24.sp
            )

            Spacer(
                modifier = Modifier.height(
                    if (compact) 5.dp else 8.dp
                )
            )

            Text(
                text = title,
                color = White,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 14.sp else 16.sp,
                lineHeight = if (compact) 18.sp else 21.sp,
                maxLines = if (horizontal) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(
                modifier = Modifier.height(
                    if (compact) 4.dp else 6.dp
                )
            )

            Text(
                text = description,
                color = Gray,
                fontSize = if (compact) 11.sp else 13.sp,
                lineHeight = if (compact) 15.sp else 18.sp,
                maxLines = if (horizontal) 2 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
