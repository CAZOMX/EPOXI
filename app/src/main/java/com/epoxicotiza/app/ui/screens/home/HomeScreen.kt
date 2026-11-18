
package com.epoxicotiza.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
    onLogoutClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CovercreteLogo(
                modifier = Modifier
                    .weight(1f)
                    .height(75.dp)
            )

            Text(
                text = "☰",
                color = White,
                fontSize = 28.sp
            )
        }

        Spacer(modifier = Modifier.height(30.dp))

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Bienvenido",
                color = White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "¿Qué deseas hacer hoy?",
                color = Gray,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(25.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                HomeCard(
                    title = "Nueva cotización",
                    description = "Crea y calcula presupuestos",
                    modifier = Modifier.weight(1f),
                    onClick = onNewQuoteClick,
                    highlighted = true
                )

                HomeCard(
                    title = "Historial",
                    description = "Consulta tus cotizaciones",
                    modifier = Modifier.weight(1f),
                    onClick = {}
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                HomeCard(
                    title = "Clientes",
                    description = "Administra tus contactos",
                    modifier = Modifier.weight(1f),
                    onClick = {}
                )

                HomeCard(
                    title = "Inventario",
                    description = "Controla materiales y costos",
                    modifier = Modifier.weight(1f),
                    onClick = {}
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = onLogoutClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Gold
            )
        ) {
            Text(
                text = "Cerrar sesión",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HomeCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    highlighted: Boolean = false
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(175.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlighted) Gold else Color(0xFF344353)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "◆",
                color = Gold,
                fontSize = 27.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                color = White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                color = Gray,
                fontSize = 13.sp
            )
        }
    }
}
