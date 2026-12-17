package com.example.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class LocalGuestSnapshot(
    val profile: UserProfile = UserProfile(
        userId = "guest_local",
        displayName = "Invitado Vitalia",
        streakDays = 0,
        longestStreakDays = 0,
        streakFreezeTokens = 2,
        lastActiveDateKey = "",
        previousBrokenStreak = 0,
        tutorialCompleted = false,
        invitesSentCount = 0
    ),
    val meals: List<MealLog> = emptyList(),
    val dailyLogs: List<DailyLog> = emptyList(),
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val customRecipes: List<CustomRecipe> = emptyList(),
    val rehabLogs: List<RehabLog> = emptyList(),
    val achievements: List<AchievementRecord> = emptyList(),
    val glucoseLogs: List<GlucoseLog> = emptyList()
)

class LocalGuestStore(private val preferencesRepository: PreferencesRepository) {
    private val _state = MutableStateFlow(LocalGuestSnapshot())
    val stateFlow: Flow<LocalGuestSnapshot> = _state.asStateFlow()

    suspend fun load() {
        val raw = preferencesRepository.readLocalGuestJson()
        if (!raw.isNullOrBlank()) {
            runCatching { decodeSnapshot(raw) }
                .onSuccess { _state.value = it }
                .onFailure { Log.w("LocalGuestStore", "Failed to decode local guest JSON", it) }
        }
    }

    fun current(): LocalGuestSnapshot = _state.value

    suspend fun update(transform: (LocalGuestSnapshot) -> LocalGuestSnapshot) {
        val next = transform(_state.value)
        _state.value = next
        preferencesRepository.saveLocalGuestJson(encodeSnapshot(next))
    }

    suspend fun clear() {
        _state.value = LocalGuestSnapshot()
        preferencesRepository.clearLocalGuestJson()
    }

    private fun encodeSnapshot(snap: LocalGuestSnapshot): String {
        val root = JSONObject()
        val p = snap.profile
        root.put("profile", JSONObject().apply {
            put("displayName", p.displayName)
            put("goalType", p.goalType)
            put("age", p.age)
            put("weightKg", p.weightKg)
            put("heightCm", p.heightCm)
            put("gender", p.gender)
            put("activityLevel", p.activityLevel)
            put("dailyCalorieTarget", p.dailyCalorieTarget)
            put("proteinTargetG", p.proteinTargetG)
            put("carbsTargetG", p.carbsTargetG)
            put("fatTargetG", p.fatTargetG)
            put("waterTargetMl", p.waterTargetMl)
            put("stepsTarget", p.stepsTarget)
            put("streakDays", p.streakDays)
            put("longestStreakDays", p.longestStreakDays)
            put("streakFreezeTokens", p.streakFreezeTokens)
            put("lastActiveDateKey", p.lastActiveDateKey)
            put("previousBrokenStreak", p.previousBrokenStreak)
            put("tutorialCompleted", p.tutorialCompleted)
            put("invitesSentCount", p.invitesSentCount)
        })

        root.put("meals", JSONArray().apply {
            snap.meals.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("dateKey", m.dateKey)
                    put("name", m.name)
                    put("mealSlot", m.mealSlot)
                    put("calories", m.calories)
                    put("proteinG", m.proteinG)
                    put("carbsG", m.carbsG)
                    put("fatG", m.fatG)
                    put("fiberG", m.fiberG)
                    put("glycemicTag", m.glycemicTag)
                })
            }
        })

        root.put("dailyLogs", JSONArray().apply {
            snap.dailyLogs.forEach { d ->
                put(JSONObject().apply {
                    put("dateKey", d.dateKey)
                    put("waterMl", d.waterMl)
                    put("steps", d.steps)
                    put("activeCalories", d.activeCalories)
                })
            }
        })

        root.put("shoppingItems", JSONArray().apply {
            snap.shoppingItems.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("quantity", s.quantity)
                    put("category", s.category)
                    put("checked", s.checked)
                    if (s.recipeName != null) put("recipeName", s.recipeName)
                })
            }
        })

        root.put("rehabLogs", JSONArray().apply {
            snap.rehabLogs.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("protocolId", r.protocolId)
                    put("protocolTitle", r.protocolTitle)
                    put("conditionCategory", r.conditionCategory)
                    put("durationMinutes", r.durationMinutes)
                    put("painBefore", r.painBefore)
                    put("painAfter", r.painAfter)
                    put("dateKey", r.dateKey)
                })
            }
        })

        root.put("customRecipes", JSONArray().apply {
            snap.customRecipes.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("goalCategory", c.goalCategory)
                    put("prepMinutes", c.prepMinutes)
                    put("calories", c.calories)
                    put("proteinG", c.proteinG)
                    put("carbsG", c.carbsG)
                    put("fatG", c.fatG)
                    put("fiberG", c.fiberG)
                    put("glycemicNote", c.glycemicNote)
                    put("ingredients", JSONArray(c.ingredients))
                    put("steps", JSONArray(c.steps))
                })
            }
        })

        root.put("achievements", JSONArray().apply {
            snap.achievements.forEach { a ->
                put(JSONObject().apply {
                    put("badgeId", a.badgeId)
                    put("title", a.title)
                    put("tier", a.tier)
                    put("unlockedYear", a.unlockedYear)
                })
            }
        })

        root.put("glucoseLogs", JSONArray().apply {
            snap.glucoseLogs.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("dateKey", g.dateKey)
                    put("valueMgDl", g.valueMgDl)
                    put("moment", g.moment)
                    put("timeLabel", g.timeLabel)
                    put("note", g.note)
                    put("timestampMs", g.timestampMs)
                })
            }
        })

        return root.toString()
    }

    private fun decodeSnapshot(raw: String): LocalGuestSnapshot {
        val root = JSONObject(raw)
        val pObj = root.optJSONObject("profile")
        val profile = if (pObj != null) {
            UserProfile(
                userId = "guest_local",
                displayName = pObj.optString("displayName", "Invitado Vitalia"),
                goalType = pObj.optString("goalType", NutritionGoal.DIABETES.name),
                age = pObj.optInt("age", 34),
                weightKg = pObj.optDouble("weightKg", 74.0),
                heightCm = pObj.optDouble("heightCm", 170.0),
                gender = pObj.optString("gender", Gender.OTHER.name),
                activityLevel = pObj.optString("activityLevel", ActivityLevel.MODERATE.name),
                dailyCalorieTarget = pObj.optInt("dailyCalorieTarget", 1950),
                proteinTargetG = pObj.optInt("proteinTargetG", 130),
                carbsTargetG = pObj.optInt("carbsTargetG", 170),
                fatTargetG = pObj.optInt("fatTargetG", 68),
                waterTargetMl = pObj.optInt("waterTargetMl", 2600),
                stepsTarget = pObj.optInt("stepsTarget", 8000),
                streakDays = pObj.optInt("streakDays", 0),
                longestStreakDays = pObj.optInt("longestStreakDays", 0),
                streakFreezeTokens = pObj.optInt("streakFreezeTokens", 2),
                lastActiveDateKey = pObj.optString("lastActiveDateKey", ""),
                previousBrokenStreak = pObj.optInt("previousBrokenStreak", 0),
                tutorialCompleted = pObj.optBoolean("tutorialCompleted", false),
                invitesSentCount = pObj.optInt("invitesSentCount", 0)
            )
        } else {
            LocalGuestSnapshot().profile
        }

        val mealsArr = root.optJSONArray("meals") ?: JSONArray()
        val meals = (0 until mealsArr.length()).map { i ->
            val o = mealsArr.getJSONObject(i)
            MealLog(
                id = o.optString("id"),
                userId = "guest_local",
                dateKey = o.optString("dateKey"),
                name = o.optString("name"),
                mealSlot = o.optString("mealSlot"),
                calories = o.optInt("calories"),
                proteinG = o.optInt("proteinG"),
                carbsG = o.optInt("carbsG"),
                fatG = o.optInt("fatG"),
                fiberG = o.optInt("fiberG"),
                glycemicTag = o.optString("glycemicTag")
            )
        }

        val dailyArr = root.optJSONArray("dailyLogs") ?: JSONArray()
        val dailyLogs = (0 until dailyArr.length()).map { i ->
            val o = dailyArr.getJSONObject(i)
            DailyLog(
                id = o.optString("dateKey"),
                userId = "guest_local",
                dateKey = o.optString("dateKey"),
                waterMl = o.optInt("waterMl"),
                steps = o.optInt("steps"),
                activeCalories = o.optInt("activeCalories")
            )
        }

        val shopArr = root.optJSONArray("shoppingItems") ?: JSONArray()
        val shopping = (0 until shopArr.length()).map { i ->
            val o = shopArr.getJSONObject(i)
            ShoppingItem(
                id = o.optString("id"),
                userId = "guest_local",
                name = o.optString("name"),
                quantity = o.optString("quantity"),
                category = o.optString("category"),
                checked = o.optBoolean("checked"),
                recipeName = if (o.has("recipeName")) o.optString("recipeName") else null
            )
        }

        val rehabArr = root.optJSONArray("rehabLogs") ?: JSONArray()
        val rehabs = (0 until rehabArr.length()).map { i ->
            val o = rehabArr.getJSONObject(i)
            RehabLog(
                id = o.optString("id"),
                userId = "guest_local",
                protocolId = o.optString("protocolId"),
                protocolTitle = o.optString("protocolTitle"),
                conditionCategory = o.optString("conditionCategory"),
                durationMinutes = o.optInt("durationMinutes"),
                painBefore = o.optInt("painBefore"),
                painAfter = o.optInt("painAfter"),
                dateKey = o.optString("dateKey")
            )
        }

        val recArr = root.optJSONArray("customRecipes") ?: JSONArray()
        val recipes = (0 until recArr.length()).map { i ->
            val o = recArr.getJSONObject(i)
            val ingArr = o.optJSONArray("ingredients") ?: JSONArray()
            val stepArr = o.optJSONArray("steps") ?: JSONArray()
            CustomRecipe(
                id = o.optString("id"),
                userId = "guest_local",
                title = o.optString("title"),
                goalCategory = o.optString("goalCategory"),
                prepMinutes = o.optInt("prepMinutes"),
                calories = o.optInt("calories"),
                proteinG = o.optInt("proteinG"),
                carbsG = o.optInt("carbsG"),
                fatG = o.optInt("fatG"),
                fiberG = o.optInt("fiberG"),
                glycemicNote = o.optString("glycemicNote"),
                ingredients = (0 until ingArr.length()).map { ingArr.getString(it) },
                steps = (0 until stepArr.length()).map { stepArr.getString(it) }
            )
        }

        val achArr = root.optJSONArray("achievements") ?: JSONArray()
        val achievements = (0 until achArr.length()).map { i ->
            val o = achArr.getJSONObject(i)
            AchievementRecord(
                id = o.optString("badgeId"),
                userId = "guest_local",
                badgeId = o.optString("badgeId"),
                title = o.optString("title"),
                tier = o.optString("tier"),
                unlockedYear = o.optInt("unlockedYear", java.time.LocalDate.now().year)
            )
        }

        val glucArr = root.optJSONArray("glucoseLogs") ?: JSONArray()
        val glucoseLogs = (0 until glucArr.length()).map { i ->
            val o = glucArr.getJSONObject(i)
            GlucoseLog(
                id = o.optString("id"),
                userId = "guest_local",
                dateKey = o.optString("dateKey"),
                valueMgDl = o.optInt("valueMgDl"),
                moment = o.optString("moment", GlucoseMoment.GENERAL.name),
                timeLabel = o.optString("timeLabel"),
                note = o.optString("note"),
                timestampMs = o.optLong("timestampMs", 0L)
            )
        }

        return LocalGuestSnapshot(
            profile = profile,
            meals = meals,
            dailyLogs = dailyLogs,
            shoppingItems = shopping,
            customRecipes = recipes,
            rehabLogs = rehabs,
            achievements = achievements,
            glucoseLogs = glucoseLogs
        )
    }
}
