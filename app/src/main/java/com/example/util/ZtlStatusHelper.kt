package com.example.util

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.LocalNightModeActive
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Result of the Termini-Esquilino ZTL real-time status check.
 */
data class ZtlStatusResult(
    val isActive: Boolean,
    val isHoliday: Boolean,
    val holidayName: String?,
    val statusTitle: String,
    val statusSubtitle: String,
    val activeScheduleDescription: String,
    val currentTimeRomeFormatted: String,
    val permitExemptionSummary: String = "Esenzione totale per auto 100% elettriche, residenti con permesso e contrassegno CUDE disabili."
)

/**
 * Helper utility to evaluate Termini-Esquilino ZTL active hours, daytime/nighttime schedules,
 * and Italian national and Roman local holiday exemptions.
 */
object ZtlStatusHelper {

    private val ROME_TIME_ZONE = TimeZone.getTimeZone("Europe/Rome")

    /**
     * Checks if the given calendar date falls on an Italian public holiday
     * or the local Rome patronal feast (Santi Pietro e Paolo, 29 Giugno).
     */
    fun checkItalianHoliday(calendar: Calendar): Pair<Boolean, String?> {
        val month = calendar.get(Calendar.MONTH) // 0-based: 0 = Jan, 11 = Dec
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val year = calendar.get(Calendar.YEAR)

        // Fixed holidays in Italy & Rome
        val fixedHoliday = when (month) {
            Calendar.JANUARY -> when (day) {
                1 -> "Capodanno"
                6 -> "Epifania"
                else -> null
            }
            Calendar.APRIL -> when (day) {
                25 -> "Festa della Liberazione"
                else -> null
            }
            Calendar.MAY -> when (day) {
                1 -> "Festa del Lavoro"
                else -> null
            }
            Calendar.JUNE -> when (day) {
                2 -> "Festa della Repubblica"
                29 -> "Santi Pietro e Paolo (Patrono di Roma)"
                else -> null
            }
            Calendar.AUGUST -> when (day) {
                15 -> "Ferragosto (Assunzione)"
                else -> null
            }
            Calendar.NOVEMBER -> when (day) {
                1 -> "Tutti i Santi"
                else -> null
            }
            Calendar.DECEMBER -> when (day) {
                8 -> "Immacolata Concezione"
                25 -> "Natale"
                26 -> "Santo Stefano"
                else -> null
            }
            else -> null
        }

        if (fixedHoliday != null) {
            return true to fixedHoliday
        }

        // Variable holidays: Easter (Pasqua) and Easter Monday (Lunedì dell'Angelo)
        val (easterMonth, easterDay) = calculateEasterSunday(year)
        if (month == easterMonth && day == easterDay) {
            return true to "Pasqua"
        }

        // Easter Monday is Easter Sunday + 1 day
        val easterCal = Calendar.getInstance(ROME_TIME_ZONE).apply {
            set(year, easterMonth, easterDay)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        if (month == easterCal.get(Calendar.MONTH) && day == easterCal.get(Calendar.DAY_OF_MONTH)) {
            return true to "Lunedì dell'Angelo (Pasquetta)"
        }

        return false to null
    }

    /**
     * Calculates Easter Sunday for a given year using the Meeus/Jones/Butcher algorithm.
     * Returns Pair(month [0-based], dayOfMonth).
     */
    fun calculateEasterSunday(year: Int): Pair<Int, Int> {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31 - 1 // 0-based (Calendar.MARCH or Calendar.APRIL)
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return Pair(month, day)
    }

    /**
     * Helper function determining if the Termini-Esquilino ZTL (Centro Storico sector)
     * is currently active or disabled, factoring in time-of-day, day of week, and holiday exemptions.
     */
    fun checkTerminiEsquilinoZtl(
        calendar: Calendar = Calendar.getInstance(ROME_TIME_ZONE)
    ): ZtlStatusResult {
        val (isHoliday, holidayName) = checkItalianHoliday(calendar)
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val timeInMinutes = hour * 60 + minute
        val month = calendar.get(Calendar.MONTH)

        val timeFormat = SimpleDateFormat("HH:mm", Locale.ITALY).apply { timeZone = ROME_TIME_ZONE }
        val currentTimeFormatted = timeFormat.format(calendar.time)

        // Rule 1: National/Roman Public Holiday
        // In Rome, daytime ZTL is completely deactivated on Sundays and Public Holidays.
        // Night ZTL is also suspended on national holiday eves unless falling on standard Fri/Sat night.
        if (isHoliday) {
            return ZtlStatusResult(
                isActive = false,
                isHoliday = true,
                holidayName = holidayName,
                statusTitle = "🟢 ZTL NON ATTIVA • FESTIVO ($holidayName)",
                statusSubtitle = "Giorno Festivo: $holidayName. Telecamere ai varchi spente.",
                activeScheduleDescription = "Nei giorni festivi la ZTL diurna è disattivata h24.",
                currentTimeRomeFormatted = currentTimeFormatted
            )
        }

        // Rule 2: Sunday (Domenica)
        if (dayOfWeek == Calendar.SUNDAY) {
            val isSundayLateNight = timeInMinutes <= 180 // 00:00 - 03:00 (Saturday night extension)
            if (isSundayLateNight && month != Calendar.AUGUST) {
                return ZtlStatusResult(
                    isActive = true,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🔴 ZTL NOTTURNA ATTIVA",
                    statusSubtitle = "Prolungamento varco notturno del sabato fino alle 03:00.",
                    activeScheduleDescription = "Notturna: Ven-Sab 23:00 - 03:00",
                    currentTimeRomeFormatted = currentTimeFormatted
                )
            } else {
                return ZtlStatusResult(
                    isActive = false,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🟢 ZTL NON ATTIVA • ACCESSO LIBERO",
                    statusSubtitle = "Domenica: transito e sosta consentiti senza permesso ZTL.",
                    activeScheduleDescription = "Domenica non soggetta a restrizioni diurne.",
                    currentTimeRomeFormatted = currentTimeFormatted
                )
            }
        }

        // Rule 3: Weekdays (Lunedì - Venerdì)
        // Diurna: 06:30 - 18:00 (390..1080)
        // Notturna Venerdì: 23:00 - 03:00 (1380..1440)
        if (dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY) {
            val isDayActive = timeInMinutes in 390..1080 // 06:30 to 18:00
            val isFridayNightActive = (dayOfWeek == Calendar.FRIDAY && timeInMinutes >= 1380 && month != Calendar.AUGUST)

            return if (isDayActive) {
                val remainingMin = 1080 - timeInMinutes
                ZtlStatusResult(
                    isActive = true,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🔴 ZTL ATTIVA • FASCIA DIURNA",
                    statusSubtitle = "Varchi elettronici e telecamere in funzione fino alle 18:00 (-$remainingMin min).",
                    activeScheduleDescription = "Orario Diurno Feriale: 06:30 - 18:00 (Lun-Ven)",
                    currentTimeRomeFormatted = currentTimeFormatted
                )
            } else if (isFridayNightActive) {
                ZtlStatusResult(
                    isActive = true,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🔴 ZTL ATTIVA • FASCIA NOTTURNA",
                    statusSubtitle = "Varco notturno del venerdì attivo dalle 23:00 alle 03:00.",
                    activeScheduleDescription = "Orario Notturno: 23:00 - 03:00",
                    currentTimeRomeFormatted = currentTimeFormatted
                )
            } else {
                ZtlStatusResult(
                    isActive = false,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🟢 ZTL NON ATTIVA • ACCESSO LIBERO",
                    statusSubtitle = "Fascia oraria libera. Varchi spenti fino alle 06:30 (o 23:00 ven).",
                    activeScheduleDescription = "Diurna: 06:30 - 18:00 | Notturna: Ven-Sab 23:00 - 03:00",
                    currentTimeRomeFormatted = currentTimeFormatted
                )
            }
        }

        // Rule 4: Saturday (Sabato)
        // Diurna Sabato: 14:00 - 18:00 (840..1080)
        // Notturna Sabato: 23:00 - 03:00 (1380..1440)
        if (dayOfWeek == Calendar.SATURDAY) {
            val isSaturdayNightCarryover = timeInMinutes <= 180 && month != Calendar.AUGUST // Friday night until 03:00
            val isSaturdayDayActive = timeInMinutes in 840..1080 // 14:00 to 18:00
            val isSaturdayNightActive = timeInMinutes >= 1380 && month != Calendar.AUGUST // 23:00+

            return if (isSaturdayNightCarryover || isSaturdayDayActive || isSaturdayNightActive) {
                val scheduleLabel = if (isSaturdayDayActive) "Diurna Sabato: 14:00 - 18:00" else "Notturna Sabato: 23:00 - 03:00"
                ZtlStatusResult(
                    isActive = true,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🔴 ZTL ATTIVA • SABATO",
                    statusSubtitle = "Telecamere attive sul perimetro della ZTL di zona.",
                    activeScheduleDescription = scheduleLabel,
                    currentTimeRomeFormatted = currentTimeFormatted
                )
            } else {
                ZtlStatusResult(
                    isActive = false,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🟢 ZTL NON ATTIVA • ACCESSO LIBERO",
                    statusSubtitle = "Mattina del sabato libera (divieto solo 14:00-18:00 e 23:00-03:00).",
                    activeScheduleDescription = "Diurna Sab: 14:00 - 18:00 | Notturna: 23:00 - 03:00",
                    currentTimeRomeFormatted = currentTimeFormatted
                )
            }
        }

        // Fallback default
        return ZtlStatusResult(
            isActive = false,
            isHoliday = false,
            holidayName = null,
            statusTitle = "🟢 ZTL NON ATTIVA",
            statusSubtitle = "Accesso non soggetto a restrizione attiva",
            activeScheduleDescription = "Diurna: Lun-Ven 06:30-18:00, Sab 14:00-18:00",
            currentTimeRomeFormatted = currentTimeFormatted
        )
    }

    /**
     * Universal location-aware ZTL/LEZ evaluator for any city or town worldwide.
     */
    fun checkUniversalZoneStatus(
        location: com.google.android.gms.maps.model.LatLng?,
        ztlZones: List<com.example.data.model.ZtlZone>,
        calendar: Calendar = Calendar.getInstance()
    ): ZtlStatusResult {
        if (location == null || ztlZones.isEmpty()) {
            val formatted = SimpleDateFormat("HH:mm", Locale.getDefault()).format(calendar.time)
            return ZtlStatusResult(
                isActive = false,
                isHoliday = false,
                holidayName = null,
                statusTitle = "🟢 ZONA LIBERA • NO ZTL",
                statusSubtitle = "Nessun varco elettronico o ZTL limitrofa rilevata nella tua area.",
                activeScheduleDescription = "Circolazione libera 24h su 24",
                currentTimeRomeFormatted = formatted,
                permitExemptionSummary = "Puoi circolare e sostare liberamente rispettando la segnaletica stradale locale."
            )
        }
        val safeLocation = location
        val activeZones = ztlZones.filter { it.isCurrentlyActive(calendar) }
        val insideActive = activeZones.firstOrNull { it.isPointInside(safeLocation) }
        val formatted = SimpleDateFormat("HH:mm", Locale.getDefault()).format(calendar.time)
        return when {
            insideActive != null -> ZtlStatusResult(
                isActive = true,
                isHoliday = false,
                holidayName = null,
                statusTitle = "🔴 ZTL ATTIVA • ${insideActive.name}",
                statusSubtitle = insideActive.description,
                activeScheduleDescription = insideActive.dayActiveSchedule,
                currentTimeRomeFormatted = formatted,
                permitExemptionSummary = "Verificare autorizzazioni targa / classe ambientale (${insideActive.nightActiveSchedule})."
            )
            activeZones.isNotEmpty() -> {
                val nearest = activeZones.first()
                ZtlStatusResult(
                    isActive = true,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🟠 ZTL VICINA ATTIVA • ${nearest.name}",
                    statusSubtitle = "Area ZTL attiva nelle vicinanze: la tua posizione attuale è esterna al varco.",
                    activeScheduleDescription = nearest.dayActiveSchedule,
                    currentTimeRomeFormatted = formatted,
                    permitExemptionSummary = "Attiva la modalità Anti-ZTL nella navigazione per evitare l'ingresso."
                )
            }
            else -> {
                val firstZone = ztlZones.first()
                ZtlStatusResult(
                    isActive = false,
                    isHoliday = false,
                    holidayName = null,
                    statusTitle = "🟢 ZTL NON ATTIVA • ${firstZone.name}",
                    statusSubtitle = "Varchi attualmente spenti nella zona.",
                    activeScheduleDescription = firstZone.dayActiveSchedule,
                    currentTimeRomeFormatted = formatted
                )
            }
        }
    }
}

/**
 * Real-time adaptive status indicator chip showing local ZTL state or Free Zone anywhere in the world.
 */
@Composable
fun GlobalZtlStatusIndicator(
    status: ZtlStatusResult,
    hasNearbyZtl: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val indicatorColor = if (isNight) {
        if (status.isActive) Color(0xFFFF6E6E) else Color(0xFF00E676)
    } else {
        if (status.isActive) Color(0xFFB91C1C) else Color(0xFF047857)
    }
    val containerBg = if (isNight) {
        Color(0xFF141A24).copy(alpha = 0.95f)
    } else {
        if (status.isActive) Color(0xFFFEF2F2).copy(alpha = 0.97f) else Color(0xFFECFDF5).copy(alpha = 0.97f)
    }
    val shortLabel = when {
        !hasNearbyZtl -> "NO ZTL • LIBERA"
        status.isActive -> "ZTL ATTIVA"
        else -> "ZTL SPENTA"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        border = BorderStroke(1.3.dp, indicatorColor),
        shadowElevation = 4.dp,
        tonalElevation = 3.dp,
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("ztl_realtime_status_indicator")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(indicatorColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = shortLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = indicatorColor
            )
        }
    }
}

/**
 * Real-time high-tech status indicator chip for the Termini-Esquilino ZTL area (kept for test compatibility).
 */
@Composable
fun TerminiEsquilinoZtlLiveIndicator(
    status: ZtlStatusResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val indicatorColor = if (isNight) {
        if (status.isActive) Color(0xFFFF6E6E) else Color(0xFF00E676)
    } else {
        if (status.isActive) Color(0xFFB91C1C) else Color(0xFF047857)
    }
    val containerBg = if (isNight) {
        Color(0xFF141A24).copy(alpha = 0.95f)
    } else {
        if (status.isActive) Color(0xFFFEF2F2).copy(alpha = 0.97f) else Color(0xFFECFDF5).copy(alpha = 0.97f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        border = BorderStroke(1.3.dp, indicatorColor),
        shadowElevation = 4.dp,
        tonalElevation = 3.dp,
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("ztl_realtime_status_indicator")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(indicatorColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (status.isActive) "ZTL ATTIVA" else "ZTL NON ATTIVA",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = indicatorColor
            )
            if (status.isHoliday) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "• Festivo",
                    fontSize = 11.sp,
                    color = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Detailed modal dialog displaying active ZTL schedules & emission exemptions for any city or free zone.
 */
@Composable
fun TerminiEsquilinoZtlDetailedDialog(
    status: ZtlStatusResult,
    onDismiss: () -> Unit,
    nearbyZones: List<com.example.data.model.ZtlZone> = emptyList(),
    cityLabel: String = "Zona Corrente"
) {
    val indicatorColor = if (status.isActive) AvailRed else AvailGreen
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = DarkSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(indicatorColor, CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (nearbyZones.isEmpty()) "Stato ZTL • $cityLabel" else "Varchi ZTL • $cityLabel",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        text = {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = indicatorColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, indicatorColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = status.statusTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = indicatorColor
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = status.statusSubtitle,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                    }
                }

                if (nearbyZones.isNotEmpty()) {
                    Text(
                        text = "Zone ZTL / Basse Emissioni rilevate:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                    nearbyZones.take(3).forEach { zone ->
                        Text(
                            text = "• ${zone.name}: ${zone.dayActiveSchedule}",
                            fontSize = 11.sp,
                            color = Color.LightGray,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Nessuna ZTL nel raggio locale:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                    Text(
                        text = status.activeScheduleDescription,
                        fontSize = 11.sp,
                        color = Color.LightGray,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "Esenzioni e Permessi:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.White
                )
                Text(
                    text = status.permitExemptionSummary,
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.TerracottaPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Ho Capito", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    )
}
