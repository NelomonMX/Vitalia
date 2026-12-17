package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CoachInstructionBuilder
import com.example.data.CoachPersonaSettings
import com.example.data.CoachSupportStyle
import com.example.data.GlucoseLog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.CoachChatMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachScreen(
    profile: UserProfile,
    coachPersona: CoachPersonaSettings,
    todayWaterMl: Int,
    latestTodayGlucose: GlucoseLog?,
    messages: List<CoachChatMessage>,
    streamState: UiState<String>,
    onSendMessage: (String) -> Unit,
    onShareTodayProgress: () -> Unit,
    onSaveCoachConfig: (
        settings: CoachPersonaSettings,
        caloriesTarget: Int?,
        waterTargetMl: Int?,
        proteinTargetG: Int?,
        carbsTargetG: Int?,
        fatTargetG: Int?
    ) -> Unit,
    onResetChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    var showConfigSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val quickPrompts = remember {
        listOf(
            "¿Qué puedo cenar hoy según mis macros?",
            "Me salí un poco del plan, ¿cómo retomo?",
            "Snack rápido bajo en glucosa (5 min)",
            "Rutina suave para ciática o dolor lumbar"
        )
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_coach),
                            contentDescription = "Vitalia Coach IA",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vitalia Coach IA",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Estilo: ${coachPersona.style.label} · Gemini IA",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showConfigSheet = true },
                            modifier = Modifier.testTag("coach_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Personalizar instrucciones del Coach",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onResetChat,
                            enabled = streamState !is UiState.Loading,
                            modifier = Modifier.testTag("coach_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Nueva conversación",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        onClick = { showConfigSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coach_targets_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (coachPersona.includeDailyTargets) {
                                    "Metas activas: ${profile.dailyCalorieTarget} kcal · ${profile.waterTargetMl} ml agua · ${profile.proteinTargetG}g P / ${profile.carbsTargetG}g C / ${profile.fatTargetG}g G"
                                } else {
                                    "Coach en modo libre (toca para activar tus metas en las instrucciones)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Editar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickPrompts) { prompt ->
                    AssistChip(
                        onClick = { if (streamState !is UiState.Loading) onSendMessage(prompt) },
                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.isUser
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Card(
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = if (isUser) 20.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 20.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                }
                            ),
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            if (!isUser && msg.text.isEmpty() && streamState is UiState.Loading) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Pensando en tu plan...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isUser) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }

                if (streamState is UiState.Error) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = streamState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { if (streamState !is UiState.Loading) onShareTodayProgress() },
                        enabled = streamState !is UiState.Loading,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("coach_share_progress_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bloodtype,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Compartir mi progreso de hoy",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Text(
                        text = buildString {
                            append("${todayWaterMl}/${profile.waterTargetMl} ml")
                            if (latestTodayGlucose != null) {
                                append(" · ${latestTodayGlucose.valueMgDl} mg/dL")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Cuéntame cómo vas, qué hay en casa o cómo te sientes...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_input_field")
                )
                FilledIconButton(
                    onClick = {
                        val toSend = input.trim()
                        if (toSend.isNotEmpty() && streamState !is UiState.Loading) {
                            input = ""
                            onSendMessage(toSend)
                        }
                    },
                    enabled = input.isNotBlank() && streamState !is UiState.Loading,
                    modifier = Modifier.size(48.dp).testTag("coach_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar mensaje")
                }
            }
        }
    }

    if (showConfigSheet) {
        CoachSystemInstructionsSheet(
            profile = profile,
            initialSettings = coachPersona,
            onDismiss = { showConfigSheet = false },
            onSave = { updatedSettings, cal, water, prot, carbs, fat, shouldReset ->
                onSaveCoachConfig(updatedSettings, cal, water, prot, carbs, fat)
                if (shouldReset) {
                    onResetChat()
                }
                showConfigSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CoachSystemInstructionsSheet(
    profile: UserProfile,
    initialSettings: CoachPersonaSettings,
    onDismiss: () -> Unit,
    onSave: (
        settings: CoachPersonaSettings,
        caloriesTarget: Int?,
        waterTargetMl: Int?,
        proteinTargetG: Int?,
        carbsTargetG: Int?,
        fatTargetG: Int?,
        shouldResetChat: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedStyle by remember { mutableStateOf(initialSettings.style) }
    var includeTargets by remember { mutableStateOf(initialSettings.includeDailyTargets) }
    var objectivesText by remember { mutableStateOf(initialSettings.customObjectives) }
    var extraNotesText by remember { mutableStateOf(initialSettings.customExtraNotes) }

    var calInput by remember { mutableStateOf(profile.dailyCalorieTarget.toString()) }
    var waterInput by remember { mutableStateOf(profile.waterTargetMl.toString()) }
    var proteinInput by remember { mutableStateOf(profile.proteinTargetG.toString()) }
    var carbsInput by remember { mutableStateOf(profile.carbsTargetG.toString()) }
    var fatInput by remember { mutableStateOf(profile.fatTargetG.toString()) }
    var showPreview by remember { mutableStateOf(false) }

    val previewProfile = profile.copy(
        dailyCalorieTarget = calInput.toIntOrNull()?.coerceIn(800, 8000) ?: profile.dailyCalorieTarget,
        waterTargetMl = waterInput.toIntOrNull()?.coerceIn(500, 8000) ?: profile.waterTargetMl,
        proteinTargetG = proteinInput.toIntOrNull()?.coerceIn(20, 500) ?: profile.proteinTargetG,
        carbsTargetG = carbsInput.toIntOrNull()?.coerceIn(20, 800) ?: profile.carbsTargetG,
        fatTargetG = fatInput.toIntOrNull()?.coerceIn(15, 300) ?: profile.fatTargetG
    )
    val draftSettings = CoachPersonaSettings(
        style = selectedStyle,
        includeDailyTargets = includeTargets,
        customObjectives = objectivesText,
        customExtraNotes = extraNotesText
    )
    val previewPrompt = CoachInstructionBuilder.buildSystemInstruction(previewProfile, draftSettings)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Personaliza tu Coach IA",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Ajusta el estilo de apoyo, tus objetivos y tus metas base incluidas directamente en las instrucciones de Gemini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "1. Estilo de apoyo",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoachSupportStyle.entries.forEach { style ->
                    FilterChip(
                        selected = selectedStyle == style,
                        onClick = {
                            selectedStyle = style
                            if (style != CoachSupportStyle.CUSTOM) {
                                objectivesText = style.defaultObjectives
                            }
                        },
                        label = { Text(style.label) }
                    )
                }
            }
            Text(
                text = selectedStyle.shortDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "2. Incluir metas base en instrucciones",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "El Coach siempre recordará tus calorías, agua y macros.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = includeTargets,
                            onCheckedChange = { includeTargets = it }
                        )
                    }

                    AnimatedVisibility(visible = includeTargets) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = calInput,
                                    onValueChange = { if (it.length <= 4) calInput = it.filter(Char::isDigit) },
                                    label = { Text("Calorías (kcal)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = waterInput,
                                    onValueChange = { if (it.length <= 4) waterInput = it.filter(Char::isDigit) },
                                    label = { Text("Agua (ml)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = proteinInput,
                                    onValueChange = { if (it.length <= 3) proteinInput = it.filter(Char::isDigit) },
                                    label = { Text("Prot (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = carbsInput,
                                    onValueChange = { if (it.length <= 3) carbsInput = it.filter(Char::isDigit) },
                                    label = { Text("Carbs (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = fatInput,
                                    onValueChange = { if (it.length <= 3) fatInput = it.filter(Char::isDigit) },
                                    label = { Text("Grasas (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = objectivesText,
                onValueChange = {
                    objectivesText = it
                    selectedStyle = CoachSupportStyle.CUSTOM
                },
                label = { Text("3. Objetivos e instrucciones del Coach") },
                minLines = 4,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("coach_objectives_input")
            )

            OutlinedTextField(
                value = extraNotesText,
                onValueChange = { extraNotesText = it },
                label = { Text("Notas extras opcionales (alergias, horarios, sin lácteos...)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                onClick = { showPreview = !showPreview },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ver System Instructions completas",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (showPreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Mostrar u ocultar instrucciones completas"
                        )
                    }
                    AnimatedVisibility(visible = showPreview) {
                        Text(
                            text = previewPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        selectedStyle = CoachSupportStyle.EMPATHETIC
                        includeTargets = true
                        objectivesText = CoachSupportStyle.EMPATHETIC.defaultObjectives
                        extraNotesText = ""
                    }
                ) {
                    Text("Restablecer")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onSave(
                                draftSettings,
                                calInput.toIntOrNull(),
                                waterInput.toIntOrNull(),
                                proteinInput.toIntOrNull(),
                                carbsInput.toIntOrNull(),
                                fatInput.toIntOrNull(),
                                true
                            )
                        }
                    ) {
                        Text("Guardar y nuevo chat")
                    }
                    Button(
                        onClick = {
                            onSave(
                                draftSettings,
                                calInput.toIntOrNull(),
                                waterInput.toIntOrNull(),
                                proteinInput.toIntOrNull(),
                                carbsInput.toIntOrNull(),
                                fatInput.toIntOrNull(),
                                false
                            )
                        },
                        modifier = Modifier.testTag("save_coach_config_button")
                    ) {
                        Text("Guardar")
                    }
                }
            }
        }
    }
}
