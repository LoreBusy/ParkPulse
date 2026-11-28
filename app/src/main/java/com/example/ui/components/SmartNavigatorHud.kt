package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Straight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import com.example.data.model.ActiveNavigationSession
import com.example.data.model.DepartureSignal
import com.example.data.model.ManeuverType
import com.example.data.model.NavigationTravelMode
import com.example.data.model.ParkingHazardType
import com.example.data.model.WazeCommunityRoadAlert
import com.example.data.model.WazeRoadAlertType
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkOutlineVariant
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DarkSurfaceContainerHigh
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RomanGold
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.theme.TextSecondaryDark
import com.example.util.NavigationHelper

@Composable
fun SmartNavigatorHud(
    session: ActiveNavigationSession,
    onAdvanceStep: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleAvoidZtl: () -> Unit,
    onDivertToSpot: (DepartureSignal) -> Unit,
    onDismissSpotAlert: () -> Unit,
    onStopNavigation: () -> Unit,
    onRegisterParkedStay: () -> Unit,
    onQuickReportHazard: ((ParkingHazardType) -> Unit)? = null,
    onRecenterFollowCamera: () -> Unit = {},
    onReportWazeOrRadarAlert: ((WazeRoadAlertType) -> Unit)? = null,
    onConfirmRadar: (String) -> Unit = {},
    onDismissRadar: (String) -> Unit = {},
    activeWazeAlert: WazeCommunityRoadAlert? = null,
    onConfirmWazeAlert: (String) -> Unit = {},
    onDismissWazeAlert: (String) -> Unit = {},
    languagePreference: String = "it",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentStep = session.currentStep
    val nextStep = session.nextStep
    var showExternalMapOptions by remember { mutableStateOf(false) }

    // Real-time Text-To-Speech engine for genuine voice driving directions (Google Maps & Waze style)
    var ttsEngine by remember { mutableStateOf<android.speech.tts.TextToSpeech?>(null) }
    var isTtsReady by remember { mutableStateOf(false) }

    androidx.compose.runtime.DisposableEffect(context, languagePreference) {
        val ttsLocale = if (languagePreference.startsWith("en", ignoreCase = true)) {
            java.util.Locale.ENGLISH
        } else {
            java.util.Locale.ITALIAN
        }
        var createdTts: android.speech.tts.TextToSpeech? = null
        createdTts = android.speech.tts.TextToSpeech(context.applicationContext) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                createdTts?.language = ttsLocale
                isTtsReady = true
            }
        }
        ttsEngine = createdTts

        onDispose {
            isTtsReady = false
            ttsEngine = null
            createdTts?.stop()
            createdTts?.shutdown()
        }
    }

    // Speak vocal instruction whenever the maneuver step updates and voice is enabled
    androidx.compose.runtime.LaunchedEffect(currentStep?.stepIndex, session.isVoiceEnabled, isTtsReady) {
        if (session.isVoiceEnabled && isTtsReady && currentStep != null) {
            val speechText = when {
                session.isArrived -> "Sei arrivato a destinazione: ${session.destinationName}. Verifica gli stalli disponibili."
                currentStep.isAntiZtlSafeManeuver -> "Attenzione varco ZTL. ${currentStep.voiceInstruction}"
                else -> currentStep.voiceInstruction
            }
            ttsEngine?.speak(speechText, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "NAV_STEP_${currentStep.stepIndex}")
        }
    }

    // Radarbot acoustic tone & spoken alert when approaching a speed camera
    val activeRadar = session.liveRadarWarning
    androidx.compose.runtime.LaunchedEffect(activeRadar?.camera?.id, activeRadar?.isOverSpeedLimit, session.isVoiceEnabled) {
        if (activeRadar != null) {
            var toneGen: android.media.ToneGenerator? = null
            try {
                toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 75)
                toneGen.startTone(
                    if (activeRadar.isOverSpeedLimit) android.media.ToneGenerator.TONE_PROP_BEEP2 else android.media.ToneGenerator.TONE_PROP_BEEP,
                    220
                )
                kotlinx.coroutines.delay(280L)
            } catch (_: Exception) {
                // Safe ignore in headless unit test environments
            } finally {
                try {
                    toneGen?.release()
                } catch (_: Exception) {
                }
            }
            if (session.isVoiceEnabled && isTtsReady) {
                val radarMsg = "Attenzione Radarbot: ${activeRadar.camera.type.label} a ${activeRadar.distanceMeters} metri, limite ${activeRadar.speedLimitKmh} chilometri orari."
                ttsEngine?.speak(radarMsg, android.speech.tts.TextToSpeech.QUEUE_ADD, null, "RADAR_${activeRadar.camera.id}")
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("smart_navigator_hud_root")
    ) {
        // TOP: Turn-by-Turn Maneuver Header Card
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1726)),
                border = BorderStroke(1.5.dp, if (currentStep?.isAntiZtlSafeManeuver == true) RomanGold else Color(0xFF2B3F59)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nav_maneuver_card")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Maneuver Icon Box
                        val stepAccentColor = when (currentStep?.maneuver) {
                            ManeuverType.ARRIVE_DESTINATION -> AvailGreen
                            ManeuverType.AVOID_ZTL_DETOUR -> RomanGold
                            ManeuverType.BOARD_TRAIN, ManeuverType.BOARD_BUS, ManeuverType.TRANSFER_TRANSIT -> Color(0xFF0284C7)
                            ManeuverType.BIKE_LANE -> AvailGreen
                            ManeuverType.WALK_CROSSWALK -> BrandNeonCyan
                            else -> TerracottaPrimary
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = stepAccentColor,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = getManeuverIcon(currentStep?.maneuver),
                                    contentDescription = currentStep?.maneuver?.label ?: "Manovra",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (session.isArrived) "ARRIVATO" else "${currentStep?.distanceMeters ?: 0} m",
                                    fontFamily = if (session.isArrived) SpaceGroteskFontFamily else JetBrainsMonoFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = DarkSurfaceContainerHigh,
                                    border = BorderStroke(1.dp, stepAccentColor.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "${session.travelMode.shortLabel} • ${session.dataSourceLabel}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (currentStep?.isAntiZtlSafeManeuver == true) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = RomanGold.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, RomanGold)
                                    ) {
                                        Text(
                                            text = "ANTI-VARCO ZTL",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RomanGold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = currentStep?.instruction ?: "Segui l'itinerario verso ${session.destinationName}",
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2
                            )
                        }

                        // Exit Navigation Button
                        IconButton(
                            onClick = onStopNavigation,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("nav_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Termina navigazione",
                                tint = TextSecondaryDark
                            )
                        }
                    }

                    // Active Transit Leg Card (Trains, Metro Rail, Buses & Trams)
                    val activeTransitLeg = currentStep?.transitLeg ?: session.transitLegs.firstOrNull()
                    if ((session.travelMode == NavigationTravelMode.TRAIN || session.travelMode == NavigationTravelMode.BUS) &&
                        activeTransitLeg != null
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0E293B),
                            border = BorderStroke(1.dp, BrandNeonCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nav_transit_leg_card")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = BrandNeonCyan
                                        ) {
                                            Text(
                                                text = activeTransitLeg.lineCode,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.Black,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${activeTransitLeg.vehicleCategory} → ${activeTransitLeg.headsign}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                    if (activeTransitLeg.departurePlatform.isNotBlank()) {
                                        Text(
                                            text = activeTransitLeg.departurePlatform,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = RomanGold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${activeTransitLeg.departureStop} (${activeTransitLeg.departureTimeText}) → ${activeTransitLeg.arrivalStop} (${activeTransitLeg.arrivalTimeText}) • ${activeTransitLeg.stopsCount} fermate" +
                                        if (activeTransitLeg.liveDelayMinutes > 0) " • +${activeTransitLeg.liveDelayMinutes}m ritardo" else " • In orario",
                                    fontSize = 10.sp,
                                    color = if (activeTransitLeg.liveDelayMinutes > 0) AvailAmber else Color(0xFFBAE6FD)
                                )
                            }
                        }
                    }

                    // Next Maneuver Preview Sub-Row
                    if (nextStep != null && !session.isArrived) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Poi:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondaryDark
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = getManeuverIcon(nextStep.maneuver),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${nextStep.streetName} (${nextStep.distanceMeters}m)",
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }

                    // Hazard / Safety Advice Note
                    currentStep?.roadHazardNote?.let { hazard ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (currentStep.isAntiZtlSafeManeuver) RomanGold else AvailAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = hazard,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (currentStep.isAntiZtlSafeManeuver) RomanGold else AvailAmber
                            )
                        }
                    }
                }
            }

            // LIVE RADARBOT SPEED CAMERA ALERT BANNER (when radar detected ahead)
            session.liveRadarWarning?.let { radar ->
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (radar.isOverSpeedLimit) Color(0xFF450A0A) else Color(0xFF172554)
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        if (radar.isOverSpeedLimit) AvailRed else Color(0xFF38BDF8)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nav_radar_warning_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(3.dp, Color.Red),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${radar.speedLimitKmh}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.Black
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "📸 RADARBOT • ${radar.distanceMeters}m",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (radar.isOverSpeedLimit) Color(0xFFFCA5A5) else Color(0xFF7DD3FC)
                            )
                            Text(
                                text = radar.camera.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = if (radar.isOverSpeedLimit) {
                                    "RALLENTA! Velocità ${session.currentSpeedKmh} / ${radar.speedLimitKmh} km/h"
                                } else {
                                    "${radar.camera.type.label} • Entro il limite"
                                },
                                fontSize = 10.sp,
                                color = if (radar.isOverSpeedLimit) Color(0xFFFECACA) else Color(0xFFE0F2FE)
                            )
                        }
                        IconButton(
                            onClick = { onConfirmRadar(radar.camera.id) },
                            modifier = Modifier.size(48.dp).testTag("nav_radar_confirm_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ThumbUp,
                                contentDescription = "Conferma autovelox",
                                tint = AvailGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDismissRadar(radar.camera.id) },
                            modifier = Modifier.size(48.dp).testTag("nav_radar_dismiss_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ThumbDown,
                                contentDescription = "Non più presente",
                                tint = TextSecondaryDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // LIVE WAZE COMMUNITY ROAD HAZARD ALERT
            if (activeWazeAlert != null && session.liveRadarWarning == null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.dp, Color(activeWazeAlert.type.badgeColorHex)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nav_waze_alert_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(activeWazeAlert.type.emoji, fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "WAZE LIVE • ${activeWazeAlert.type.labelIt}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "${activeWazeAlert.streetName} • ${activeWazeAlert.confirmationsCount} conferme",
                                fontSize = 10.sp,
                                color = Color.LightGray,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { onConfirmWazeAlert(activeWazeAlert.id) },
                            modifier = Modifier.size(48.dp).testTag("nav_waze_confirm_btn")
                        ) {
                            Icon(Icons.Default.ThumbUp, contentDescription = "Conferma segnalazione Waze", tint = AvailGreen, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { onDismissWazeAlert(activeWazeAlert.id) },
                            modifier = Modifier.size(48.dp).testTag("nav_waze_dismiss_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Rimuovi segnalazione Waze", tint = TextSecondaryDark, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // FLOATING TELEMETRY & WAZE-STYLE ROAD HAZARD PILLS (LEFT & RIGHT)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Speedometer & Mode Badge
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E293B),
                border = BorderStroke(
                    2.dp,
                    when (session.travelMode) {
                        NavigationTravelMode.DRIVE -> TerracottaPrimary
                        NavigationTravelMode.TRAIN, NavigationTravelMode.BUS -> BrandNeonCyan
                        NavigationTravelMode.BIKE -> AvailGreen
                        NavigationTravelMode.WALK -> RomanGold
                    }
                ),
                modifier = Modifier.size(52.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${session.currentSpeedKmh}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "km/h",
                        fontSize = 8.5.sp,
                        color = TextSecondaryDark
                    )
                }
            }

            // Speed Limit Sign (DRIVE) or Live Mode Info Badge (Bike/Transit/Walk)
            if (session.travelMode == NavigationTravelMode.DRIVE) {
                currentStep?.let { step ->
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(2.5.dp, Color.Red),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${step.roadSpeedLimitKmh}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.Black
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0F291E),
                    border = BorderStroke(1.dp, AvailGreen)
                ) {
                    Text(
                        text = session.travelMode.shortLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AvailGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // ZIGZAG ANTI-ZTL / ECO MODE PILL (RIGHT SIDE)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (session.travelMode == NavigationTravelMode.DRIVE) {
                // ZigZag Status Shield
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (session.avoidZtlEnabled) Color(0xFF0F382A) else Color(0xFF381515),
                    border = BorderStroke(1.dp, if (session.avoidZtlEnabled) AvailGreen else AvailRed),
                    modifier = Modifier
                        .clickable { onToggleAvoidZtl() }
                        .testTag("nav_toggle_ztl_shield")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (session.avoidZtlEnabled) Icons.Default.Shield else Icons.Default.Security,
                            contentDescription = "ZTL Mode",
                            tint = if (session.avoidZtlEnabled) AvailGreen else AvailRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = if (session.avoidZtlEnabled) "ZTL Evitata" else "ZTL Libera",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Anti-ZTL Attivo",
                                fontSize = 8.sp,
                                color = if (session.avoidZtlEnabled) AvailGreen else AvailRed
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0F382A),
                    border = BorderStroke(1.dp, AvailGreen),
                    modifier = Modifier.testTag("nav_toggle_ztl_shield")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (session.travelMode) {
                                NavigationTravelMode.TRAIN -> Icons.Default.DirectionsTransit
                                NavigationTravelMode.BUS -> Icons.Default.DirectionsBus
                                NavigationTravelMode.BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
                                else -> Icons.AutoMirrored.Filled.DirectionsWalk
                            },
                            contentDescription = "Modalità Eco Esente ZTL",
                            tint = AvailGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Esente ZTL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AvailGreen
                        )
                    }
                }
            }

            // Recenter Follow-Me GPS Button (Maps / Waze Style)
            if (!session.isFollowCameraEnabled) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0284C7),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { onRecenterFollowCamera() }
                        .testTag("nav_recenter_gps_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = "Ricentra mappa GPS",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Ricentra",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Voice Toggle Button
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E293B),
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onToggleVoice() }
                    .testTag("nav_voice_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (session.isVoiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Voce guida",
                        tint = if (session.isVoiceEnabled) RomanGold else TextSecondaryDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Quick advance / simulation button (for rapid testing)
            Surface(
                shape = CircleShape,
                color = TerracottaPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onAdvanceStep() }
                    .testTag("nav_advance_step_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = "Avanza simulazione",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // PROACTIVE COMMUNITY OPPORTUNITY BANNER: SPOT ABOUT TO BE FREED (OUR KILLER FEATURE!)
        AnimatedVisibility(
            visible = session.liveFreeSpotNearbyAlert != null && !session.isArrived,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 178.dp, start = 12.dp, end = 12.dp)
        ) {
            session.liveFreeSpotNearbyAlert?.let { freeSpot ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B3B2B)),
                    border = BorderStroke(1.5.dp, AvailGreen),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nav_free_spot_alert_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = AvailGreen.copy(alpha = 0.25f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.LocalParking,
                                            contentDescription = null,
                                            tint = AvailGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "🚨 POSTO IN LIBERAZIONE A ~180M!",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = AvailGreen
                                    )
                                    Text(
                                        text = "${freeSpot.streetName} (${freeSpot.microAreaName})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismissSpotAlert,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Ignora",
                                    tint = TextSecondaryDark
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onDivertToSpot(freeSpot) },
                                colors = ButtonDefaults.buttonColors(containerColor = AvailGreen),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("nav_divert_to_spot_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.AltRoute,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Devia qui subito",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }

                            OutlinedButton(
                                onClick = onDismissSpotAlert,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(
                                    text = "Continua",
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // ARRIVAL BANNER
        AnimatedVisibility(
            visible = session.isArrived,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 178.dp, start = 12.dp, end = 12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2D24)),
                border = BorderStroke(2.dp, AvailGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nav_arrived_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = AvailGreen,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "SEI ARRIVATO A DESTINAZIONE!",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = "${session.destinationName} • +25 Punti Community",
                        fontSize = 12.sp,
                        color = RomanGold,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRegisterParkedStay,
                            colors = ButtonDefaults.buttonColors(containerColor = RomanGold),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Ho parcheggiato qui",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        Button(
                            onClick = onStopNavigation,
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = "Termina",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // BOTTOM BAR: TRIP HUD (ROUTE PROGRESS, ETA, DISTANCE, CONTROLS)
        val routeProgress = if (session.isArrived) {
            1f
        } else if (session.totalDistanceMeters > 0) {
            ((session.totalDistanceMeters - session.remainingDistanceMeters).toFloat() / session.totalDistanceMeters.toFloat()).coerceIn(0.04f, 1f)
        } else {
            0.08f
        }
        Card(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, DarkOutlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .testTag("nav_bottom_hud")
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                LinearProgressIndicator(
                    progress = { routeProgress },
                    color = if (session.isArrived) AvailGreen else BrandNeonCyan,
                    trackColor = Color(0xFF1E293B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .testTag("nav_route_progress_bar")
                )
                Spacer(modifier = Modifier.height(6.dp))
                // Trip metrics: ETA, Remaining Dist, Arrival Time, Smart Parking Prob
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = session.formattedRemainingDuration,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AvailGreen
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = session.formattedRemainingDistance,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Text(
                            text = "Destinazione: ${session.destinationName}",
                            fontSize = 11.sp,
                            color = TextSecondaryDark,
                            maxLines = 1
                        )
                        session.fuelReport?.let { fuel ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ElectricCar,
                                    contentDescription = "Eco",
                                    tint = AvailGreen,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Eco-Route ~${fuel.fuelSavingsPercent}% risparmio • ${fuel.fuelConsumptionLiters}L",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AvailGreen
                                )
                            }
                        }
                    }

                    // Parking Probability Pill at Destination (DRIVE) or Eco Points / Transit Fare (Non-DRIVE)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DarkSurfaceContainerHigh,
                        border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (session.travelMode) {
                                    NavigationTravelMode.DRIVE -> Icons.Default.LocalParking
                                    NavigationTravelMode.TRAIN -> Icons.Default.DirectionsTransit
                                    NavigationTravelMode.BUS -> Icons.Default.DirectionsBus
                                    NavigationTravelMode.BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
                                    NavigationTravelMode.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
                                },
                                contentDescription = null,
                                tint = RomanGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Column {
                                Text(
                                    text = if (session.travelMode == NavigationTravelMode.DRIVE) {
                                        "${session.destinationParkingProbability}%"
                                    } else {
                                        session.ecoMetrics?.let { "${it.caloriesBurned} kcal" }
                                            ?: session.transitLegs.firstOrNull()?.fareEstimate
                                            ?: "ECO+"
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RomanGold
                                )
                                Text(
                                    text = if (session.travelMode == NavigationTravelMode.DRIVE) "Posto Libero" else session.travelMode.shortLabel,
                                    fontSize = 8.5.sp,
                                    color = TextSecondaryDark
                                )
                            }
                        }
                    }
                }

                // Multi-Modal Road / Bike / Walk Telemetry Bar
                if (session.travelMode == NavigationTravelMode.DRIVE && session.roadInfo != null) {
                    val road = session.roadInfo
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF182232),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nav_road_info_bar")
                    ) {
                        Text(
                            text = "${road.primaryRoadName} (${road.roadClass}) • Limite ${road.speedLimitKmh} km/h • " +
                                "${if (road.tollRequired) "Pedaggio" else "Senza pedaggi"} • ${road.ztlCamerasCount} varchi ZTL",
                            fontSize = 10.sp,
                            color = Color(0xFFCBD5E1),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                } else if ((session.travelMode == NavigationTravelMode.BIKE || session.travelMode == NavigationTravelMode.WALK) && session.ecoMetrics != null) {
                    val eco = session.ecoMetrics
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF0E2B20),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nav_bike_walk_metrics_bar")
                    ) {
                        val metricsText = if (session.travelMode == NavigationTravelMode.BIKE) {
                            "🚲 Ciclabile ${eco.bikeLaneCoveragePercent}% • Dislivello +${eco.elevationGainMeters}m (max ${eco.maxSlopePercent}%) • ${eco.caloriesBurned} kcal"
                        } else {
                            "🚶 ~${eco.estimatedSteps} passi • ${eco.caloriesBurned} kcal • ${eco.pathSafetyNote}"
                        }
                        Text(
                            text = metricsText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AvailGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Waze & Radarbot 1-Tap Live Reporting Strip
                if (onReportWazeOrRadarAlert != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WazeRoadAlertType.entries.forEach { alertType ->
                            OutlinedButton(
                                onClick = { onReportWazeOrRadarAlert(alertType) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(alertType.badgeColorHex).copy(alpha = 0.85f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("nav_quick_report_${alertType.name.lowercase()}")
                            ) {
                                Text(
                                    text = "${alertType.emoji} ${alertType.labelIt.substringBefore(" /")}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else if (onQuickReportHazard != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onQuickReportHazard(ParkingHazardType.TEMPORARY_CONSTRUCTION) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AvailAmber.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("nav_quick_hazard_construction")
                        ) {
                            Text("🚧 Cantiere", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AvailAmber, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onQuickReportHazard(ParkingHazardType.BLOCKED_ACCESS) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AvailRed.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("nav_quick_hazard_blocked")
                        ) {
                            Text("🚫 Blocco", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF8A80), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onQuickReportHazard(ParkingHazardType.ILLEGAL_PARKING_BLOCK) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("nav_quick_hazard_illegal")
                        ) {
                            Text("⚠️ Ostacolo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RomanGold, maxLines = 1)
                        }
                    }
                }

                // Clean Bottom Action Bar (In-App Navigator First)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Stop Navigation Button
                    Button(
                        onClick = onStopNavigation,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("nav_bottom_stop_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Esci",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    // Advance step / Primary in-app navigation control
                    Button(
                        onClick = onAdvanceStep,
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.75f)
                            .height(48.dp)
                            .testTag("nav_bottom_advance_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (session.isArrived) "Ricomincia" else "Prossima Svolta",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    // Compact optional Waze fallback pill
                    OutlinedButton(
                        onClick = {
                            NavigationHelper.openInWaze(
                                context = context,
                                latitude = session.destinationLocation.latitude,
                                longitude = session.destinationLocation.longitude,
                                destinationName = session.destinationName
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BrandNeonCyan.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("nav_bottom_waze_btn")
                    ) {
                        Text(
                            text = "Waze",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandNeonCyan
                        )
                    }
                }
            }
        }
    }
}

private fun getManeuverIcon(maneuver: ManeuverType?): ImageVector {
    return when (maneuver) {
        ManeuverType.DEPART -> Icons.Default.PlayArrow
        ManeuverType.CONTINUE_STRAIGHT -> Icons.Default.Straight
        ManeuverType.TURN_RIGHT -> Icons.Default.TurnRight
        ManeuverType.TURN_LEFT -> Icons.Default.TurnLeft
        ManeuverType.SLIGHT_RIGHT -> Icons.AutoMirrored.Filled.ArrowForward
        ManeuverType.SLIGHT_LEFT -> Icons.AutoMirrored.Filled.ArrowBack
        ManeuverType.ROUNDABOUT -> Icons.AutoMirrored.Filled.AltRoute
        ManeuverType.AVOID_ZTL_DETOUR -> Icons.Default.Shield
        ManeuverType.HIGHWAY_MERGE -> Icons.Default.NearMe
        ManeuverType.BIKE_LANE -> Icons.AutoMirrored.Filled.DirectionsBike
        ManeuverType.WALK_CROSSWALK -> Icons.AutoMirrored.Filled.DirectionsWalk
        ManeuverType.BOARD_TRAIN -> Icons.Default.DirectionsTransit
        ManeuverType.BOARD_BUS -> Icons.Default.DirectionsBus
        ManeuverType.TRANSFER_TRANSIT -> Icons.Default.Schedule
        ManeuverType.ALIGHT_TRANSIT -> Icons.AutoMirrored.Filled.DirectionsWalk
        ManeuverType.ARRIVE_DESTINATION -> Icons.Default.CheckCircle
        null -> Icons.Default.NearMe
    }
}
