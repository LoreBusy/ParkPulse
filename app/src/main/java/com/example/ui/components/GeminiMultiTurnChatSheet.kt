package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.GeminiChatMessage
import com.example.data.model.GeminiChatModelType
import com.example.data.model.GeminiChatSender
import com.example.data.model.GroundingToolChoice
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeminiMultiTurnChatSheet(
    messages: List<GeminiChatMessage>,
    isLoading: Boolean,
    selectedModel: GeminiChatModelType,
    selectedGrounding: GroundingToolChoice,
    cityName: String,
    onSendMessage: (String) -> Unit,
    onSelectModel: (GeminiChatModelType) -> Unit,
    onSelectGrounding: (GroundingToolChoice) -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }

    // Scroll to bottom when new messages arrive
    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("gemini_multi_turn_chat_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 450.dp, max = 680.dp)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = RomanGold.copy(alpha = 0.18f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = RomanGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "ParkPulse AI Copilot",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = BrandNeonCyan.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "MULTI-TURN",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandNeonCyan,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = "Navigazione e sosta per $cityName • Memoria di conversazione",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.size(48.dp).testTag("btn_clear_chat_history")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Cancella cronologia chat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("btn_close_chat_sheet")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Chiudi",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Model Switcher Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Gemini 3.8 Flash
                FilterChip(
                    selected = selectedModel == GeminiChatModelType.GEMINI_3_8_FLASH,
                    onClick = { onSelectModel(GeminiChatModelType.GEMINI_3_8_FLASH) },
                    label = { Text("Gemini 3.8 Flash (Consigliato)", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(14.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TerracottaPrimary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("chat_model_chip_flash")
                )

                // Gemini 4 Argon
                FilterChip(
                    selected = selectedModel == GeminiChatModelType.GEMINI_4_ARGON,
                    onClick = { onSelectModel(GeminiChatModelType.GEMINI_4_ARGON) },
                    label = { Text("Gemini 4 Argon (Pensiero Complesso)", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Psychology, null, modifier = Modifier.size(14.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TerracottaPrimary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("chat_model_chip_argon")
                )

                // Gemini 3.1 Flash-Lite
                FilterChip(
                    selected = selectedModel == GeminiChatModelType.GEMINI_3_1_FLASH_LITE,
                    onClick = { onSelectModel(GeminiChatModelType.GEMINI_3_1_FLASH_LITE) },
                    label = { Text("Gemini 3.1 Flash-Lite (Super Rapido)", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Bolt, null, modifier = Modifier.size(14.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TerracottaPrimary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("chat_model_chip_lite")
                )
            }

            // High Thinking / Extended Reasoning Status Indicator for Gemini 4 Argon
            if (selectedModel == GeminiChatModelType.GEMINI_4_ARGON) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E2638),
                    border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("high_thinking_argon_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = RomanGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "High Thinking Attivo",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RomanGold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = RomanGold.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "ARGON EXTENDED REASONING",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RomanGold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Ragionamento avanzato per query complesse su ZTL, orari festivi e pianificazione sosta.",
                                fontSize = 10.sp,
                                color = Color.LightGray
                            )
                        }
                    }
                }
            }

            // Grounding Tools Selector Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Grounding:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilterChip(
                    selected = selectedGrounding == GroundingToolChoice.GOOGLE_MAPS || selectedGrounding == GroundingToolChoice.BOTH,
                    onClick = {
                        val next = when (selectedGrounding) {
                            GroundingToolChoice.BOTH -> GroundingToolChoice.GOOGLE_SEARCH
                            GroundingToolChoice.GOOGLE_MAPS -> GroundingToolChoice.NONE
                            GroundingToolChoice.GOOGLE_SEARCH -> GroundingToolChoice.BOTH
                            GroundingToolChoice.NONE -> GroundingToolChoice.GOOGLE_MAPS
                        }
                        onSelectGrounding(next)
                    },
                    label = { Text("Google Maps Tool", fontSize = 10.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Map, null, modifier = Modifier.size(13.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1E3A5F),
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("chip_grounding_maps")
                )

                FilterChip(
                    selected = selectedGrounding == GroundingToolChoice.GOOGLE_SEARCH || selectedGrounding == GroundingToolChoice.BOTH,
                    onClick = {
                        val next = when (selectedGrounding) {
                            GroundingToolChoice.BOTH -> GroundingToolChoice.GOOGLE_MAPS
                            GroundingToolChoice.GOOGLE_SEARCH -> GroundingToolChoice.NONE
                            GroundingToolChoice.GOOGLE_MAPS -> GroundingToolChoice.BOTH
                            GroundingToolChoice.NONE -> GroundingToolChoice.GOOGLE_SEARCH
                        }
                        onSelectGrounding(next)
                    },
                    label = { Text("Google Search Tool", fontSize = 10.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.TravelExplore, null, modifier = Modifier.size(13.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1B4332),
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("chip_grounding_search")
                )
            }

            // Quick Prompt Suggestions Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val suggestions = listOf(
                    "I varchi ZTL sono aperti adesso?",
                    "Dove trovo strisce bianche gratuite?",
                    "C'è allerta lavaggio strade stasera?",
                    "Tariffe orarie strisce blu e festivi",
                    "Cantieri locali e strade chiuse"
                )
                suggestions.forEach { prompt ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        onClick = { onSendMessage(prompt) },
                        modifier = Modifier.testTag("prompt_chip_${prompt.take(10).replace(" ", "_")}")
                    ) {
                        Text(
                            text = prompt,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Conversation Message Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("chat_messages_list"),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(msg)
                }

                if (isLoading) {
                    item {
                        ChatLoadingBubble(selectedModel)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Message Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            "Chiedi a ParkPulse AI (ZTL, sosta, multe, traffico)...",
                            fontSize = 13.sp
                        )
                    },
                    trailingIcon = {
                        if (inputText.isNotBlank()) {
                            IconButton(onClick = { inputText = "" }) {
                                Icon(Icons.Default.Clear, "Cancella testo", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerracottaPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_textfield"),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && !isLoading) {
                            val textToSend = inputText
                            inputText = ""
                            onSendMessage(textToSend)
                        }
                    },
                    enabled = inputText.isNotBlank() && !isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (inputText.isNotBlank() && !isLoading) TerracottaPrimary else Color.Gray.copy(alpha = 0.3f),
                            CircleShape
                        )
                        .testTag("btn_send_gemini_chat")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Invia messaggio",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(msg: GeminiChatMessage) {
    val isUser = msg.sender == GeminiChatSender.USER
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val formattedTime = remember(msg.timestamp) { timeFormatter.format(Date(msg.timestamp)) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isUser) {
            Surface(
                shape = CircleShape,
                color = RomanGold.copy(alpha = 0.2f),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = RomanGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 2.dp,
                bottomEnd = if (isUser) 2.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) TerracottaPrimary else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .testTag("chat_bubble_${msg.id}")
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg.modelUsed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = RomanGold
                        )
                        if (msg.isMapsGrounded || msg.isSearchGrounded) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = BrandNeonCyan.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (msg.isMapsGrounded && msg.isSearchGrounded) "MAPS + SEARCH" else if (msg.isMapsGrounded) "MAPS" else "SEARCH",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandNeonCyan,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = msg.text,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )

                // Grounding Citations
                if (msg.groundingSources.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Fonti di Grounding:",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandNeonCyan
                        )
                        msg.groundingSources.take(2).forEach { source ->
                            Text(
                                text = "• $source",
                                fontSize = 9.sp,
                                color = Color.LightGray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedTime,
                    fontSize = 9.sp,
                    color = if (isUser) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = CircleShape,
                color = TerracottaPrimary.copy(alpha = 0.3f),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatLoadingBubble(selectedModel: GeminiChatModelType) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        Surface(
            shape = CircleShape,
            color = RomanGold.copy(alpha = 0.2f),
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = RomanGold,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.testTag("selected_chat_loading_indicator")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = RomanGold
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${selectedModel.displayName} sta consultando Maps & Search...",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
