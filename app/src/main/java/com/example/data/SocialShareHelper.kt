package com.example.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.example.ui.VitaliaDashboardData
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object SocialShareHelper {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350
    private const val TAG = "SocialShareHelper"

    fun shareAnnualRecapCard(
        context: Context,
        userName: String,
        goal: NutritionGoal,
        recap: AnnualRecapSummary
    ): Boolean {
        val bitmap = renderCardBitmap { canvas ->
            drawHeader(
                canvas = canvas,
                eyebrow = "RECAP ANUAL ${recap.year}",
                title = userName.substringBefore(" ").ifBlank { "Atleta Vitalia" },
                subtitle = "${goal.label} · ${recap.topHighlightTitle}"
            )

            // Metric Grid (2x2)
            drawMetricBox(
                canvas, 72f, 380f, 522f, 620f,
                label = "PASOS ACUMULADOS",
                value = String.format(Locale.US, "%,d", recap.totalSteps),
                detail = "${String.format(Locale.US, "%.1f", recap.estimatedKm)} km recorridos",
                accentColor = 0xFF1ED6A0.toInt()
            )
            drawMetricBox(
                canvas, 558f, 380f, 1008f, 620f,
                label = "COMIDAS SALUDABLES",
                value = "${recap.totalMealsLogged}",
                detail = "${recap.totalProteinG}g prot · ${recap.totalFiberG}g fibra",
                accentColor = 0xFFFF8A50.toInt()
            )
            drawMetricBox(
                canvas, 72f, 650f, 522f, 890f,
                label = "HIDRATACIÓN",
                value = "${String.format(Locale.US, "%.1f", recap.totalWaterLiters)} L",
                detail = "${recap.activeDaysCount} días activos registrados",
                accentColor = 0xFF38BDF8.toInt()
            )
            drawMetricBox(
                canvas, 558f, 650f, 1008f, 890f,
                label = "FISIOTERAPIA",
                value = "${recap.totalRehabSessions} ses.",
                detail = if (recap.totalRehabSessions > 0) {
                    "Alivio prom. -${String.format(Locale.US, "%.1f", recap.averagePainReduction)}/10"
                } else {
                    "Prevención y movilidad"
                },
                accentColor = 0xFFA78BFA.toInt()
            )

            // Highlight Footer Banner
            drawMetricBox(
                canvas, 72f, 925f, 1008f, 1140f,
                label = "LOGROS Y CONSTANCIA",
                value = "${recap.unlockedBadgesCount} medallas · Racha máx ${recap.longestStreakDays} días",
                detail = "${recap.aiRecipesCreated} recetas creadas con Vitalia IA",
                accentColor = 0xFFF4B860.toInt()
            )

            drawFooter(canvas, "Generado con Vitalia · Tu salud diaria, paso a paso")
        }

        val shareText = buildString {
            append("Mi Recap Anual ${recap.year} en Vitalia:\n")
            append("- ${String.format(Locale.US, "%,d", recap.totalSteps)} pasos (${String.format(Locale.US, "%.1f", recap.estimatedKm)} km)\n")
            append("- ${recap.totalMealsLogged} comidas equilibradas (${recap.totalProteinG}g proteína)\n")
            append("- ${String.format(Locale.US, "%.1f", recap.totalWaterLiters)} L de agua\n")
            append("- ${recap.totalRehabSessions} sesiones de fisioterapia\n")
            append("- ${recap.unlockedBadgesCount} medallas desbloqueadas\n")
            append("#Vitalia #Salud #Nutrición #Fisioterapia")
        }

        return launchImageShareChooser(
            context = context,
            bitmap = bitmap,
            fileName = "vitalia_recap_${recap.year}.png",
            chooserTitle = "Compartir Recap ${recap.year} en redes sociales",
            text = shareText
        )
    }

    fun shareBadgeCard(
        context: Context,
        userName: String,
        badge: BadgeProgress
    ): Boolean {
        val tierColor = when (badge.definition.tier) {
            BadgeTier.BRONZE -> 0xFFE09F67.toInt()
            BadgeTier.SILVER -> 0xFFCBD5E1.toInt()
            BadgeTier.GOLD -> 0xFFF4B860.toInt()
            BadgeTier.PLATINUM -> 0xFF1ED6A0.toInt()
        }

        val bitmap = renderCardBitmap { canvas ->
            drawHeader(
                canvas = canvas,
                eyebrow = "MEDALLA DESBLOQUEADA · ${badge.definition.tier.label.uppercase()}",
                title = badge.definition.title,
                subtitle = "Logro obtenido por ${userName.substringBefore(" ").ifBlank { "Usuario Vitalia" }}"
            )

            // Center emblem circle
            val cx = CARD_WIDTH / 2f
            val cy = 640f
            val outerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = (tierColor and 0x00FFFFFF) or 0x26000000
            }
            canvas.drawCircle(cx, cy, 220f, outerGlow)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 14f
                color = tierColor
            }
            canvas.drawCircle(cx, cy, 170f, ringPaint)

            val innerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF18222B.toInt()
            }
            canvas.drawCircle(cx, cy, 155f, innerFill)

            val tierPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tierColor
                textSize = 42f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(badge.definition.tier.label.uppercase(), cx, cy - 10f, tierPaint)

            val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 34f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(badge.definition.category, cx, cy + 46f, catPaint)

            drawMetricBox(
                canvas, 72f, 920f, 1008f, 1140f,
                label = "META CUMPLIDA (${badge.unlockedYear ?: java.time.LocalDate.now().year})",
                value = "${badge.currentValue} / ${badge.definition.targetValue} ${badge.definition.unitLabel}",
                detail = badge.definition.description,
                accentColor = tierColor
            )

            drawFooter(canvas, "Vitalia · Colección de Medallas y Logros")
        }

        val shareText = "¡Desbloqueé la medalla \"${badge.definition.title}\" (${badge.definition.tier.label}) en Vitalia! ${badge.definition.description} #Vitalia #Logros #Bienestar"
        return launchImageShareChooser(
            context = context,
            bitmap = bitmap,
            fileName = "vitalia_medalla_${badge.definition.id}.png",
            chooserTitle = "Compartir medalla en redes sociales",
            text = shareText
        )
    }

    fun shareDailyProgressCard(
        context: Context,
        data: VitaliaDashboardData
    ): Boolean {
        val profile = data.profile
        val bitmap = renderCardBitmap { canvas ->
            drawHeader(
                canvas = canvas,
                eyebrow = "MI PROGRESO HOY EN VITALIA",
                title = profile.displayName.substringBefore(" ").ifBlank { "Usuario Vitalia" },
                subtitle = profile.resolvedGoal().label
            )

            drawMetricBox(
                canvas, 72f, 380f, 522f, 640f,
                label = "CALORÍAS DE HOY",
                value = "${data.todayCalories} kcal",
                detail = "Meta: ${profile.dailyCalorieTarget} kcal · P ${data.todayProteinG}g",
                accentColor = 0xFFFF8A50.toInt()
            )
            drawMetricBox(
                canvas, 558f, 380f, 1008f, 640f,
                label = "PASOS DIARIOS",
                value = String.format(Locale.US, "%,d", data.todaySteps),
                detail = "Meta: ${profile.stepsTarget} pasos",
                accentColor = 0xFF1ED6A0.toInt()
            )
            drawMetricBox(
                canvas, 72f, 680f, 522f, 940f,
                label = "HIDRATACIÓN",
                value = "${data.todayWaterMl} ml",
                detail = "Objetivo: ${profile.waterTargetMl} ml",
                accentColor = 0xFF38BDF8.toInt()
            )
            drawMetricBox(
                canvas, 558f, 680f, 1008f, 940f,
                label = "MEDALLAS Y FISIO",
                value = "${data.badgeProgressList.count { it.isUnlocked }} logros",
                detail = "${data.rehabLogs.size} sesiones de rehabilitación",
                accentColor = 0xFFF4B860.toInt()
            )

            drawFooter(canvas, "Vitalia · Nutrición, Fisioterapia y Coach IA")
        }

        val unlockedCount = data.badgeProgressList.count { it.isUnlocked }
        val shareText = "Mi avance de hoy en Vitalia (${profile.resolvedGoal().shortLabel}): ${data.todayCalories}/${profile.dailyCalorieTarget} kcal, ${data.todaySteps} pasos, ${data.todayWaterMl} ml de agua y $unlockedCount medallas desbloqueadas. #Vitalia #VidaSaludable"
        return launchImageShareChooser(
            context = context,
            bitmap = bitmap,
            fileName = "vitalia_progreso_hoy.png",
            chooserTitle = "Compartir progreso en redes sociales",
            text = shareText
        )
    }

    fun sharePhysioMilestoneCard(
        context: Context,
        userName: String,
        totalSessions: Int,
        latestLog: RehabLog?
    ): Boolean {
        val bitmap = renderCardBitmap { canvas ->
            drawHeader(
                canvas = canvas,
                eyebrow = "REHABILITACIÓN Y FISIOTERAPIA",
                title = userName.substringBefore(" ").ifBlank { "Usuario Vitalia" },
                subtitle = "$totalSessions sesiones de recuperación completadas"
            )

            drawMetricBox(
                canvas, 72f, 400f, 1008f, 700f,
                label = latestLog?.conditionCategory?.uppercase() ?: "MOVILIDAD ACTIVA",
                value = latestLog?.protocolTitle ?: "Rutina preventiva guiada",
                detail = if (latestLog != null) {
                    "Duración: ${latestLog.durationMinutes} min · Dolor ${latestLog.painBefore}/10 → ${latestLog.painAfter}/10"
                } else {
                    "Cuidado diario de articulaciones y columna"
                },
                accentColor = 0xFF38BDF8.toInt()
            )

            drawMetricBox(
                canvas, 72f, 740f, 1008f, 1040f,
                label = "CONSTANCIA FÍSICA",
                value = "$totalSessions sesiones registradas",
                detail = "Paso a paso recuperando movilidad sin sobrecarga",
                accentColor = 0xFF1ED6A0.toInt()
            )

            drawFooter(canvas, "Vitalia · Fisioterapia Guiada")
        }

        val shareText = if (latestLog != null) {
            "Completé mi sesión de fisioterapia \"${latestLog.protocolTitle}\" en Vitalia (${latestLog.durationMinutes} min, dolor ${latestLog.painBefore}→${latestLog.painAfter}/10). Total: $totalSessions sesiones. #Vitalia #Fisioterapia #Recuperación"
        } else {
            "Llevo $totalSessions sesiones de fisioterapia guiada en Vitalia. #Vitalia #Fisioterapia"
        }

        return launchImageShareChooser(
            context = context,
            bitmap = bitmap,
            fileName = "vitalia_fisioterapia.png",
            chooserTitle = "Compartir avance de fisioterapia",
            text = shareText
        )
    }

    fun shareStreakCard(
        context: Context,
        userName: String,
        streak: StreakStatus,
        goal: NutritionGoal
    ): Boolean {
        val bitmap = renderCardBitmap { canvas ->
            drawHeader(
                canvas = canvas,
                eyebrow = "RACHA ACTIVA VITALIA",
                title = "${streak.currentStreak} días en llamas",
                subtitle = "${userName.substringBefore(" ").ifBlank { "Usuario Vitalia" }} · ${goal.label}"
            )

            drawMetricBox(
                canvas, 72f, 400f, 522f, 700f,
                label = "RACHA ACTUAL",
                value = "${streak.currentStreak} días",
                detail = if (streak.isActiveToday) "¡Actividad completada hoy!" else "Lista para sumar hoy",
                accentColor = 0xFFFF8A50.toInt()
            )
            drawMetricBox(
                canvas, 558f, 400f, 1008f, 700f,
                label = "RÉCORD HISTÓRICO",
                value = "${streak.longestStreak} días",
                detail = "${streak.freezeTokens} protectores disponibles",
                accentColor = 0xFFF4B860.toInt()
            )
            drawMetricBox(
                canvas, 72f, 740f, 1008f, 1040f,
                label = "CONSTANCIA DIARIA",
                value = "Nutrición + Agua + Fisioterapia",
                detail = "Cada día cuenta para cuidar mi salud con Vitalia",
                accentColor = 0xFF1ED6A0.toInt()
            )
            drawFooter(canvas, "Vitalia · Mantén tu racha viva cada día")
        }

        val shareText = "¡Llevo ${streak.currentStreak} días seguidos cuidando mi salud en Vitalia (récord: ${streak.longestStreak} días)! Únete a Vitalia para llevar tus menús, pasos y fisioterapia. #Vitalia #RachaVital"
        return launchImageShareChooser(
            context = context,
            bitmap = bitmap,
            fileName = "vitalia_racha.png",
            chooserTitle = "Compartir racha en redes sociales",
            text = shareText
        )
    }

    fun shareFriendInviteCard(
        context: Context,
        inviterName: String,
        contactDisplayName: String? = null
    ): Boolean {
        val greeting = if (!contactDisplayName.isNullOrBlank()) {
            "Hola $contactDisplayName, ¡te invito a Vitalia!"
        } else {
            "¡Cuida tu salud conmigo en Vitalia!"
        }
        val bitmap = renderCardBitmap { canvas ->
            drawHeader(
                canvas = canvas,
                eyebrow = "INVITACIÓN VITALIA",
                title = "${inviterName.substringBefore(" ").ifBlank { "Tu amigo" }} te invita",
                subtitle = "Menús personalizados, fisioterapia guiada y rachas"
            )
            drawMetricBox(
                canvas, 72f, 400f, 1008f, 700f,
                label = "PLAN DE BIENESTAR",
                value = "Diabetes · Fitness · Salud",
                detail = "Calcula tus calorías, macros, pasos y lista de súper",
                accentColor = 0xFF1ED6A0.toInt()
            )
            drawMetricBox(
                canvas, 72f, 740f, 1008f, 1040f,
                label = "ACOMPAÑAMIENTO REAL",
                value = "Coach IA + Fisioterapia",
                detail = "Desbloquea medallas, rachas y tu Recap Anual",
                accentColor = 0xFFF4B860.toInt()
            )
            drawFooter(canvas, "Vitalia · Comparte salud con tus amigos y contactos")
        }

        val shareText = "$greeting Descarga o abre Vitalia para llevar tus menús saludables (diabetes, control de peso, fitness), rutinas de fisioterapia, racha diaria y Coach IA. ¡Empecemos juntos! #Vitalia #Bienestar"
        return launchImageShareChooser(
            context = context,
            bitmap = bitmap,
            fileName = "vitalia_invitacion.png",
            chooserTitle = "Invitar amigos o contactos a Vitalia",
            text = shareText
        )
    }

    private inline fun renderCardBitmap(drawBlock: (Canvas) -> Unit): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                intArrayOf(0xFF0A1216.toInt(), 0xFF0F2522.toInt(), 0xFF0B1016.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Subtle emerald glow top-right
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x1F1ED6A0
        }
        canvas.drawCircle(CARD_WIDTH - 120f, 140f, 260f, glowPaint)

        drawBlock(canvas)
        return bitmap
    }

    private fun drawHeader(canvas: Canvas, eyebrow: String, title: String, subtitle: String) {
        val pillRect = RectF(72f, 84f, 650f, 138f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x261ED6A0
        }
        canvas.drawRoundRect(pillRect, 24f, 24f, pillPaint)

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1ED6A0.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(eyebrow.take(36), 98f, 120f, eyebrowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title.take(24), 72f, 224f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9CB0BD.toInt()
            textSize = 31f
        }
        canvas.drawText(subtitle.take(48), 72f, 286f, subPaint)
    }

    private fun drawMetricBox(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        label: String,
        value: String,
        detail: String,
        accentColor: Int
    ) {
        val rect = RectF(left, top, right, bottom)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF141E27.toInt()
        }
        canvas.drawRoundRect(rect, 34f, 34f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = (accentColor and 0x00FFFFFF) or 0x55000000
        }
        canvas.drawRoundRect(rect, 34f, 34f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(label.take(32), left + 30f, top + 56f, labelPaint)

        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (value.length > 22) 38f else 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(value.take(34), left + 30f, top + 132f, valuePaint)

        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9CB0BD.toInt()
            textSize = 25f
        }
        canvas.drawText(detail.take(48), left + 30f, bottom - 34f, detailPaint)
    }

    private fun drawFooter(canvas: Canvas, text: String) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF233240.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(72f, CARD_HEIGHT - 130f, CARD_WIDTH - 72f, CARD_HEIGHT - 130f, linePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9CB0BD.toInt()
            textSize = 28f
        }
        canvas.drawText(text, 72f, CARD_HEIGHT - 74f, footerPaint)
    }

    private fun launchImageShareChooser(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        chooserTitle: String,
        text: String
    ): Boolean {
        return try {
            val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
            val imageFile = File(shareDir, fileName)
            FileOutputStream(imageFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()

            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, text)
                clipData = ClipData.newUri(context.contentResolver, "Vitalia", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error sharing social card", e)
            false
        }
    }
}
