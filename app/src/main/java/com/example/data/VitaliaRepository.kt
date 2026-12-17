package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class VitaliaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMealLogs(userId: String): Flow<List<MealLog>> =
        observeCollection(userId, "mealLogs", MealLog::class.java)

    fun observeDailyLogs(userId: String): Flow<List<DailyLog>> =
        observeCollection(userId, "dailyLogs", DailyLog::class.java)

    fun observeShoppingItems(userId: String): Flow<List<ShoppingItem>> =
        observeCollection(userId, "shoppingItems", ShoppingItem::class.java)

    fun observeCustomRecipes(userId: String): Flow<List<CustomRecipe>> =
        observeCollection(userId, "customRecipes", CustomRecipe::class.java)

    fun observeRehabLogs(userId: String): Flow<List<RehabLog>> =
        observeCollection(userId, "rehabLogs", RehabLog::class.java)

    fun observeAchievements(userId: String): Flow<List<AchievementRecord>> =
        observeCollection(userId, "achievements", AchievementRecord::class.java)

    fun observeGlucoseLogs(userId: String): Flow<List<GlucoseLog>> =
        observeCollection(userId, "glucoseLogs", GlucoseLog::class.java)

    private fun <T : Any> observeCollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "users/$userId/$subcollection"
        emitAll(
            userDoc(userId).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultProfileIfMissing(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val safeName = displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Usuario Vitalia"
                val targets = MetabolicCalculator.calculateTargets(
                    age = 34,
                    weightKg = 74.0,
                    heightCm = 170.0,
                    gender = Gender.OTHER,
                    activityLevel = ActivityLevel.MODERATE,
                    goal = NutritionGoal.DIABETES
                )
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "goalType" to NutritionGoal.DIABETES.name,
                    "age" to 34,
                    "weightKg" to 74.0,
                    "heightCm" to 170.0,
                    "gender" to Gender.OTHER.name,
                    "activityLevel" to ActivityLevel.MODERATE.name,
                    "dailyCalorieTarget" to targets.calories,
                    "proteinTargetG" to targets.proteinG,
                    "carbsTargetG" to targets.carbsG,
                    "fatTargetG" to targets.fatG,
                    "waterTargetMl" to targets.waterMl,
                    "stepsTarget" to 8000,
                    "streakDays" to 0,
                    "longestStreakDays" to 0,
                    "streakFreezeTokens" to 2,
                    "lastActiveDateKey" to "",
                    "previousBrokenStreak" to 0,
                    "tutorialCompleted" to false,
                    "invitesSentCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(profile: UserProfile): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            val safeName = profile.displayName.trim().ifBlank { "Usuario Vitalia" }.take(80)
            val safeAge = profile.age.coerceIn(10, 120)
            val safeWeight = profile.weightKg.coerceIn(25.0, 350.0)
            val safeHeight = profile.heightCm.coerceIn(90.0, 260.0)
            val docRef = userDoc(uid)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "goalType" to profile.goalType,
                        "age" to safeAge,
                        "weightKg" to safeWeight,
                        "heightCm" to safeHeight,
                        "gender" to profile.gender,
                        "activityLevel" to profile.activityLevel,
                        "dailyCalorieTarget" to profile.dailyCalorieTarget.coerceIn(800, 8000),
                        "proteinTargetG" to profile.proteinTargetG.coerceIn(20, 500),
                        "carbsTargetG" to profile.carbsTargetG.coerceIn(20, 800),
                        "fatTargetG" to profile.fatTargetG.coerceIn(15, 300),
                        "waterTargetMl" to profile.waterTargetMl.coerceIn(500, 8000),
                        "stepsTarget" to profile.stepsTarget.coerceIn(1000, 50000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "goalType" to profile.goalType,
                        "age" to safeAge,
                        "weightKg" to safeWeight,
                        "heightCm" to safeHeight,
                        "gender" to profile.gender,
                        "activityLevel" to profile.activityLevel,
                        "dailyCalorieTarget" to profile.dailyCalorieTarget.coerceIn(800, 8000),
                        "proteinTargetG" to profile.proteinTargetG.coerceIn(20, 500),
                        "carbsTargetG" to profile.carbsTargetG.coerceIn(20, 800),
                        "fatTargetG" to profile.fatTargetG.coerceIn(15, 300),
                        "waterTargetMl" to profile.waterTargetMl.coerceIn(500, 8000),
                        "stepsTarget" to profile.stepsTarget.coerceIn(1000, 50000),
                        "streakDays" to profile.streakDays.coerceIn(0, 10000),
                        "longestStreakDays" to profile.longestStreakDays.coerceIn(0, 10000),
                        "streakFreezeTokens" to profile.streakFreezeTokens.coerceIn(0, 99),
                        "lastActiveDateKey" to profile.lastActiveDateKey,
                        "previousBrokenStreak" to profile.previousBrokenStreak.coerceIn(0, 10000),
                        "tutorialCompleted" to profile.tutorialCompleted,
                        "invitesSentCount" to profile.invitesSentCount.coerceIn(0, 10000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addMealLog(meal: MealLog): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/mealLogs"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("mealLogs").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to meal.dateKey.ifBlank { todayDateKey() },
                "name" to meal.name.trim().ifBlank { "Comida" }.take(140),
                "mealSlot" to meal.mealSlot,
                "calories" to meal.calories.coerceIn(0, 5000),
                "proteinG" to meal.proteinG.coerceIn(0, 400),
                "carbsG" to meal.carbsG.coerceIn(0, 500),
                "fatG" to meal.fatG.coerceIn(0, 300),
                "fiberG" to meal.fiberG.coerceIn(0, 150),
                "glycemicTag" to meal.glycemicTag.trim().ifBlank { "Equilibrado" }.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMealLog(mealId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/mealLogs/$mealId"
        return try {
            val uid = requireUserId()
            require(mealId.isNotBlank())
            val docRef = userDoc(uid).collection("mealLogs").document(mealId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustWater(dateKey: String, deltaMl: Int): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/dailyLogs/$dateKey"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("dailyLogs").document(dateKey)
            path = docRef.path
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    val currentWater = (snap.getLong("waterMl") ?: 0L).toInt()
                    val nextWater = (currentWater + deltaMl).coerceIn(0, 12000)
                    tx.update(
                        docRef,
                        mapOf(
                            "waterMl" to nextWater,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val nextWater = deltaMl.coerceIn(0, 12000)
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "waterMl" to nextWater,
                            "steps" to 0,
                            "activeCalories" to 0,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncDailyActivity(dateKey: String, steps: Int, activeCalories: Int): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/dailyLogs/$dateKey"
        return try {
            val uid = requireUserId()
            val safeSteps = steps.coerceIn(0, 150000)
            val safeActive = activeCalories.coerceIn(0, 10000)
            val docRef = userDoc(uid).collection("dailyLogs").document(dateKey)
            path = docRef.path
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "steps" to safeSteps,
                            "activeCalories" to safeActive,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "waterMl" to 0,
                            "steps" to safeSteps,
                            "activeCalories" to safeActive,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addShoppingItems(items: List<RecipeIngredient>, recipeName: String?): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/shoppingItems"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val col = userDoc(uid).collection("shoppingItems")
            items.forEach { ing ->
                val docRef = col.document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "name" to ing.name.trim().ifBlank { "Ingrediente" }.take(120),
                    "quantity" to ing.quantity.trim().take(60),
                    "category" to ing.category.trim().ifBlank { "OTROS" }.take(40),
                    "checked" to false,
                    "recipeName" to recipeName?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleShoppingItem(itemId: String, checked: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/shoppingItems/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userDoc(uid).collection("shoppingItems").document(itemId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "checked" to checked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingItem(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/shoppingItems/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userDoc(uid).collection("shoppingItems").document(itemId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCheckedShoppingItems(items: List<ShoppingItem>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/shoppingItems"
        return try {
            val uid = requireUserId()
            val checkedItems = items.filter { it.checked && it.id.isNotBlank() }
            if (checkedItems.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            val col = userDoc(uid).collection("shoppingItems")
            checkedItems.forEach { item ->
                val ref = col.document(item.id)
                path = ref.path
                batch.delete(ref)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomRecipe(recipe: CustomRecipe): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/customRecipes"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("customRecipes").document()
            path = docRef.path
            val safeIngredients = recipe.ingredients.map { it.trim() }.filter { it.isNotEmpty() }.take(35)
                .ifEmpty { listOf("Ingredientes saludables variados") }
            val safeSteps = recipe.steps.map { it.trim() }.filter { it.isNotEmpty() }.take(25)
                .ifEmpty { listOf("Preparar y servir al gusto") }
            val payload = mapOf(
                "userId" to uid,
                "title" to recipe.title.trim().ifBlank { "Receta Vitalia IA" }.take(140),
                "goalCategory" to recipe.goalCategory,
                "prepMinutes" to recipe.prepMinutes.coerceIn(1, 480),
                "calories" to recipe.calories.coerceIn(0, 4000),
                "proteinG" to recipe.proteinG.coerceIn(0, 300),
                "carbsG" to recipe.carbsG.coerceIn(0, 400),
                "fatG" to recipe.fatG.coerceIn(0, 250),
                "fiberG" to recipe.fiberG.coerceIn(0, 100),
                "glycemicNote" to recipe.glycemicNote.trim().ifBlank { "Balanceado por Vitalia IA" }.take(240),
                "ingredients" to safeIngredients,
                "steps" to safeSteps,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addRehabLog(log: RehabLog): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/rehabLogs"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("rehabLogs").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "protocolId" to log.protocolId.trim().ifBlank { "custom_rehab" }.take(80),
                "protocolTitle" to log.protocolTitle.trim().ifBlank { "Sesión de fisioterapia" }.take(140),
                "conditionCategory" to log.conditionCategory.trim().ifBlank { "Movilidad" }.take(60),
                "durationMinutes" to log.durationMinutes.coerceIn(1, 180),
                "painBefore" to log.painBefore.coerceIn(0, 10),
                "painAfter" to log.painAfter.coerceIn(0, 10),
                "dateKey" to log.dateKey.ifBlank { todayDateKey() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockAchievement(badge: BadgeDefinition, unlockedYear: Int): Result<Unit> {
        val safeBadgeId = badge.id.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        var path = "users/${auth.currentUser?.uid ?: "anon"}/achievements/$safeBadgeId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("achievements").document(safeBadgeId)
            path = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "badgeId" to safeBadgeId,
                    "title" to badge.title.trim().take(100),
                    "tier" to badge.tier.name,
                    "unlockedYear" to unlockedYear.coerceIn(2020, 2100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addGlucoseLog(log: GlucoseLog): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/glucoseLogs"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("glucoseLogs").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to log.dateKey.ifBlank { todayDateKey() },
                "valueMgDl" to log.valueMgDl.coerceIn(20, 600),
                "moment" to log.resolvedMoment().name,
                "timeLabel" to log.timeLabel.trim().ifBlank { "12:00" }.take(16),
                "note" to log.note.trim().take(120),
                "timestampMs" to log.timestampMs.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGlucoseLog(logId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}/glucoseLogs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank())
            val docRef = userDoc(uid).collection("glucoseLogs").document(logId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDailyStreakActivity(todayKey: String = todayDateKey()): Result<StreakCalculator.StreakTransition> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            path = docRef.path
            val transition = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val currentProfile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                val next = StreakCalculator.advanceOnActivity(currentProfile, todayKey)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "streakDays" to next.streakDays,
                            "longestStreakDays" to next.longestStreakDays,
                            "streakFreezeTokens" to next.streakFreezeTokens,
                            "lastActiveDateKey" to next.lastActiveDateKey,
                            "previousBrokenStreak" to next.previousBrokenStreak,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                next
            }.await()
            Result.success(transition)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recoverBrokenStreak(useFreezeToken: Boolean, todayKey: String = todayDateKey()): Result<StreakCalculator.StreakTransition> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            path = docRef.path
            val transition = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val currentProfile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                val next = StreakCalculator.recoverBrokenStreak(currentProfile, useFreezeToken, todayKey)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "streakDays" to next.streakDays,
                            "longestStreakDays" to next.longestStreakDays,
                            "streakFreezeTokens" to next.streakFreezeTokens,
                            "lastActiveDateKey" to next.lastActiveDateKey,
                            "previousBrokenStreak" to 0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                next
            }.await()
            Result.success(transition)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markTutorialCompleted(todayKey: String = todayDateKey()): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            path = docRef.path
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val currentProfile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                val next = StreakCalculator.advanceOnActivity(currentProfile, todayKey)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "tutorialCompleted" to true,
                            "streakDays" to next.streakDays,
                            "longestStreakDays" to next.longestStreakDays,
                            "streakFreezeTokens" to next.streakFreezeTokens,
                            "lastActiveDateKey" to next.lastActiveDateKey,
                            "previousBrokenStreak" to next.previousBrokenStreak,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementInvitesSent(todayKey: String = todayDateKey()): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "anon"}"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            path = docRef.path
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val currentProfile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                val nextStreak = StreakCalculator.advanceOnActivity(currentProfile, todayKey)
                val nextInvites = (currentProfile.invitesSentCount + 1).coerceAtMost(10000)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "invitesSentCount" to nextInvites,
                            "streakDays" to nextStreak.streakDays,
                            "longestStreakDays" to nextStreak.longestStreakDays,
                            "streakFreezeTokens" to nextStreak.streakFreezeTokens,
                            "lastActiveDateKey" to nextStreak.lastActiveDateKey,
                            "previousBrokenStreak" to nextStreak.previousBrokenStreak,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun importGuestSnapshot(guest: LocalGuestSnapshot): Result<Unit> {
        return try {
            requireUserId()
            if (guest.meals.isEmpty() && guest.dailyLogs.isEmpty() && guest.rehabLogs.isEmpty() &&
                guest.glucoseLogs.isEmpty() && !guest.profile.tutorialCompleted &&
                guest.profile.invitesSentCount == 0 && guest.profile.streakDays == 0 &&
                guest.customRecipes.isEmpty() && guest.shoppingItems.isEmpty()
            ) {
                return Result.success(Unit)
            }

            guest.meals.forEach { addMealLog(it) }
            guest.dailyLogs.forEach { d ->
                if (d.waterMl > 0) adjustWater(d.dateKey, d.waterMl)
                if (d.steps > 0) syncDailyActivity(d.dateKey, d.steps, d.activeCalories)
            }
            guest.rehabLogs.forEach { addRehabLog(it) }
            guest.glucoseLogs.forEach { addGlucoseLog(it) }
            guest.customRecipes.forEach { saveCustomRecipe(it) }
            if (guest.shoppingItems.isNotEmpty()) {
                addShoppingItems(
                    guest.shoppingItems.map { RecipeIngredient(it.name, it.quantity, it.category) },
                    recipeName = "Importado"
                )
            }
            if (guest.profile.tutorialCompleted) {
                markTutorialCompleted()
            }
            if (guest.profile.invitesSentCount > 0) {
                incrementInvitesSent()
            }
            if (guest.profile.streakDays > 0) {
                recordDailyStreakActivity()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        fun todayDateKey(): String = LocalDate.now().format(DATE_FMT)

        fun lastNDaysKeys(days: Int): List<LocalDate> {
            val today = LocalDate.now()
            return (days - 1 downTo 0).map { today.minusDays(it.toLong()) }
        }
    }
}
