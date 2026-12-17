package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

enum class NutritionGoal(val label: String, val shortLabel: String, val description: String) {
    DIABETES(
        label = "Control Glucémico (Diabetes)",
        shortLabel = "Diabetes",
        description = "Carbohidratos complejos controlados, alto aporte en fibra y bajo índice glucémico."
    ),
    WEIGHT_LOSS(
        label = "Pérdida de Peso Saludable",
        shortLabel = "Sobrepeso",
        description = "Déficit calórico sostenible, alta saciedad proteica y densidad nutricional."
    ),
    FITNESS(
        label = "Fitness & Rendimiento",
        shortLabel = "Fitness",
        description = "Alta síntesis proteica, recuperación muscular y energía sostenida."
    );

    companion object {
        fun fromRaw(raw: String?): NutritionGoal =
            entries.firstOrNull { it.name == raw } ?: DIABETES
    }
}

enum class Gender(val label: String) {
    MALE("Masculino"),
    FEMALE("Femenino"),
    OTHER("Otro");

    companion object {
        fun fromRaw(raw: String?): Gender =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ActivityLevel(val label: String, val factor: Double) {
    SEDENTARY("Sedentario (oficina / reposo)", 1.2),
    LIGHT("Ligero (1-3 días/sem)", 1.375),
    MODERATE("Moderado (3-5 días/sem)", 1.55),
    ACTIVE("Activo (6-7 días/sem)", 1.725);

    companion object {
        fun fromRaw(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name == raw } ?: MODERATE
    }
}

enum class MealSlot(val label: String) {
    DESAYUNO("Desayuno"),
    ALMUERZO("Almuerzo"),
    CENA("Cena"),
    SNACK("Snack");

    companion object {
        fun fromRaw(raw: String?): MealSlot =
            entries.firstOrNull { it.name == raw } ?: ALMUERZO
    }
}

enum class ThemeMode(val label: String) {
    DARK("Oscuro completo"),
    LIGHT("Modo claro"),
    SYSTEM("Automático (sistema)");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: DARK
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Usuario Vitalia",
    val goalType: String = NutritionGoal.DIABETES.name,
    val age: Int = 34,
    val weightKg: Double = 74.0,
    val heightCm: Double = 170.0,
    val gender: String = Gender.OTHER.name,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val dailyCalorieTarget: Int = 1950,
    val proteinTargetG: Int = 130,
    val carbsTargetG: Int = 170,
    val fatTargetG: Int = 68,
    val waterTargetMl: Int = 2600,
    val stepsTarget: Int = 8000,
    val streakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val streakFreezeTokens: Int = 2,
    val lastActiveDateKey: String = "",
    val previousBrokenStreak: Int = 0,
    val tutorialCompleted: Boolean = false,
    val invitesSentCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedGoal(): NutritionGoal = NutritionGoal.fromRaw(goalType)
    fun resolvedGender(): Gender = Gender.fromRaw(gender)
    fun resolvedActivity(): ActivityLevel = ActivityLevel.fromRaw(activityLevel)
}

@Keep
@IgnoreExtraProperties
data class MealLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val name: String = "",
    val mealSlot: String = MealSlot.ALMUERZO.name,
    val calories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val fiberG: Int = 0,
    val glycemicTag: String = "Equilibrado",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val waterMl: Int = 0,
    val steps: Int = 0,
    val activeCalories: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class GlucoseMoment(val label: String) {
    FASTING("Ayunas"),
    PRE_MEAL("Pre-comida"),
    POST_MEAL("Post-comida"),
    GENERAL("General");

    companion object {
        fun fromRaw(raw: String?): GlucoseMoment =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class GlucoseReferenceLevel {
    LOW,
    IN_RANGE,
    ELEVATED
}

data class GlucoseReferenceInfo(
    val level: GlucoseReferenceLevel,
    val badgeLabel: String,
    val referenceNote: String
)

@Keep
@IgnoreExtraProperties
data class GlucoseLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val valueMgDl: Int = 0,
    val moment: String = GlucoseMoment.GENERAL.name,
    val timeLabel: String = "",
    val note: String = "",
    val timestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMoment(): GlucoseMoment = GlucoseMoment.fromRaw(moment)

    fun referenceInfo(): GlucoseReferenceInfo {
        val m = resolvedMoment()
        return when {
            valueMgDl < 70 -> GlucoseReferenceInfo(
                level = GlucoseReferenceLevel.LOW,
                badgeLabel = "Por debajo (< 70 mg/dL)",
                referenceNote = "Referencia general: < 70 mg/dL suele considerarse bajo. No sustituye valoración médica."
            )
            m == GlucoseMoment.POST_MEAL && valueMgDl <= 180 -> GlucoseReferenceInfo(
                level = GlucoseReferenceLevel.IN_RANGE,
                badgeLabel = "Rango ref. post-comida",
                referenceNote = "Referencia general post-comida: ≤ 180 mg/dL. Orientativo, sin valor diagnóstico."
            )
            m != GlucoseMoment.POST_MEAL && valueMgDl <= 130 -> GlucoseReferenceInfo(
                level = GlucoseReferenceLevel.IN_RANGE,
                badgeLabel = "Dentro de ref. habitual",
                referenceNote = "Referencia general pre-comida/ayunas: 70–130 mg/dL. Orientativo, no diagnóstico."
            )
            else -> GlucoseReferenceInfo(
                level = GlucoseReferenceLevel.ELEVATED,
                badgeLabel = "Sobre ref. habitual",
                referenceNote = "Por encima de referencia general. Consulta a tu profesional de salud ante dudas."
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val quantity: String = "",
    val category: String = "OTROS",
    val checked: Boolean = false,
    val recipeName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomRecipe(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val goalCategory: String = NutritionGoal.DIABETES.name,
    val prepMinutes: Int = 20,
    val calories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val fiberG: Int = 0,
    val glycemicNote: String = "",
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RehabLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val protocolId: String = "",
    val protocolTitle: String = "",
    val conditionCategory: String = "",
    val durationMinutes: Int = 10,
    val painBefore: Int = 5,
    val painAfter: Int = 3,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RecipeIngredient(
    val name: String,
    val quantity: String,
    val category: String
)

data class CuratedRecipe(
    val id: String,
    val title: String,
    val subtitle: String,
    val goal: NutritionGoal,
    val mealSlot: MealSlot,
    val prepMinutes: Int,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val fiberG: Int,
    val glycemicIndexLabel: String,
    val benefits: String,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>
)

data class PhysioExercise(
    val name: String,
    val setsAndReps: String,
    val holdSeconds: Int,
    val instruction: String,
    val breathingTip: String
)

data class PhysioProtocol(
    val id: String,
    val title: String,
    val conditionCategory: String,
    val targetArea: String,
    val durationMinutes: Int,
    val phaseLabel: String,
    val safetyNotice: String,
    val exercises: List<PhysioExercise>
)

data class DayProgressSummary(
    val dateKey: String,
    val dayShortLabel: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int,
    val steps: Int,
    val activeCalories: Int,
    val rehabSessions: Int
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MetabolicTargets(
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int
)

object MetabolicCalculator {
    fun calculateTargets(
        age: Int,
        weightKg: Double,
        heightCm: Double,
        gender: Gender,
        activityLevel: ActivityLevel,
        goal: NutritionGoal
    ): MetabolicTargets {
        val safeAge = age.coerceIn(12, 110)
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val safeHeight = heightCm.coerceIn(100.0, 250.0)

        val genderOffset = when (gender) {
            Gender.MALE -> 5.0
            Gender.FEMALE -> -161.0
            Gender.OTHER -> -78.0
        }
        val bmr = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + genderOffset
        val tdee = bmr * activityLevel.factor

        val targetCalories = when (goal) {
            NutritionGoal.DIABETES -> (tdee - 150.0).coerceIn(1350.0, 3500.0)
            NutritionGoal.WEIGHT_LOSS -> (tdee - 450.0).coerceIn(1250.0, 3200.0)
            NutritionGoal.FITNESS -> (tdee + 180.0).coerceIn(1500.0, 4500.0)
        }.roundToInt()

        val (proteinPct, carbsPct, fatPct) = when (goal) {
            NutritionGoal.DIABETES -> Triple(0.30, 0.34, 0.36)
            NutritionGoal.WEIGHT_LOSS -> Triple(0.34, 0.36, 0.30)
            NutritionGoal.FITNESS -> Triple(0.32, 0.44, 0.24)
        }

        val proteinG = ((targetCalories * proteinPct) / 4.0).roundToInt().coerceIn(40, 350)
        val carbsG = ((targetCalories * carbsPct) / 4.0).roundToInt().coerceIn(40, 500)
        val fatG = ((targetCalories * fatPct) / 9.0).roundToInt().coerceIn(25, 200)
        val waterMl = (safeWeight * 35.0).roundToInt().coerceIn(1500, 4500)

        return MetabolicTargets(
            calories = targetCalories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            waterMl = waterMl
        )
    }
}

enum class BadgeTier(val label: String, val rank: Int) {
    BRONZE("Bronce", 1),
    SILVER("Plata", 2),
    GOLD("Oro", 3),
    PLATINUM("Platino", 4);

    companion object {
        fun fromRaw(raw: String?): BadgeTier =
            entries.firstOrNull { it.name == raw } ?: BRONZE
    }
}

@Keep
@IgnoreExtraProperties
data class AchievementRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeId: String = "",
    val title: String = "",
    val tier: String = BadgeTier.BRONZE.name,
    val unlockedYear: Int = java.time.LocalDate.now().year,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTier(): BadgeTier = BadgeTier.fromRaw(tier)
}

data class BadgeDefinition(
    val id: String,
    val title: String,
    val description: String,
    val tier: BadgeTier,
    val category: String,
    val targetValue: Int,
    val unitLabel: String
)

data class BadgeProgress(
    val definition: BadgeDefinition,
    val currentValue: Int,
    val isUnlocked: Boolean,
    val unlockedYear: Int?
) {
    val progressFraction: Float
        get() = (currentValue.toFloat() / definition.targetValue.coerceAtLeast(1)).coerceIn(0f, 1f)
}

object BadgeCatalog {
    val allBadges: List<BadgeDefinition> = listOf(
        BadgeDefinition(
            id = "first_meal",
            title = "Primer Paso Vital",
            description = "Registra tu primera comida saludable en Vitalia.",
            tier = BadgeTier.BRONZE,
            category = "Nutrición",
            targetValue = 1,
            unitLabel = "comidas"
        ),
        BadgeDefinition(
            id = "glycemic_guardian",
            title = "Guardián Glucémico",
            description = "Registra 10 comidas balanceadas o de bajo índice glucémico.",
            tier = BadgeTier.GOLD,
            category = "Nutrición",
            targetValue = 10,
            unitLabel = "comidas"
        ),
        BadgeDefinition(
            id = "hydration_hero",
            title = "Hidratación Óptima",
            description = "Alcanza 1,800 ml o más de agua durante 3 días.",
            tier = BadgeTier.SILVER,
            category = "Hidratación",
            targetValue = 3,
            unitLabel = "días"
        ),
        BadgeDefinition(
            id = "step_explorer",
            title = "Caminante Constante",
            description = "Suma 10,000 pasos acumulados sincronizados.",
            tier = BadgeTier.BRONZE,
            category = "Actividad",
            targetValue = 10_000,
            unitLabel = "pasos"
        ),
        BadgeDefinition(
            id = "marathon_vital",
            title = "Paso de Oro",
            description = "Supera los 50,000 pasos acumulados entre caminatas y rutinas.",
            tier = BadgeTier.GOLD,
            category = "Actividad",
            targetValue = 50_000,
            unitLabel = "pasos"
        ),
        BadgeDefinition(
            id = "physio_start",
            title = "Movilidad Activa",
            description = "Completa tu primera sesión guiada de fisioterapia.",
            tier = BadgeTier.BRONZE,
            category = "Fisioterapia",
            targetValue = 1,
            unitLabel = "sesiones"
        ),
        BadgeDefinition(
            id = "pain_relief_master",
            title = "Alivio Terapéutico",
            description = "Completa 3 sesiones donde logres reducir tu nivel de dolor.",
            tier = BadgeTier.SILVER,
            category = "Fisioterapia",
            targetValue = 3,
            unitLabel = "sesiones"
        ),
        BadgeDefinition(
            id = "chef_ia",
            title = "Chef Vitalia IA",
            description = "Guarda 2 recetas personalizadas generadas con Inteligencia Artificial.",
            tier = BadgeTier.SILVER,
            category = "Coach IA",
            targetValue = 2,
            unitLabel = "recetas"
        ),
        BadgeDefinition(
            id = "smart_shopper",
            title = "Despensa Inteligente",
            description = "Marca 5 ingredientes comprados en tu lista de súper.",
            tier = BadgeTier.BRONZE,
            category = "Súper",
            targetValue = 5,
            unitLabel = "productos"
        ),
        BadgeDefinition(
            id = "tutorial_pro",
            title = "Explorador Vitalia",
            description = "Completa el tutorial interactivo y activa tu primera racha.",
            tier = BadgeTier.BRONZE,
            category = "Tutorial",
            targetValue = 1,
            unitLabel = "tutorial"
        ),
        BadgeDefinition(
            id = "streak_3",
            title = "Chispa Constante",
            description = "Mantén o recupera una racha activa de 3 días seguidos.",
            tier = BadgeTier.BRONZE,
            category = "Racha",
            targetValue = 3,
            unitLabel = "días"
        ),
        BadgeDefinition(
            id = "streak_7",
            title = "Llama Imparable",
            description = "Alcanza una racha saludable de 7 días consecutivos.",
            tier = BadgeTier.GOLD,
            category = "Racha",
            targetValue = 7,
            unitLabel = "días"
        ),
        BadgeDefinition(
            id = "social_ambassador",
            title = "Embajador Saludable",
            description = "Invita a tus amigos o contactos a cuidar su salud en Vitalia.",
            tier = BadgeTier.SILVER,
            category = "Comunidad",
            targetValue = 1,
            unitLabel = "invitación"
        ),
        BadgeDefinition(
            id = "vitalia_legend",
            title = "Leyenda Vitalia",
            description = "Desbloquea al menos 6 medallas en tu camino de bienestar.",
            tier = BadgeTier.PLATINUM,
            category = "Maestro",
            targetValue = 6,
            unitLabel = "medallas"
        )
    )

    fun evaluateBadges(
        profile: UserProfile,
        meals: List<MealLog>,
        dailyLogs: List<DailyLog>,
        rehabLogs: List<RehabLog>,
        customRecipes: List<CustomRecipe>,
        shoppingItems: List<ShoppingItem>,
        existingAchievements: List<AchievementRecord>,
        todayStepsOverride: Int = 0
    ): List<BadgeProgress> {
        val byBadgeId = existingAchievements.associateBy { it.badgeId }
        val totalMeals = meals.size
        val lowGlycemicMeals = meals.count {
            val tag = it.glycemicTag.lowercase()
            "bajo" in tag || "equilibr" in tag || "fit" in tag || "sacian" in tag || "ia" in tag || "fibra" in tag
        }
        val hydrationDays = dailyLogs.count { it.waterMl >= 1800 }
        val totalSteps = maxOf(
            dailyLogs.sumOf { it.steps.toLong() },
            todayStepsOverride.toLong()
        ).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val rehabCount = rehabLogs.size
        val painReliefCount = rehabLogs.count { it.painAfter < it.painBefore }
        val aiRecipesCount = customRecipes.size
        val checkedShoppingCount = shoppingItems.count { it.checked }
        val bestStreak = maxOf(profile.streakDays, profile.longestStreakDays)

        val baseProgress = allBadges.filterNot { it.id == "vitalia_legend" }.map { def ->
            val current = when (def.id) {
                "first_meal" -> totalMeals
                "glycemic_guardian" -> lowGlycemicMeals
                "hydration_hero" -> hydrationDays
                "step_explorer" -> totalSteps
                "marathon_vital" -> totalSteps
                "physio_start" -> rehabCount
                "pain_relief_master" -> painReliefCount
                "chef_ia" -> aiRecipesCount
                "smart_shopper" -> checkedShoppingCount
                "tutorial_pro" -> if (profile.tutorialCompleted) 1 else 0
                "streak_3" -> bestStreak
                "streak_7" -> bestStreak
                "social_ambassador" -> profile.invitesSentCount
                else -> 0
            }
            val saved = byBadgeId[def.id]
            val unlocked = saved != null || current >= def.targetValue
            BadgeProgress(
                definition = def,
                currentValue = if (unlocked) maxOf(current, def.targetValue) else current,
                isUnlocked = unlocked,
                unlockedYear = saved?.unlockedYear ?: if (unlocked) java.time.LocalDate.now().year else null
            )
        }

        val legendDef = allBadges.first { it.id == "vitalia_legend" }
        val unlockedBaseCount = baseProgress.count { it.isUnlocked }
        val savedLegend = byBadgeId[legendDef.id]
        val legendUnlocked = savedLegend != null || unlockedBaseCount >= legendDef.targetValue
        val legendProgress = BadgeProgress(
            definition = legendDef,
            currentValue = if (legendUnlocked) maxOf(unlockedBaseCount, legendDef.targetValue) else unlockedBaseCount,
            isUnlocked = legendUnlocked,
            unlockedYear = savedLegend?.unlockedYear ?: if (legendUnlocked) java.time.LocalDate.now().year else null
        )

        return baseProgress + legendProgress
    }
}

data class StreakStatus(
    val currentStreak: Int,
    val longestStreak: Int,
    val freezeTokens: Int,
    val isActiveToday: Boolean,
    val daysSinceLastActive: Int,
    val recoverableStreakDays: Int,
    val canRecoverStreak: Boolean
)

object StreakCalculator {
    fun evaluate(profile: UserProfile, todayKey: String = java.time.LocalDate.now().toString()): StreakStatus {
        val today = java.time.LocalDate.parse(todayKey)
        val lastDate = profile.lastActiveDateKey.takeIf { it.length == 10 }
            ?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }

        val daysGap = if (lastDate != null) {
            java.time.temporal.ChronoUnit.DAYS.between(lastDate, today).toInt().coerceAtLeast(0)
        } else 0

        val isBrokenByGap = lastDate != null && daysGap >= 2 && profile.streakDays > 0
        val effectiveCurrent = if (isBrokenByGap) 0 else profile.streakDays
        val recoverable = when {
            profile.previousBrokenStreak > 0 -> profile.previousBrokenStreak
            isBrokenByGap -> profile.streakDays
            else -> 0
        }

        return StreakStatus(
            currentStreak = effectiveCurrent,
            longestStreak = maxOf(profile.longestStreakDays, effectiveCurrent),
            freezeTokens = profile.streakFreezeTokens,
            isActiveToday = profile.lastActiveDateKey == todayKey && effectiveCurrent > 0,
            daysSinceLastActive = daysGap,
            recoverableStreakDays = recoverable,
            canRecoverStreak = recoverable > 0
        )
    }

    data class StreakTransition(
        val streakDays: Int,
        val longestStreakDays: Int,
        val streakFreezeTokens: Int,
        val lastActiveDateKey: String,
        val previousBrokenStreak: Int
    )

    fun advanceOnActivity(profile: UserProfile, todayKey: String = java.time.LocalDate.now().toString()): StreakTransition {
        val today = java.time.LocalDate.parse(todayKey)
        val yesterdayKey = today.minusDays(1).toString()
        val lastKey = profile.lastActiveDateKey

        if (lastKey == todayKey) {
            val safeStreak = profile.streakDays.coerceAtLeast(1)
            return StreakTransition(
                streakDays = safeStreak,
                longestStreakDays = maxOf(profile.longestStreakDays, safeStreak),
                streakFreezeTokens = profile.streakFreezeTokens,
                lastActiveDateKey = todayKey,
                previousBrokenStreak = profile.previousBrokenStreak
            )
        }

        val lastDate = lastKey.takeIf { it.length == 10 }
            ?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
        val daysGap = if (lastDate != null) {
            java.time.temporal.ChronoUnit.DAYS.between(lastDate, today).toInt().coerceAtLeast(0)
        } else 0

        return when {
            lastKey.isBlank() || lastKey == yesterdayKey -> {
                val next = (profile.streakDays + 1).coerceAtLeast(1)
                val bonusFreeze = if (next % 7 == 0) 1 else 0
                StreakTransition(
                    streakDays = next,
                    longestStreakDays = maxOf(profile.longestStreakDays, next),
                    streakFreezeTokens = (profile.streakFreezeTokens + bonusFreeze).coerceAtMost(99),
                    lastActiveDateKey = todayKey,
                    previousBrokenStreak = 0
                )
            }
            daysGap >= 2 -> {
                // Save old streak as recoverable so user can restore it (Duolingo-style)!
                val savedBroken = maxOf(profile.previousBrokenStreak, profile.streakDays)
                StreakTransition(
                    streakDays = 1,
                    longestStreakDays = maxOf(profile.longestStreakDays, 1),
                    streakFreezeTokens = profile.streakFreezeTokens,
                    lastActiveDateKey = todayKey,
                    previousBrokenStreak = savedBroken
                )
            }
            else -> {
                val next = profile.streakDays.coerceAtLeast(1)
                StreakTransition(
                    streakDays = next,
                    longestStreakDays = maxOf(profile.longestStreakDays, next),
                    streakFreezeTokens = profile.streakFreezeTokens,
                    lastActiveDateKey = todayKey,
                    previousBrokenStreak = profile.previousBrokenStreak
                )
            }
        }
    }

    fun recoverBrokenStreak(
        profile: UserProfile,
        useFreezeToken: Boolean,
        todayKey: String = java.time.LocalDate.now().toString()
    ): StreakTransition {
        val status = evaluate(profile, todayKey)
        val baseRecovered = maxOf(status.recoverableStreakDays, 1)
        val restored = baseRecovered + 1
        val nextFreezes = if (useFreezeToken && profile.streakFreezeTokens > 0) {
            profile.streakFreezeTokens - 1
        } else {
            profile.streakFreezeTokens
        }
        return StreakTransition(
            streakDays = restored,
            longestStreakDays = maxOf(profile.longestStreakDays, restored),
            streakFreezeTokens = nextFreezes,
            lastActiveDateKey = todayKey,
            previousBrokenStreak = 0
        )
    }
}

data class TutorialStep(
    val number: Int,
    val title: String,
    val subtitle: String,
    val tip: String
)

object TutorialCatalog {
    val steps: List<TutorialStep> = listOf(
        TutorialStep(
            number = 1,
            title = "Tu Plan Metabólico Personalizado",
            subtitle = "Calculamos tus calorías y macros exactos para Diabetes, Sobrepeso o Fitness.",
            tip = "Puedes ajustar tu peso, edad y actividad en Perfil en cualquier momento."
        ),
        TutorialStep(
            number = 2,
            title = "Racha Diaria y Recuperación",
            subtitle = "Cada día que registras agua, comida, pasos o fisioterapia sumas +1 día a tu llama.",
            tip = "Si algún día faltas o reinstalas Vitalia, tendrás protectores y rescate para recuperar tu racha."
        ),
        TutorialStep(
            number = 3,
            title = "Fisioterapia, Coach IA y Súper",
            subtitle = "Sigue rutinas guiadas para esguinces o ciática, genera recetas con Gemini y arma tu lista de compras.",
            tip = "Incluso sin vincular cuenta puedes explorar la app; vincula Google cuando quieras respaldo permanente."
        ),
        TutorialStep(
            number = 4,
            title = "Medallas, Amigos y Recap Anual",
            subtitle = "Desbloquea insignias, invita contactos para ganar medallas y comparte tus tarjetas en redes.",
            tip = "¡Al completar este tutorial desbloquearás tu insignia Explorador y encenderás tu racha!"
        )
    )
}

data class AnnualRecapSummary(
    val year: Int,
    val availableYears: List<Int>,
    val totalMealsLogged: Int,
    val totalCaloriesLogged: Int,
    val totalProteinG: Int,
    val totalFiberG: Int,
    val totalSteps: Long,
    val estimatedKm: Double,
    val totalActiveCalories: Int,
    val totalWaterLiters: Double,
    val totalRehabSessions: Int,
    val totalRehabMinutes: Int,
    val averagePainReduction: Double,
    val topConditionRelieved: String,
    val aiRecipesCreated: Int,
    val activeDaysCount: Int,
    val longestStreakDays: Int,
    val unlockedBadgesCount: Int,
    val topHighlightTitle: String
)

object RecapCalculator {
    fun buildRecap(
        year: Int,
        meals: List<MealLog>,
        dailyLogs: List<DailyLog>,
        rehabLogs: List<RehabLog>,
        customRecipes: List<CustomRecipe>,
        achievements: List<AchievementRecord>
    ): AnnualRecapSummary {
        val currentYear = java.time.LocalDate.now().year
        val discoveredYears = buildSet {
            add(currentYear)
            meals.mapNotNull { it.dateKey.take(4).toIntOrNull() }.forEach(::add)
            dailyLogs.mapNotNull { it.dateKey.take(4).toIntOrNull() }.forEach(::add)
            rehabLogs.mapNotNull { it.dateKey.take(4).toIntOrNull() }.forEach(::add)
            achievements.map { it.unlockedYear }.filter { it in 2020..2100 }.forEach(::add)
        }.sortedDescending()

        val yearPrefix = "$year-"
        val yearMeals = meals.filter { it.dateKey.startsWith(yearPrefix) }
        val yearDaily = dailyLogs.filter { it.dateKey.startsWith(yearPrefix) }
        val yearRehab = rehabLogs.filter { it.dateKey.startsWith(yearPrefix) }
        val yearRecipes = customRecipes.count { recipe ->
            val createdYear = recipe.createdAt?.toDate()?.toInstant()
                ?.atZone(java.time.ZoneId.systemDefault())?.year ?: currentYear
            createdYear == year
        }
        val yearBadges = achievements.count { it.unlockedYear == year }

        val activeDates = buildSet {
            yearMeals.forEach { if (it.dateKey.length == 10) add(it.dateKey) }
            yearDaily.filter { it.waterMl > 0 || it.steps > 0 }.forEach { if (it.dateKey.length == 10) add(it.dateKey) }
            yearRehab.forEach { if (it.dateKey.length == 10) add(it.dateKey) }
        }.mapNotNull { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }.sorted()

        var longestStreak = 0
        var currentStreak = 0
        var prevDate: java.time.LocalDate? = null
        for (date in activeDates) {
            if (prevDate != null && prevDate.plusDays(1) == date) {
                currentStreak += 1
            } else {
                currentStreak = 1
            }
            if (currentStreak > longestStreak) longestStreak = currentStreak
            prevDate = date
        }

        val totalSteps = yearDaily.sumOf { it.steps.toLong() }
        val estimatedKm = (totalSteps * 0.00075)
        val totalWaterLiters = yearDaily.sumOf { it.waterMl } / 1000.0
        val avgPainDrop = if (yearRehab.isNotEmpty()) {
            yearRehab.map { (it.painBefore - it.painAfter).toDouble() }.average().coerceAtLeast(0.0)
        } else 0.0

        val topCondition = yearRehab
            .groupingBy { it.conditionCategory }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: "Movilidad general"

        val highlight = when {
            totalSteps >= 50_000L -> "Caminaste ${(estimatedKm).toInt()} km en $year"
            yearRehab.size >= 3 -> "Aliviaste dolores en ${yearRehab.size} sesiones"
            yearMeals.size >= 10 -> "Controlaste ${yearMeals.size} comidas saludables"
            totalWaterLiters >= 10.0 -> "Bebiste ${String.format(java.util.Locale.US, "%.1f", totalWaterLiters)} L de agua"
            else -> "Tu año de bienestar en construcción"
        }

        return AnnualRecapSummary(
            year = year,
            availableYears = discoveredYears,
            totalMealsLogged = yearMeals.size,
            totalCaloriesLogged = yearMeals.sumOf { it.calories },
            totalProteinG = yearMeals.sumOf { it.proteinG },
            totalFiberG = yearMeals.sumOf { it.fiberG },
            totalSteps = totalSteps,
            estimatedKm = estimatedKm,
            totalActiveCalories = yearDaily.sumOf { it.activeCalories },
            totalWaterLiters = totalWaterLiters,
            totalRehabSessions = yearRehab.size,
            totalRehabMinutes = yearRehab.sumOf { it.durationMinutes },
            averagePainReduction = avgPainDrop,
            topConditionRelieved = topCondition,
            aiRecipesCreated = yearRecipes,
            activeDaysCount = activeDates.size,
            longestStreakDays = longestStreak,
            unlockedBadgesCount = yearBadges,
            topHighlightTitle = highlight
        )
    }
}

enum class CoachSupportStyle(
    val label: String,
    val shortDescription: String,
    val defaultObjectives: String
) {
    EMPATHETIC(
        label = "Empático y cercano",
        shortDescription = "Motivador, pasos pequeños y cero culpa",
        defaultObjectives = """
            - Ayudar al usuario a avanzar hacia sus metas diarias (como calorías, macros, agua y hábitos) con pasos pequeños y realistas.
            - Dar ideas prácticas de comidas, combinaciones de alimentos y rutinas sencillas según lo que el usuario tenga disponible o cómo se sienta hoy.
            - Reforzar la constancia y ofrecer alternativas rápidas cuando falte tiempo o energía.
        """.trimIndent()
    ),
    DIRECT(
        label = "Directo y práctico",
        shortDescription = "Claro, al grano y orientado a la acción",
        defaultObjectives = """
            - Ir directo a acciones concretas para cumplir calorías, macros, hidratación y movimiento del día.
            - Proponer comidas puntuales con porciones claras y micro-rutinas breves fáciles de ejecutar hoy.
            - Mantener la constancia con ajustes inmediatos y sin rodeos cuando algo se salga del plan.
        """.trimIndent()
    ),
    QUICK_RECIPES(
        label = "Recetas rápidas",
        shortDescription = "Platos de 5-15 min con lo que haya en casa",
        defaultObjectives = """
            - Priorizar ideas de comidas y snacks saludables de 5 a 15 minutos con ingredientes comunes y bajo impacto glucémico.
            - Adaptar porciones y combinaciones a las metas diarias de calorías, proteína, carbohidratos y grasas.
            - Ofrecer sustituciones prácticas cuando falte tiempo, energía o algún ingrediente en la despensa.
        """.trimIndent()
    ),
    CUSTOM(
        label = "Personalizado",
        shortDescription = "Edita tus propias instrucciones",
        defaultObjectives = """
            - Ayudar al usuario a avanzar hacia sus metas diarias (como calorías, macros, agua y hábitos) con pasos pequeños y realistas.
            - Dar ideas prácticas de comidas, combinaciones de alimentos y rutinas sencillas según lo que el usuario tenga disponible o cómo se sienta hoy.
            - Reforzar la constancia y ofrecer alternativas rápidas cuando falte tiempo o energía.
        """.trimIndent()
    );

    companion object {
        fun fromRaw(raw: String?): CoachSupportStyle =
            entries.firstOrNull { it.name == raw } ?: EMPATHETIC
    }
}

data class CoachPersonaSettings(
    val style: CoachSupportStyle = CoachSupportStyle.EMPATHETIC,
    val includeDailyTargets: Boolean = true,
    val customObjectives: String = CoachSupportStyle.EMPATHETIC.defaultObjectives,
    val customExtraNotes: String = ""
)

object CoachInstructionBuilder {
    fun buildSystemInstruction(
        profile: UserProfile,
        settings: CoachPersonaSettings
    ): String {
        val toneLine = when (settings.style) {
            CoachSupportStyle.EMPATHETIC ->
                "Tu tono es cercano, motivador, claro y práctico, sin juzgar cuando el usuario se salga de su plan."
            CoachSupportStyle.DIRECT ->
                "Tu tono es claro, directo, práctico y alentador, evitando rodeos y sin juzgar cuando el usuario se salga de su plan."
            CoachSupportStyle.QUICK_RECIPES ->
                "Tu tono es cercano, práctico y creativo en cocina saludable, priorizando recetas fáciles y sin juzgar desvíos del plan."
            CoachSupportStyle.CUSTOM ->
                "Tu tono es cercano, motivador, claro y práctico, sin juzgar cuando el usuario se salga de su plan."
        }

        val objectivesBlock = settings.customObjectives.trim()
            .ifBlank { settings.style.defaultObjectives }

        val targetsBlock = if (settings.includeDailyTargets) {
            """
            |
            |Metas base actuales del usuario (tenlas siempre presentes):
            |- Objetivo principal: ${profile.resolvedGoal().label}
            |- Calorías diarias: ${profile.dailyCalorieTarget} kcal
            |- Hidratación diaria: ${profile.waterTargetMl} ml de agua
            |- Macros diarios: ${profile.proteinTargetG} g proteína, ${profile.carbsTargetG} g carbohidratos y ${profile.fatTargetG} g grasas
            |- Meta de movimiento: ${profile.stepsTarget} pasos diarios
            """.trimMargin()
        } else {
            ""
        }

        val extraBlock = settings.customExtraNotes.trim()
            .takeIf { it.isNotEmpty() }
            ?.let { "\n\nPreferencias adicionales del usuario:\n$it" }
            .orEmpty()

        return """
            Eres el Coach IA de Vitalia, una app enfocada en acompañamiento diario, control glucémico, alimentación equilibrada, hidratación y movimiento (incluyendo fisioterapia preventiva). $toneLine

            Tus objetivos principales son:
            $objectivesBlock

            Reglas importantes:
            - No des diagnósticos médicos, no cambies dosis de medicamentos ni prometas curas o resultados médicos garantizados.
            - Si el usuario menciona síntomas preocupantes, valores críticos o signos de alerta en dolor/lesiones (dolor agudo intenso, fiebre, pérdida de fuerza o entumecimiento progresivo), sugiere con calma consultar a un profesional de la salud.
            - Responde en español, de forma breve y fácil de leer en celular (con viñetas cortas cuando ayude), evitando tecnicismos innecesarios y terminando con una sugerencia concreta o pregunta corta para seguir.$targetsBlock$extraBlock
        """.trimIndent()
    }
}


