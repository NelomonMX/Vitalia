package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLevel
import com.example.data.Gender
import com.example.data.HealthConnectAvailability
import com.example.data.HealthSyncSnapshot
import com.example.data.MetabolicCalculator
import com.example.data.NutritionGoal
import com.example.data.ThemeMode
import com.example.data.UserPreferencesState
import com.example.data.UserProfile

@Composable
fun ProfileSettingsScreen(
    profile: UserProfile,
    preferences: UserPreferencesState,
    healthSnapshot: HealthSyncSnapshot,
    hasNotificationPermission: Boolean,
    hasActivityPermission: Boolean,
    isGuestMode: Boolean,
    userEmail: String?,
    unlockedBadgesCount: Int,
    totalBadgesCount: Int,
    currentRecapYear: Int,
    onOpenRecapAndBadges: () -> Unit,
    onShareProgress: () -> Unit,
    onOpenTutorial: () -> Unit,
    onInviteFriends: () -> Unit,
    onLinkGoogleAccount: () -> Unit,
    onSaveProfile: (String, NutritionGoal, Int, Double, Double, Gender, ActivityLevel, Int) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestActivityPermission: () -> Unit,
    onRequestHealthConnectPermissions: () -> Unit,
    onOpenHealthConnectPlayStore: () -> Unit,
    onUpdateWaterReminder: (Boolean, Int) -> Unit,
    onUpdateWorkoutReminder: (Boolean, Int, Int) -> Unit,
    onTestWaterNotification: () -> Unit,
    onTestWorkoutNotification: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var goal by remember(profile.goalType) { mutableStateOf(profile.resolvedGoal()) }
    var ageText by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var weightText by remember(profile.weightKg) { mutableStateOf(profile.weightKg.toString()) }
    var heightText by remember(profile.heightCm) { mutableStateOf(profile.heightCm.toString()) }
    var gender by remember(profile.gender) { mutableStateOf(profile.resolvedGender()) }
    var activity by remember(profile.activityLevel) { mutableStateOf(profile.resolvedActivity()) }
    var stepsTargetText by remember(profile.stepsTarget) { mutableStateOf(profile.stepsTarget.toString()) }

    val previewTargets = remember(ageText, weightText, heightText, gender, activity, goal) {
        MetabolicCalculator.calculateTargets(
            age = ageText.toIntOrNull() ?: profile.age,
            weightKg = weightText.toDoubleOrNull() ?: profile.weightKg,
            heightCm = heightText.toDoubleOrNull() ?: profile.heightCm,
            gender = gender,
            activityLevel = activity,
            goal = goal
        )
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
                Text(
                    text = "Perfil y Configuración",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Connected Google Account Card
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
                                Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (isGuestMode) {
                                        "Modo sin vincular · Guarda tu actividad vinculando Google"
                                    } else {
                                        userEmail ?: "Cuenta de Google vinculada"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isGuestMode) {
                            Button(
                                onClick = onLinkGoogleAccount,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("profile_link_google_button")
                            ) {
                                Text("Vincular cuenta de Google para respaldar")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("switch_google_account_button")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Cambiar cuenta de Google")
                            }
                        }
                    }
                }
            }

            // Recap Anual, Medallas & Social Share Card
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
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Recap $currentRecapYear y Medallas", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "$unlockedBadgesCount de $totalBadgesCount insignias desbloqueadas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenRecapAndBadges,
                                modifier = Modifier.weight(1f).testTag("profile_open_recap_button")
                            ) {
                                Text("Ver logros y Recap")
                            }
                            FilledTonalButton(
                                onClick = onShareProgress,
                                modifier = Modifier.weight(1f).testTag("profile_share_progress_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compartir")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenTutorial,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Tutorial")
                            }
                            OutlinedButton(
                                onClick = onInviteFriends,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Invitar amigos")
                            }
                        }
                    }
                }
            }

            // Theme Card (Modo Oscuro Completo)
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
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Apariencia (Modo Oscuro Completo)", style = MaterialTheme.typography.titleMedium)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ThemeMode.entries) { mode ->
                                FilterChip(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                    }
                }
            }

            // Metabolic Calculator & Profile Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Calculadora Metabólica y Objetivo", style = MaterialTheme.typography.titleLarge)

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nombre") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Objetivo principal", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(NutritionGoal.entries) { item ->
                                FilterChip(
                                    selected = goal == item,
                                    onClick = { goal = item },
                                    label = { Text(item.shortLabel) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ageText,
                                onValueChange = { ageText = it.filter(Char::isDigit) },
                                label = { Text("Edad") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { weightText = it },
                                label = { Text("Peso (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { heightText = it },
                                label = { Text("Talla (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Sexo biológico", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Gender.entries.forEach { g ->
                                FilterChip(
                                    selected = gender == g,
                                    onClick = { gender = g },
                                    label = { Text(g.label) }
                                )
                            }
                        }

                        Text("Nivel de actividad", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ActivityLevel.entries) { lvl ->
                                FilterChip(
                                    selected = activity == lvl,
                                    onClick = { activity = lvl },
                                    label = { Text(lvl.label.substringBefore(" (")) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = stepsTargetText,
                            onValueChange = { stepsTargetText = it.filter(Char::isDigit) },
                            label = { Text("Meta de pasos diarios") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Cálculo adaptado: ${previewTargets.calories} kcal/día",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Proteína ${previewTargets.proteinG}g · Carbs ${previewTargets.carbsG}g · Grasas ${previewTargets.fatG}g · Agua ${previewTargets.waterMl} ml",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSaveProfile(
                                    name,
                                    goal,
                                    ageText.toIntOrNull() ?: profile.age,
                                    weightText.toDoubleOrNull() ?: profile.weightKg,
                                    heightText.toDoubleOrNull() ?: profile.heightCm,
                                    gender,
                                    activity,
                                    stepsTargetText.toIntOrNull() ?: profile.stepsTarget
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar y recalcular metas")
                        }
                    }
                }
            }

            // Smart Notifications Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Recordatorios Inteligentes", style = MaterialTheme.typography.titleLarge)
                        }

                        if (!hasNotificationPermission) {
                            FilledTonalButton(
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Permitir notificaciones de Vitalia")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ingesta de agua", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Cada ${preferences.waterIntervalHours}h según lo que te falte hoy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.waterReminderEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateWaterReminder(enabled, preferences.waterIntervalHours)
                                }
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(1, 2, 3, 4)) { hrs ->
                                FilterChip(
                                    selected = preferences.waterIntervalHours == hrs,
                                    onClick = { onUpdateWaterReminder(true, hrs) },
                                    label = { Text("Cada ${hrs}h") }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Entrenamiento y Fisioterapia", style = MaterialTheme.typography.titleMedium)
                                val hh = preferences.workoutHour.toString().padStart(2, '0')
                                val mm = preferences.workoutMinute.toString().padStart(2, '0')
                                Text(
                                    text = "Recordatorio diario a las $hh:$mm",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.workoutReminderEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateWorkoutReminder(enabled, preferences.workoutHour, preferences.workoutMinute)
                                }
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(8, 12, 18, 20)) { hr ->
                                FilterChip(
                                    selected = preferences.workoutHour == hr,
                                    onClick = { onUpdateWorkoutReminder(true, hr, 0) },
                                    label = { Text("${hr.toString().padStart(2, '0')}:00") }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTestWaterNotification,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Probar agua")
                            }
                            OutlinedButton(
                                onClick = onTestWorkoutNotification,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Probar entreno")
                            }
                        }
                    }
                }
            }

            // Health Connect / Google Fit Integration Card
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
                                Icons.Rounded.DirectionsWalk,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Google Fit / Health Connect", style = MaterialTheme.typography.titleLarge)
                        }
                        val statusText = when (healthSnapshot.availability) {
                            HealthConnectAvailability.AVAILABLE ->
                                if (healthSnapshot.permissionsGranted) "Conectado y sincronizando pasos y calorías activas."
                                else "Disponible en este dispositivo. Concede permisos para leer pasos."
                            HealthConnectAvailability.UPDATE_REQUIRED -> "Requiere actualizar Health Connect en Google Play."
                            HealthConnectAvailability.UNAVAILABLE -> "Health Connect no está instalado; usando sensor de pasos del teléfono / modo manual."
                            HealthConnectAvailability.UNSUPPORTED_OS -> "Versión de Android anterior a 8.0; usando sensor local."
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (healthSnapshot.availability) {
                                HealthConnectAvailability.AVAILABLE -> {
                                    Button(onClick = onRequestHealthConnectPermissions) {
                                        Text(if (healthSnapshot.permissionsGranted) "Gestionar permisos" else "Conectar Health Connect")
                                    }
                                }
                                HealthConnectAvailability.UPDATE_REQUIRED -> {
                                    Button(onClick = onOpenHealthConnectPlayStore) {
                                        Text("Actualizar Health Connect")
                                    }
                                }
                                else -> Unit
                            }
                            if (!hasActivityPermission) {
                                OutlinedButton(onClick = onRequestActivityPermission) {
                                    Text("Activar sensor de pasos")
                                }
                            }
                        }
                    }
                }
            }

            // Sign Out / Back to Start
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isGuestMode) "Volver a pantalla de inicio" else "Cerrar sesión de Google")
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
