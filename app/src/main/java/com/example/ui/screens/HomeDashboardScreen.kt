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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HealthConnectAvailability
import com.example.data.HealthSyncSnapshot
import com.example.data.MealSlot
import com.example.ui.VitaliaDashboardData
import com.example.ui.components.CalorieArcRing
import com.example.ui.components.MacroBadge
import com.example.ui.components.MacroProgressRow
import com.example.ui.components.VitaliaSearchBar
import com.example.ui.components.WeeklyCaloriesBarChart
import com.example.ui.components.WeeklyStepsTrendChart
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ProteinViolet

@Composable
fun HomeDashboardScreen(
    data: VitaliaDashboardData,
    healthSnapshot: HealthSyncSnapshot,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenSearchRecipes: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenPhysio: () -> Unit,
    onOpenRecapAndBadges: () -> Unit,
    onShareDailyProgress: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRecoverStreak: () -> Unit,
    onShareStreak: () -> Unit,
    onInviteFriendsShare: () -> Unit,
    onInviteFromContacts: () -> Unit,
    onRequestLinkGoogle: () -> Unit,
    onAdjustWater: (Int) -> Unit,
    onAddManualMeal: (String, MealSlot, Int, Int, Int, Int) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onSyncHealthConnect: () -> Unit,
    onRequestHealthPermissions: () -> Unit,
    onUpdateManualSteps: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddMealDialog by remember { mutableStateOf(false) }
    var showStepsDialog by remember { mutableStateOf(false) }

    val profile = data.profile
    val goal = profile.resolvedGoal()
    val filteredTodayMeals = remember(data.todayMeals, searchQuery) {
        if (searchQuery.isBlank()) data.todayMeals
        else data.todayMeals.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.glycemicTag.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_nutrition),
                            contentDescription = "Plan nutricional Vitalia",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = goal.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Hola, ${profile.displayName.substringBefore(" ")}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Meta diaria: ${profile.dailyCalorieTarget} kcal · ${profile.waterTargetMl} ml agua",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Guest / Unlinked account banner
            if (data.isGuestMode) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Modo sin cuenta vinculada",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Vincula Google si quieres conservar tu historial tras desinstalar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = onRequestLinkGoogle,
                                modifier = Modifier.testTag("banner_link_google_button")
                            ) {
                                Text("Vincular")
                            }
                        }
                    }
                }
            }

            // Duolingo-style Streak Card
            item {
                val streak = data.streakStatus
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (streak.isActiveToday) AmberAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Racha diaria",
                                        tint = if (streak.isActiveToday) AmberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp).size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${streak.currentStreak} días de racha",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Récord: ${streak.longestStreak} días · ${streak.freezeTokens} protectores",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = onShareStreak,
                                modifier = Modifier.testTag("share_streak_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Compartir racha en redes",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Weekly 7-day flame dots
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            data.weeklyProgress.forEach { day ->
                                val active = day.calories > 0 || day.waterMl > 0 || day.steps > 0 || day.rehabSessions > 0
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) AmberAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = if (active) AmberAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                            modifier = Modifier.padding(6.dp).size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = day.dayShortLabel.take(2),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (streak.canRecoverStreak) {
                            Button(
                                onClick = onRecoverStreak,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("dashboard_recover_streak_button")
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Recuperar mi racha anterior (${streak.recoverableStreakDays} días)")
                            }
                        }
                    }
                }
            }

            item {
                VitaliaSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Buscar comidas, recetas o fisioterapia...",
                    modifier = Modifier.testTag("dashboard_search_bar")
                )
                if (searchQuery.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(onClick = onOpenSearchRecipes) {
                            Text("Ver recetas para \"$searchQuery\"")
                        }
                        OutlinedButton(onClick = onOpenPhysio) {
                            Text("Buscar en fisio")
                        }
                    }
                }
            }

            // Calorie & Macros Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Calorías y Macronutrientes",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FilledTonalButton(
                                onClick = { showAddMealDialog = true },
                                modifier = Modifier.testTag("add_manual_meal_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Comida")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            CalorieArcRing(
                                consumed = data.todayCalories,
                                target = profile.dailyCalorieTarget,
                                ringSize = 124.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MacroProgressRow(
                                    label = "Proteína",
                                    currentG = data.todayProteinG,
                                    targetG = profile.proteinTargetG,
                                    accentColor = ProteinViolet
                                )
                                MacroProgressRow(
                                    label = if (goal.name == "DIABETES") "Carbs (control)" else "Carbohidratos",
                                    currentG = data.todayCarbsG,
                                    targetG = profile.carbsTargetG,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                                MacroProgressRow(
                                    label = "Grasas",
                                    currentG = data.todayFatG,
                                    targetG = profile.fatTargetG,
                                    accentColor = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val remaining = (profile.dailyCalorieTarget - data.todayCalories).coerceAtLeast(0)
                            MacroBadge("Restantes", "$remaining kcal", MaterialTheme.colorScheme.primary)
                            MacroBadge("Fibra hoy", "${data.todayFiberG} g", AmberAccent)
                        }
                    }
                }
            }

            // Hydration & Google Fit / Steps Row
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(8.dp).size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Hidratación Diaria",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${data.todayWaterMl} / ${profile.waterTargetMl} ml",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            Text(
                                text = "${((data.todayWaterMl.toFloat() / profile.waterTargetMl.coerceAtLeast(1)) * 100).toInt().coerceAtMost(100)}%",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        LinearProgressIndicator(
                            progress = {
                                (data.todayWaterMl.toFloat() / profile.waterTargetMl.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                            color = MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onAdjustWater(250) },
                                modifier = Modifier.weight(1f).testTag("add_water_250")
                            ) {
                                Text("+250 ml")
                            }
                            FilledTonalButton(
                                onClick = { onAdjustWater(500) },
                                modifier = Modifier.weight(1f).testTag("add_water_500")
                            ) {
                                Text("+500 ml")
                            }
                            OutlinedButton(
                                onClick = { onAdjustWater(-250) },
                                modifier = Modifier.weight(0.8f)
                            ) {
                                Text("-250")
                            }
                        }
                    }
                }
            }

            // Google Fit / Health Connect Steps Sync Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsWalk,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(8.dp).size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Actividad · Google Fit / Health Connect",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = healthSnapshot.sourceLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showStepsDialog = true },
                                modifier = Modifier.testTag("edit_steps_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar pasos")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "${data.todaySteps}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "de ${profile.stepsTarget} pasos",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${data.todayActiveCalories}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Text(
                                        text = "kcal activas",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (healthSnapshot.availability == HealthConnectAvailability.AVAILABLE && !healthSnapshot.permissionsGranted) {
                                Button(
                                    onClick = onRequestHealthPermissions,
                                    modifier = Modifier.weight(1f).testTag("connect_health_button")
                                ) {
                                    Text("Conectar Health Connect")
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = onSyncHealthConnect,
                                    modifier = Modifier.weight(1f).testTag("sync_health_button")
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sincronizar")
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenCoach,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Coach IA")
                            }
                        }
                    }
                }
            }

            // Quick shortcut to Physio
            item {
                Surface(
                    onClick = onOpenPhysio,
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Fisioterapia y Alivio del Dolor",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${data.rehabLogs.size} sesiones registradas · Esguinces, ciática, rodilla",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Abrir",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Weekly Progress Charts
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text(
                            text = "Progreso Semanal (7 días)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        WeeklyCaloriesBarChart(
                            days = data.weeklyProgress,
                            calorieTarget = profile.dailyCalorieTarget
                        )
                        WeeklyStepsTrendChart(
                            days = data.weeklyProgress,
                            stepsTarget = profile.stepsTarget
                        )
                    }
                }
            }

            // Recap Anual, Medallas & Social Share Card
            item {
                val unlockedBadges = remember(data.badgeProgressList) {
                    data.badgeProgressList.count { it.isUnlocked }
                }
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AmberAccent.copy(alpha = 0.18f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = AmberAccent,
                                        modifier = Modifier.padding(9.dp).size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Recap ${data.annualRecap.year} y Medallas",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$unlockedBadges de ${data.badgeProgressList.size} medallas desbloqueadas",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenRecapAndBadges,
                                modifier = Modifier.weight(1f).testTag("dashboard_open_recap_button")
                            ) {
                                Text("Ver Recap y Logros")
                            }
                            OutlinedButton(
                                onClick = onShareDailyProgress,
                                modifier = Modifier.weight(1f).testTag("share_daily_progress_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compartir")
                            }
                        }
                    }
                }
            }

            // Tutorial + Invite Friends & Contacts Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (profile.tutorialCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (profile.tutorialCompleted) "Tutorial completado" else "Tutorial: Desbloquea insignia y racha",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (profile.tutorialCompleted) "Repasa la guía cuando quieras." else "4 pasos rápidos para activar Explorador Vitalia.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onOpenTutorial,
                                modifier = Modifier.testTag("open_tutorial_button")
                            ) {
                                Text(if (profile.tutorialCompleted) "Repasar" else "Iniciar")
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Invitar amigos y contactos (${profile.invitesSentCount})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Comparte Vitalia y desbloquea la insignia Embajador Saludable.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onInviteFromContacts,
                                modifier = Modifier.weight(1f).testTag("invite_contacts_button")
                            ) {
                                Icon(Icons.Rounded.Contacts, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Contactos")
                            }
                            OutlinedButton(
                                onClick = onInviteFriendsShare,
                                modifier = Modifier.weight(1f).testTag("invite_friends_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Invitar redes")
                            }
                        }
                    }
                }
            }

            // Today's Meals
            item {
                Text(
                    text = "Comidas de hoy (${filteredTodayMeals.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (filteredTodayMeals.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Restaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Aún no registras comidas hoy. Toca '+ Comida' o elige una receta en Nutrición.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredTodayMeals, key = { it.id.ifBlank { it.name + it.mealSlot } }) { meal ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${MealSlot.fromRaw(meal.mealSlot).label} · ${meal.glycemicTag}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = meal.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${meal.calories} kcal · P ${meal.proteinG}g · C ${meal.carbsG}g · G ${meal.fatG}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (meal.id.isNotBlank()) {
                                IconButton(onClick = { onDeleteMeal(meal.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar comida",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showAddMealDialog) {
        AddManualMealDialog(
            onDismiss = { showAddMealDialog = false },
            onSave = { name, slot, kcal, p, c, f ->
                onAddManualMeal(name, slot, kcal, p, c, f)
                showAddMealDialog = false
            }
        )
    }

    if (showStepsDialog) {
        EditStepsDialog(
            currentSteps = data.todaySteps,
            onDismiss = { showStepsDialog = false },
            onSave = { steps ->
                onUpdateManualSteps(steps)
                showStepsDialog = false
            }
        )
    }
}

@Composable
private fun AddManualMealDialog(
    onDismiss: () -> Unit,
    onSave: (String, MealSlot, Int, Int, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var slot by remember { mutableStateOf(MealSlot.ALMUERZO) }
    var calories by remember { mutableStateOf("420") }
    var protein by remember { mutableStateOf("28") }
    var carbs by remember { mutableStateOf("35") }
    var fat by remember { mutableStateOf("14") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar comida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del plato") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealSlot.entries.forEach { item ->
                        FilterChip(
                            selected = slot == item,
                            onClick = { slot = item },
                            label = { Text(item.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter(Char::isDigit) },
                        label = { Text("Kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter(Char::isDigit) },
                        label = { Text("Prot (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it.filter(Char::isDigit) },
                        label = { Text("Carbs (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter(Char::isDigit) },
                        label = { Text("Grasa (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.ifBlank { "Comida rápida" },
                        slot,
                        calories.toIntOrNull() ?: 350,
                        protein.toIntOrNull() ?: 20,
                        carbs.toIntOrNull() ?: 30,
                        fat.toIntOrNull() ?: 12
                    )
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EditStepsDialog(
    currentSteps: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var stepsText by remember { mutableStateOf(currentSteps.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Actualizar pasos de hoy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Si aún no vinculas Health Connect en este dispositivo, registra tus pasos diarios manualmente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it.filter(Char::isDigit) },
                    label = { Text("Pasos totales") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(stepsText.toIntOrNull() ?: currentSteps) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
