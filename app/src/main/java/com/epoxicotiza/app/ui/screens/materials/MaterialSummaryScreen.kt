
package com.epoxicotiza.app.ui.screens.materials

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SummaryNavy = Color(0xFF071321)
private val SummaryCard = Color(0xFF172534)
private val SummaryOrange = Color(0xFFFF7417)
private val SummaryWhite = Color.White
private val SummaryGray = Color(0xFFAAB5C0)

@Composable
fun MaterialSummaryScreen(
    selectedMaterials: List<SelectedMaterial>,
    onEditClick: () -> Unit,
    onBackToQuoteClick: () -> Unit
) {

    val totalQuantity = selectedMaterials.sumOf {
        it.quantity
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SummaryNavy)
            .padding(horizontal = 20.dp)
    ) {

        Spacer(Modifier.height(25.dp))

        Text(
            text = "COVERCRETE",
            color = SummaryOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Resumen de materiales",
            color = SummaryWhite,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "${selectedMaterials.size} productos · $totalQuantity unidades",
            color = SummaryGray,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(20.dp))

        HorizontalDivider(color = Color(0xFF344353))

        Spacer(Modifier.height(15.dp))

        if (selectedMaterials.isEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "No hay materiales seleccionados.",
                    color = SummaryGray,
                    fontSize = 14.sp
                )
            }

        } else {

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 15.dp)
            ) {

                items(
                    items = selectedMaterials,
                    key = { it.product.id }
                ) { item ->

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SummaryCard
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = item.product.articleName,
                                color = SummaryWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = "Código: ${item.product.code}",
                                color = SummaryOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = "ID de producto: ${item.product.id}",
                                color = SummaryGray,
                                fontSize = 10.sp
                            )

                            if (item.product.kitId.isNotBlank()) {
                                Text(
                                    text = "ID de kit: ${item.product.kitId}",
                                    color = SummaryGray,
                                    fontSize = 10.sp
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Text(
                                    text = "Cantidad",
                                    color = SummaryGray,
                                    fontSize = 12.sp
                                )

                                Text(
                                    text = item.quantity.toString(),
                                    color = SummaryWhite,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFF344353))

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onEditClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(45.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SummaryCard,
                contentColor = SummaryWhite
            ),
            shape = RoundedCornerShape(9.dp)
        ) {
            Text("Editar materiales")
        }

        Spacer(Modifier.height(9.dp))

        Button(
            onClick = onBackToQuoteClick,
            enabled = selectedMaterials.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(45.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SummaryOrange,
                contentColor = SummaryWhite
            ),
            shape = RoundedCornerShape(9.dp)
        ) {
            Text(
                "Volver a datos de cotización",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(15.dp))
    }
}
