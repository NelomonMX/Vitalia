package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CuratedCatalog
import com.example.data.PhysioProtocol
import com.example.data.RehabLog
import com.example.ui.components.VitaliaSearchBar
import com.example.ui.theme.AmberAccent
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysioScreen(
    rehabLogs: List<RehabLog>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCompleteSession: (PhysioProtocol, Int, Int, Int) -> Unit,
    onSharePhysioMilestone: (RehabLog?) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = remember {
        listOf("Todos") + CuratedCatalog.physioProtocols.map { it.conditionCategory }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var activeProtocol by remember { mutableStateOf<PhysioProtocol?>(null) }

    val filteredProtocols = remember(searchQuery, selectedCategory) {
        CuratedCatalog.physioProtocols.filter { protocol ->
            val matchCat = selectedCategory == "Todos" || protocol.conditionCategory == selectedCategory
            val matchSearch = searchQuery.isBlank() ||
                protocol.title.contains(searchQuery, ignoreCase = true) ||
                protocol.conditionCategory.contains(searchQuery, ignoreCase = true) ||
                protocol.targetArea.contains(searchQuery, ignoreCase = true) ||
                protocol.exercises.any { it.name.contains(searchQuery, ignoreCase = true) }
            matchCat && matchSearch
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(164.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_physio_rehab),
                            contentDescription = "Fisioterapia guiada Vitalia",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Fisioterapia y Rehabilitación",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Rutinas seguras para esguinces, ciática, rodilla y sobrecargas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                VitaliaSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Buscar esguince, ciática, lumbar, rodilla...",
                    modifier = Modifier.testTag("physio_search_bar")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            items(filteredProtocols, key = { it.id }) { protocol ->
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${protocol.conditionCategory} · ${protocol.durationMinutes} min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = protocol.phaseLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(protocol.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Zona: ${protocol.targetArea} · ${protocol.exercises.size} ejercicios guiados",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AmberAccent.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = AmberAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = protocol.safetyNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Button(
                            onClick = { activeProtocol = protocol },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Iniciar sesión guiada")
                        }
                    }
                }
            }

            if (rehabLogs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Historial de sesiones (${rehabLogs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        FilledTonalButton(
                            onClick = { onSharePhysioMilestone(rehabLogs.firstOrNull()) },
                            modifier = Modifier.testTag("share_physio_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Compartir")
                        }
                    }
                }
                items(rehabLogs.take(5), key = { it.id.ifBlank { it.protocolId + it.dateKey } }) { log ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.Healing,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(log.protocolTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${log.dateKey} · ${log.durationMinutes} min",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "Dolor ${log.painBefore}→${log.painAfter}/10",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    activeProtocol?.let { protocol ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var exerciseIndex by remember(protocol.id) { mutableIntStateOf(0) }
        val currentEx = protocol.exercises[exerciseIndex]
        var secondsLeft by remember(protocol.id, exerciseIndex) { mutableIntStateOf(currentEx.holdSeconds) }
        var isRunning by remember(protocol.id, exerciseIndex) { mutableStateOf(false) }
        var painBefore by remember(protocol.id) { mutableStateOf(5f) }
        var painAfter by remember(protocol.id) { mutableStateOf(3f) }

        LaunchedEffect(isRunning, exerciseIndex) {
            while (isRunning && secondsLeft > 0) {
                delay(1000L)
                secondsLeft -= 1
                if (secondsLeft == 0) {
                    isRunning = false
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { activeProtocol = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ejercicio ${exerciseIndex + 1} de ${protocol.exercises.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                LinearProgressIndicator(
                    progress = { (exerciseIndex + 1).toFloat() / protocol.exercises.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                )
                Text(currentEx.name, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = currentEx.setsAndReps,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(currentEx.instruction, style = MaterialTheme.typography.bodyLarge)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Respiración: ${currentEx.breathingTip}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // Timer Box
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Temporizador", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${secondsLeft}s",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { isRunning = !isRunning }) {
                                Icon(
                                    if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isRunning) "Pausa" else "Iniciar")
                            }
                            if (exerciseIndex < protocol.exercises.lastIndex) {
                                OutlinedButton(onClick = {
                                    isRunning = false
                                    exerciseIndex += 1
                                }) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text("Registro de dolor (0 sin dolor - 10 máximo)", style = MaterialTheme.typography.titleSmall)
                Text("Dolor al iniciar: ${painBefore.roundToInt()}/10", style = MaterialTheme.typography.bodySmall)
                Slider(value = painBefore, onValueChange = { painBefore = it }, valueRange = 0f..10f, steps = 9)

                Text("Dolor al finalizar: ${painAfter.roundToInt()}/10", style = MaterialTheme.typography.bodySmall)
                Slider(value = painAfter, onValueChange = { painAfter = it }, valueRange = 0f..10f, steps = 9)

                Button(
                    onClick = {
                        onCompleteSession(
                            protocol,
                            protocol.durationMinutes,
                            painBefore.roundToInt(),
                            painAfter.roundToInt()
                        )
                        activeProtocol = null
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Completar y guardar sesión")
                }
            }
        }
    }
}
