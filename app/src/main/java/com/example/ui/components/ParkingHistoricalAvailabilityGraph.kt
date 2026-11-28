package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AreaHistoricalAvailability
import com.example.data.model.HourlyVacancyRecord
import com.example.data.model.MicroArea
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.RomanGold

/**
 * Historical Availability and Vacancy Rate graph powered by Cloud Firestore data,
 * displaying typical parking vacancy across 24 hours with an emphatic highlight on the
 * current time of day.
 */
@Composable
fun ParkingHistoricalAvailabilityGraph(
    historicalData: AreaHistoricalAvailability,
    onOpenTrendsDetails: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val records = historicalData.hourlyRecords
    val currentHour = historicalData.currentHour
    var selectedHour by remember { mutableIntStateOf(currentHour) }

    val activeRecord = records.find { it.hourOfDay == selectedHour } ?: records.firstOrNull()
    val isCurrentActive = selectedHour == currentHour

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141A24)),
        border = BorderStroke(1.2.dp, RomanGold.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("historical_availability_graph_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header with Cloud Firestore badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = RomanGold.copy(alpha = 0.18f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.QueryStats,
                                contentDescription = null,
                                tint = RomanGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Disponibilità Storica (Firestore)",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tasso posti liberi tipico per fascia oraria",
                            color = Color.LightGray,
                            fontSize = 10.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1D2838),
                    border = BorderStroke(0.8.dp, BrandNeonCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("firestore_data_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = "Cloud Firestore",
                            tint = BrandNeonCyan,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Firestore Sync",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandNeonCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Prominent Current Time of Day Vacancy Rate Highlight
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1C2432),
                border = BorderStroke(
                    1.dp,
                    if (isCurrentActive) RomanGold else Color(0xFF2C394A)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("current_time_vacancy_banner")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isCurrentActive) "Ore ${String.format("%02d:00", currentHour)} (ORA ATTUALE)" else "Ore ${String.format("%02d:00", selectedHour)} (Selezionata)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrentActive) RomanGold else Color.White
                            )
                            if (isCurrentActive) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = RomanGold,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = "LIVE",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF12161E),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        val rate = activeRecord?.vacancyRatePercent ?: historicalData.currentVacancyRate
                        val congestion = activeRecord?.congestionLevel ?: historicalData.currentCongestionLevel
                        val turnover = activeRecord?.turnoverRate ?: "Normale"

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tasso Vacancy Tipico: $rate% Posti Liberi",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                rate <= 24 -> AvailRed
                                rate <= 50 -> AvailAmber
                                else -> AvailGreen
                            }
                        )
                        Text(
                            text = "Congestione: $congestion • Rotazione: $turnover",
                            fontSize = 10.sp,
                            color = Color.LightGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val rate = activeRecord?.vacancyRatePercent ?: historicalData.currentVacancyRate
                    Surface(
                        shape = CircleShape,
                        color = when {
                            rate <= 24 -> AvailRed.copy(alpha = 0.2f)
                            rate <= 50 -> AvailAmber.copy(alpha = 0.2f)
                            else -> AvailGreen.copy(alpha = 0.2f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                rate <= 24 -> AvailRed
                                rate <= 50 -> AvailAmber
                                else -> AvailGreen
                            }
                        ),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$rate%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 24-Hour Interactive Vacancy Rate Bar Chart
            Text(
                text = "Andamento 24h Tasso di Posti Liberi (Tocca una colonna per analizzare):",
                fontSize = 10.sp,
                color = Color.LightGray
            )

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .background(Color(0xFF0F151E), RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("historical_vacancy_24h_chart")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    records.forEach { rec ->
                        val isThisCurrent = rec.hourOfDay == currentHour
                        val isSelected = rec.hourOfDay == selectedHour
                        val heightFraction = (rec.vacancyRatePercent / 100f).coerceIn(0.12f, 1f)

                        val barColor = when {
                            rec.vacancyRatePercent <= 24 -> AvailRed
                            rec.vacancyRatePercent <= 50 -> AvailAmber
                            else -> AvailGreen
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { selectedHour = rec.hourOfDay },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (isThisCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(RomanGold, CircleShape)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (isSelected || isThisCurrent) 0.85f else 0.65f)
                                    .fillMaxHeight(heightFraction)
                                    .background(
                                        color = if (isSelected) RomanGold else barColor,
                                        shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                                    )
                                    .then(
                                        if (isThisCurrent) Modifier.border(1.dp, RomanGold, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        else Modifier
                                    )
                            )
                        }
                    }
                }
            }

            // Hour labels (00, 04, 08, 12, 16, 20, 23)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0, 4, 8, 12, 16, 20, 23).forEach { h ->
                    Text(
                        text = String.format("%02d:00", h),
                        fontSize = 8.sp,
                        color = if (h == currentHour) RomanGold else Color.Gray,
                        fontWeight = if (h == currentHour) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Peak difficulty and Optimal windows summary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AvailRed.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, AvailRed.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.TrendingDown, contentDescription = null, tint = AvailRed, modifier = Modifier.size(11.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Picco Congestione", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AvailRed)
                        }
                        Text(
                            text = historicalData.peakDifficultyWindow,
                            fontSize = 9.sp,
                            color = Color.LightGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AvailGreen.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, AvailGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = AvailGreen, modifier = Modifier.size(11.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Finestra Ottimale", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AvailGreen)
                        }
                        Text(
                            text = historicalData.optimalParkingWindow,
                            fontSize = 9.sp,
                            color = Color.LightGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
