package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TutorialCatalog
import com.example.ui.WelcomeBackState
import com.example.ui.theme.AmberAccent

@Composable
fun WelcomeBackDialog(
    state: WelcomeBackState,
    onResumeWhereLeftOff: () -> Unit,
    onRequestFreshHelp: () -> Unit,
    onRecoverStreak: (Boolean) -> Unit
) {
    val firstName = state.displayName.substringBefore(" ").ifBlank { "amigo" }
    AlertDialog(
        onDismissRequest = onResumeWhereLeftOff,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(12.dp).size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "¡Te echábamos de menos, $firstName!",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (state.isReinstallDetected) {
                        "Qué alegría tenerte de vuelta tras reinstalar Vitalia. Tu información respaldada sigue intacta (${state.savedMealsCount} comidas, ${state.savedRehabCount} sesiones de fisioterapia y ${state.savedBadgesCount} medallas)."
                    } else {
                        "Han pasado ${state.daysAway} día(s) desde tu última visita. Tu historial y metas están listos para que continúes."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (state.recoverableStreak > 0) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.5f)),
                        colors = CardDefaults.cardColors(containerColor = AmberAccent.copy(alpha = 0.12f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = AmberAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Racha de ${state.recoverableStreak} días lista para rescatar",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (state.freezeTokens > 0) {
                                    "Tienes ${state.freezeTokens} protector(es) de racha disponibles. Úsalo ahora o completa tu rescate hoy."
                                } else {
                                    "Activa tu misión de regreso hoy para recuperar tu racha anterior."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = { onRecoverStreak(state.freezeTokens > 0) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberAccent,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("welcome_recover_streak_button")
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Recuperar racha (${state.recoverableStreak} días)")
                            }
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onRequestFreshHelp,
                    modifier = Modifier.fillMaxWidth().testTag("welcome_fresh_help_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Quiero una nueva ayuda con Coach IA")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onResumeWhereLeftOff,
                modifier = Modifier.testTag("welcome_resume_button")
            ) {
                Text("Retomar donde me quedé")
            }
        }
    )
}

@Composable
fun InteractiveTutorialDialog(
    alreadyCompleted: Boolean,
    onDismiss: () -> Unit,
    onCompleteTutorial: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val steps = TutorialCatalog.steps
    val current = steps[stepIndex]

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp).size(26.dp)
                )
            }
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tutorial Vitalia (${current.number}/${steps.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                LinearProgressIndicator(
                    progress = { (stepIndex + 1).toFloat() / steps.size },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                )
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = current.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = current.tip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (stepIndex < steps.lastIndex) {
                Button(
                    onClick = { stepIndex += 1 },
                    modifier = Modifier.testTag("tutorial_next_button")
                ) {
                    Text("Siguiente")
                }
            } else {
                Button(
                    onClick = {
                        onCompleteTutorial()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("complete_tutorial_button")
                ) {
                    Text(if (alreadyCompleted) "Finalizar repaso" else "Desbloquear insignia y racha")
                }
            }
        },
        dismissButton = {
            if (stepIndex > 0) {
                TextButton(onClick = { stepIndex -= 1 }) {
                    Text("Atrás")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Cerrar")
                }
            }
        }
    )
}

@Composable
fun LinkGooglePromptDialog(
    message: String,
    isSigningIn: Boolean,
    onLinkGoogle: () -> Unit,
    onContinueWithoutAccount: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onContinueWithoutAccount,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(12.dp).size(26.dp)
                )
            }
        },
        title = { Text("Respalda tu actividad con Google") },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onLinkGoogle,
                enabled = !isSigningIn,
                modifier = Modifier.testTag("link_google_confirm_button")
            ) {
                Text(if (isSigningIn) "Conectando..." else "Vincular Google")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onContinueWithoutAccount,
                modifier = Modifier.testTag("continue_unlinked_button")
            ) {
                Text("Seguir sin vincular")
            }
        }
    )
}
