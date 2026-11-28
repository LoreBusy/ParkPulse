package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.data.model.UserProfile
import com.example.data.model.VehicleEmissionClass
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary

@Composable
fun VehiclePermitDialog(
    userProfile: UserProfile,
    onSave: (plate: String, model: String, permit: VehiclePermitType, permitNumber: String, expiry: String, isActive: Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSaveExtended: ((plate: String, model: String, permit: VehiclePermitType, permitNumber: String, expiry: String, isActive: Boolean, fuelType: VehicleFuelType, emissionClass: VehicleEmissionClass) -> Unit)? = null
) {
    var plate by remember { mutableStateOf(userProfile.licensePlate) }
    var model by remember { mutableStateOf(userProfile.vehicleModel) }
    var selectedPermit by remember { mutableStateOf(userProfile.vehiclePermit) }
    var selectedFuelType by remember { mutableStateOf(userProfile.vehicleFuelType) }
    var selectedEmissionClass by remember { mutableStateOf(userProfile.vehicleEmissionClass) }
    var permitNumber by remember { mutableStateOf(userProfile.permitNumber) }
    var expiryDate by remember { mutableStateOf(userProfile.permitExpiryDate) }
    var isPermitActive by remember { mutableStateOf(userProfile.isPermitActive) }

    val isNight = LocalNightModeActive.current
    val dialogBg = if (isNight) Color(0xFF1E2228) else MaterialTheme.colorScheme.surface
    val cardBg = if (isNight) Color(0xFF14181E) else MaterialTheme.colorScheme.surfaceVariant
    val selectedCardBg = if (isNight) Color(0xFF2A313C) else MaterialTheme.colorScheme.secondaryContainer
    val statusCardBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surfaceVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = RomanGold,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Dati Veicolo, Emissioni & ZTL",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Configura targa, alimentazione e classe Euro per calcolare consumi Eco e verificare automaticamente l'accesso a ZTL e LEZ (Area B, ULEZ, Umweltzone).",
                    fontSize = 12.sp,
                    color = secondaryText
                )

                Spacer(modifier = Modifier.height(14.dp))

                // License Plate Input (universal EU plate format placeholder)
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase() },
                    label = { Text("Targa Veicolo (es. AB 123 CD)", fontSize = 12.sp) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Pin, contentDescription = null, tint = RomanGold)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RomanGold,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = primaryText,
                        unfocusedTextColor = primaryText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_vehicle_plate")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Modello Veicolo (es. Yaris Hybrid / Model 3)", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RomanGold,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = primaryText,
                        unfocusedTextColor = primaryText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_vehicle_model")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Alimentazione (Motore / Eco-Route):",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VehicleFuelType.entries.forEach { fuel ->
                        val selected = selectedFuelType == fuel
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedFuelType = fuel
                                if (fuel == VehicleFuelType.ELECTRIC) {
                                    selectedEmissionClass = VehicleEmissionClass.EURO_6_EV
                                }
                            },
                            label = { Text(fuel.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AvailGreen.copy(alpha = 0.25f),
                                selectedLabelColor = AvailGreen,
                                containerColor = cardBg,
                                labelColor = secondaryText
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("fuel_chip_${fuel.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Classe Ambientale (LEZ / ZTL):",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VehicleEmissionClass.entries.forEach { emission ->
                        val selected = selectedEmissionClass == emission
                        FilterChip(
                            selected = selected,
                            onClick = { selectedEmissionClass = emission },
                            label = { Text(emission.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cyanAccent.copy(alpha = 0.22f),
                                selectedLabelColor = cyanAccent,
                                containerColor = cardBg,
                                labelColor = secondaryText
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("emission_chip_${emission.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Permit Status Card
                Text(
                    text = "Tipologia Permesso ZTL / Mobilità:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )

                Spacer(modifier = Modifier.height(8.dp))

                VehiclePermitType.entries.forEach { permit ->
                    val isChecked = selectedPermit == permit
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isChecked) selectedCardBg else cardBg
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            if (isChecked) 1.5.dp else 0.8.dp,
                            if (isChecked) RomanGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { selectedPermit = permit }
                            .testTag("permit_choice_${permit.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isChecked,
                                onClick = { selectedPermit = permit },
                                colors = RadioButtonDefaults.colors(selectedColor = RomanGold)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = permit.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isChecked) RomanGold else primaryText
                                )
                                Text(
                                    text = permit.description,
                                    fontSize = 11.sp,
                                    color = secondaryText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (selectedPermit != VehiclePermitType.NONE) {
                    OutlinedTextField(
                        value = permitNumber,
                        onValueChange = { permitNumber = it },
                        label = { Text("Numero / Codice Permesso (es. ZTL-2026-98124)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RomanGold,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = primaryText,
                            unfocusedTextColor = primaryText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_permit_number")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = { expiryDate = it },
                        label = { Text("Data di Scadenza Permesso (es. 31/12/2026)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RomanGold,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = primaryText,
                            unfocusedTextColor = primaryText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_permit_expiry")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = statusCardBg)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Permesso Valido & Attivo",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText
                                )
                                Text(
                                    text = if (isPermitActive) "Riconosciuto dai varchi elettronici" else "Sospeso o scaduto",
                                    fontSize = 11.sp,
                                    color = if (isPermitActive) AvailGreen else Color(0xFFC62828)
                                )
                            }
                            Switch(
                                checked = isPermitActive,
                                onCheckedChange = { isPermitActive = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = RomanGold)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onSaveExtended != null) {
                        onSaveExtended(plate, model, selectedPermit, permitNumber, expiryDate, isPermitActive, selectedFuelType, selectedEmissionClass)
                    } else {
                        onSave(plate, model, selectedPermit, permitNumber, expiryDate, isPermitActive)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(48.dp).testTag("btn_save_vehicle_data")
            ) {
                Text("Salva Veicolo", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Annulla", color = Color.Gray)
            }
        }
    )
}
