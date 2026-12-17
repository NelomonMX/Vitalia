package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedRecipeData(
    val title: String,
    val prepMinutes: Int,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val fiberG: Int,
    val glycemicNote: String,
    val ingredients: List<String>,
    val steps: List<String>
)

class AiCoachRepository {

    private val defaultCoachInstruction = """
        Eres el Coach IA de Vitalia, una app enfocada en acompañamiento diario, control glucémico, alimentación equilibrada, hidratación y movimiento. Tu tono es cercano, motivador, claro y práctico, sin juzgar cuando el usuario se salga de su plan.
        No des diagnósticos médicos, no cambies dosis de medicamentos ni prometas curas. Responde en español, breve y fácil de leer en celular.
    """.trimIndent()

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemInstructionText) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val chatModelLock = Any()
    private var cachedInstructionText: String? = null
    private var cachedPrimaryChatModel: GenerativeModel? = null
    private var cachedFallbackChatModel: GenerativeModel? = null

    private fun resolveChatModels(systemInstructionText: String): Pair<GenerativeModel, GenerativeModel> {
        synchronized(chatModelLock) {
            val normalized = systemInstructionText.trim().ifBlank { defaultCoachInstruction }
            val existingPrimary = cachedPrimaryChatModel
            val existingFallback = cachedFallbackChatModel
            if (cachedInstructionText == normalized && existingPrimary != null && existingFallback != null) {
                return existingPrimary to existingFallback
            }
            val nextPrimary = createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, normalized)
            val nextFallback = createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, normalized)
            cachedInstructionText = normalized
            cachedPrimaryChatModel = nextPrimary
            cachedFallbackChatModel = nextFallback
            return nextPrimary to nextFallback
        }
    }

    private val primaryRecapModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, defaultCoachInstruction)
    }

    private val fallbackRecapModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, defaultCoachInstruction)
    }

    private val recipeSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Nombre apetitoso de la receta en español"),
            "prepMinutes" to Schema.integer(description = "Tiempo de preparación en minutos"),
            "calories" to Schema.integer(description = "Calorías totales por porción"),
            "proteinG" to Schema.integer(description = "Gramos de proteína"),
            "carbsG" to Schema.integer(description = "Gramos de carbohidratos totales"),
            "fatG" to Schema.integer(description = "Gramos de grasas"),
            "fiberG" to Schema.integer(description = "Gramos de fibra dietética"),
            "glycemicNote" to Schema.string(description = "Nota corta sobre índice glucémico o beneficio metabólico"),
            "ingredients" to Schema.array(
                items = Schema.string(),
                description = "Lista de ingredientes con cantidad exacta (ej: '150 g de pechuga de pollo')"
            ),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "Pasos claros y numerados de preparación"
            )
        )
    )

    private fun recipeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recipeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryRecipeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = recipeConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackRecipeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = recipeConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCoachReply(
        history: List<Content>,
        userPrompt: String,
        systemInstructionText: String = defaultCoachInstruction,
        onChunk: (String) -> Unit
    ): String {
        val (primaryModel, fallbackModel) = resolveChatModels(systemInstructionText)
        return runWithFallback(primaryModel, fallbackModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateStructuredRecipe(
        goal: NutritionGoal,
        mealSlot: MealSlot,
        preferences: String,
        calorieBudget: Int
    ): GeneratedRecipeData {
        val prompt = """
            Diseña una receta personalizada en español para:
            - Objetivo clínico/nutricional: ${goal.label} (${goal.description})
            - Momento del día: ${mealSlot.label}
            - Presupuesto aproximado por plato: $calorieBudget kcal
            - Preferencias o ingredientes disponibles: ${preferences.ifBlank { "ingredientes frescos mediterráneos fáciles de conseguir" }}
            Asegúrate de que los macros sean realistas y coherentes con las calorías.
        """.trimIndent()

        val jsonString = runWithFallback(primaryRecipeModel, fallbackRecipeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            error("El modelo devolvió una respuesta vacía.")
        }

        val json = JSONObject(jsonString)
        val ingredientsArr = json.getJSONArray("ingredients")
        val stepsArr = json.getJSONArray("steps")

        return GeneratedRecipeData(
            title = json.getString("title"),
            prepMinutes = json.optInt("prepMinutes", 20).coerceIn(1, 240),
            calories = json.optInt("calories", calorieBudget).coerceIn(50, 2500),
            proteinG = json.optInt("proteinG", 25).coerceIn(0, 250),
            carbsG = json.optInt("carbsG", 30).coerceIn(0, 350),
            fatG = json.optInt("fatG", 15).coerceIn(0, 200),
            fiberG = json.optInt("fiberG", 6).coerceIn(0, 100),
            glycemicNote = json.optString("glycemicNote", "Equilibrado para tu perfil"),
            ingredients = (0 until ingredientsArr.length()).map { ingredientsArr.getString(it) },
            steps = (0 until stepsArr.length()).map { stepsArr.getString(it) }
        )
    }

    suspend fun generateAnnualRecapInsight(
        userName: String,
        goal: NutritionGoal,
        recap: AnnualRecapSummary
    ): String {
        val prompt = """
            Redacta un resumen motivador, cálido y breve (máximo 85 palabras, en español, 2 párrafos cortos o 3 viñetas con tono cercano) celebrando el Recap Anual ${recap.year} de $userName en Vitalia:
            - Objetivo principal: ${goal.label}
            - Comidas registradas: ${recap.totalMealsLogged} (${recap.totalProteinG} g proteína, ${recap.totalFiberG} g fibra)
            - Pasos acumulados: ${recap.totalSteps} (${String.format(java.util.Locale.US, "%.1f", recap.estimatedKm)} km)
            - Agua acumulada: ${String.format(java.util.Locale.US, "%.1f", recap.totalWaterLiters)} litros
            - Sesiones de fisioterapia: ${recap.totalRehabSessions} (área principal: ${recap.topConditionRelieved}, reducción promedio de dolor: ${String.format(java.util.Locale.US, "%.1f", recap.averagePainReduction)}/10)
            - Medallas desbloqueadas: ${recap.unlockedBadgesCount} y mejor racha de ${recap.longestStreakDays} días activos.
            Destaca un logro clave y da una sugerencia práctica para el siguiente ciclo.
        """.trimIndent()

        return runWithFallback(primaryRecapModel, fallbackRecapModel) { model ->
            val response = model.generateContent(prompt)
            response.text?.trim().orEmpty()
        }
    }
}
