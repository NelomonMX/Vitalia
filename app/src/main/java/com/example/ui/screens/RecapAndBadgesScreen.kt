package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BadgeProgress
import com.example.data.BadgeTier
import com.example.data.UiState
import com.example.ui.VitaliaDashboardData
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ProteinViolet
import java.util.Locale

private enum class BadgeFilterOption(val label: String) {
    ALL("Todas"),
    UNLOCKED("Desbloqueadas"),
    IN_PROGRESS("En progreso")
}

@Composable
fun RecapAndBadgesScreen(
    data: VitaliaDashboardData,
    recapAiInsight: UiState<String>?,
    onSelectYear: (Int) -> Unit,
    onGenerateAiRecap: () -> Unit,
    onShareAnnualRecap: () -> Unit,
    onShareBadge: (BadgeProgress) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Recap Anual, 1 = Medallas
    var badgeFilter by remember { mutableStateOf(BadgeFilterOption.ALL) }

    val recap = data.annualRecap
    val badges = data.badgeProgressList
    val unlockedCount = remember(badges) { badges.count { it.isUnlocked } }

    val filteredBadges = remember(badges, badgeFilter) {
        when (badgeFilter) {
            BadgeFilterOption.ALL -> badges
            BadgeFilterOption.UNLOCKED -> badges.filter { it.isUnlocked }
            BadgeFilterOption.IN_PROGRESS -> badges.filter { !it.isUnlocked }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSection == 0,
                        onClick = { selectedSection = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("tab_annual_recap")
                    ) {
                        Text("Recap Anual")
                    }
                    SegmentedButton(
                        selected = selectedSection == 1,
                        onClick = { selectedSection = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("tab_medals")
                    ) {
                        Text("Medallas ($unlockedCount/${badges.size})")
                    }
                }
            }

            if (selectedSection == 0) {
                // Year selector
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recap.availableYears) { yr ->
                            FilterChip(
                                selected = yr == recap.year,
                                onClick = { onSelectYear(yr) },
                                label = { Text("Año $yr") }
                            )
                        }
                    }
                }

                // Hero Annual Recap Card
                item {
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                            MaterialTheme.colorScheme.surface,
                                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AmberAccent.copy(alpha = 0.2f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.WorkspacePremium,
                                                contentDescription = null,
                                                tint = AmberAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "RECAP ANUAL ${recap.year}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AmberAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${recap.activeDaysCount} días activos",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Text(
                                    text = recap.topHighlightTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Objetivo: ${data.profile.resolvedGoal().label} · Mejor racha de ${recap.longestStreakDays} días seguidos",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Button(
                                    onClick = onShareAnnualRecap,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("share_annual_recap_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Compartir Recap en Facebook, X, Instagram...")
                                }
                            }
                        }
                    }
                }

                // 2x2 Yearly Bento Stats
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RecapStatTile(
                                icon = Icons.Rounded.DirectionsWalk,
                                accent = MaterialTheme.colorScheme.primary,
                                title = "Pasos totales",
                                value = String.format(Locale.US, "%,d", recap.totalSteps),
                                subtitle = "${String.format(Locale.US, "%.1f", recap.estimatedKm)} km · ${recap.totalActiveCalories} kcal act.",
                                modifier = Modifier.weight(1f)
                            )
                            RecapStatTile(
                                icon = Icons.Rounded.Restaurant,
                                accent = MaterialTheme.colorScheme.secondary,
                                title = "Comidas sanas",
                                value = "${recap.totalMealsLogged}",
                                subtitle = "${recap.totalProteinG}g prot · ${recap.totalFiberG}g fibra",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RecapStatTile(
                                icon = Icons.Rounded.WaterDrop,
                                accent = MaterialTheme.colorScheme.tertiary,
                                title = "Hidratación",
                                value = "${String.format(Locale.US, "%.1f", recap.totalWaterLiters)} L",
                                subtitle = "${recap.aiRecipesCreated} recetas IA creadas",
                                modifier = Modifier.weight(1f)
                            )
                            RecapStatTile(
                                icon = Icons.Rounded.SelfImprovement,
                                accent = ProteinViolet,
                                title = "Fisioterapia",
                                value = "${recap.totalRehabSessions} ses.",
                                subtitle = if (recap.totalRehabSessions > 0) {
                                    "Alivio -${String.format(Locale.US, "%.1f", recap.averagePainReduction)}/10 · ${recap.topConditionRelieved}"
                                } else {
                                    "Aún sin sesiones este año"
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Gemini AI Annual Narrative Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Tu historia ${recap.year} con Vitalia IA",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            when (recapAiInsight) {
                                null -> {
                                    Text(
                                        text = "Genera una crónica personalizada con Coach IA destacando tus avances de nutrición, hidratación, pasos y fisioterapia de ${recap.year}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                is UiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Text("Redactando tu resumen anual...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is UiState.Error -> {
                                    Text(
                                        text = recapAiInsight.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                is UiState.Success -> {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    ) {
                                        Text(
                                            text = recapAiInsight.data,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }

                            FilledTonalButton(
                                onClick = onGenerateAiRecap,
                                enabled = recapAiInsight !is UiState.Loading,
                                modifier = Modifier.fillMaxWidth().testTag("generate_recap_ai_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (recapAiInsight is UiState.Success) "Regenerar resumen IA" else "Generar crónica IA de mi año"
                                )
                            }
                        }
                    }
                }
            } else {
                // Medals & Achievements Section
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Medallas, Logros e Insignias",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Has desbloqueado $unlockedCount de ${badges.size} insignias en tu perfil de Google.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = AmberAccent.copy(alpha = 0.2f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = AmberAccent,
                                    modifier = Modifier.padding(12.dp).size(28.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BadgeFilterOption.entries) { option ->
                            FilterChip(
                                selected = badgeFilter == option,
                                onClick = { badgeFilter = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }

                items(filteredBadges, key = { it.definition.id }) { badge ->
                    BadgeProgressCard(
                        badge = badge,
                        onShare = { onShareBadge(badge) }
                    )
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun RecapStatTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp).size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accent
            )
        }
    }
}

@Composable
private fun BadgeProgressCard(
    badge: BadgeProgress,
    onShare: () -> Unit
) {
    val def = badge.definition
    val tierColor = when (def.tier) {
        BadgeTier.BRONZE -> MaterialTheme.colorScheme.secondary
        BadgeTier.SILVER -> MaterialTheme.colorScheme.tertiary
        BadgeTier.GOLD -> AmberAccent
        BadgeTier.PLATINUM -> MaterialTheme.colorScheme.primary
    }
    val badgeIcon = when (def.category) {
        "Nutrición" -> Icons.Rounded.Restaurant
        "Hidratación" -> Icons.Rounded.WaterDrop
        "Actividad" -> Icons.Rounded.DirectionsWalk
        "Fisioterapia" -> Icons.Rounded.SelfImprovement
        "Coach IA" -> Icons.Rounded.AutoAwesome
        "Súper" -> Icons.Rounded.ShoppingCart
        else -> Icons.Rounded.MilitaryTech
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        border = if (badge.isUnlocked) BorderStroke(1.dp, tierColor.copy(alpha = 0.55f)) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (badge.isUnlocked) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (badge.isUnlocked) tierColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(2.dp, if (badge.isUnlocked) tierColor else MaterialTheme.colorScheme.outline)
                ) {
                    Icon(
                        imageVector = if (badge.isUnlocked) badgeIcon else Icons.Rounded.Lock,
                        contentDescription = def.title,
                        tint = if (badge.isUnlocked) tierColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp).size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tierColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = def.tier.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tierColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = def.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (badge.isUnlocked && badge.unlockedYear != null) {
                            Text(
                                text = "· ${badge.unlockedYear}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tierColor
                            )
                        }
                    }

                    Text(
                        text = def.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = def.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (badge.isUnlocked) "¡Logro completado!" else "Progreso actual",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (badge.isUnlocked) tierColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${badge.currentValue} / ${def.targetValue} ${def.unitLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                LinearProgressIndicator(
                    progress = { badge.progressFraction },
                    color = tierColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
            }

            if (badge.isUnlocked) {
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_badge_${def.id}")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir insignia en redes")
                }
            }
        }
    }
}
