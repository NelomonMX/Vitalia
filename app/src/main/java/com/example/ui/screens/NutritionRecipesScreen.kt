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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CuratedCatalog
import com.example.data.CuratedRecipe
import com.example.data.CustomRecipe
import com.example.data.GeneratedRecipeData
import com.example.data.MealSlot
import com.example.data.NutritionGoal
import com.example.data.UiState
import com.example.ui.components.MacroBadge
import com.example.ui.components.VitaliaSearchBar
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ProteinViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionRecipesScreen(
    activeGoal: NutritionGoal,
    customRecipes: List<CustomRecipe>,
    searchQuery: String,
    selectedFilter: NutritionGoal?,
    aiRecipeState: UiState<GeneratedRecipeData>?,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (NutritionGoal?) -> Unit,
    onLogRecipe: (CuratedRecipe) -> Unit,
    onAddIngredientsToShopping: (CuratedRecipe) -> Unit,
    onGenerateAiRecipe: (NutritionGoal, MealSlot, String) -> Unit,
    onSaveAiRecipe: (GeneratedRecipeData, NutritionGoal) -> Unit,
    onLogCustomMeal: (String, MealSlot, Int, Int, Int, Int, Int, String) -> Unit,
    onAddCustomIngredientsToShopping: (List<String>, String) -> Unit,
    onClearAiRecipe: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showOnlyAiSaved by remember { mutableStateOf(false) }
    var selectedRecipe by remember { mutableStateOf<CuratedRecipe?>(null) }
    var showAiGeneratorSheet by remember { mutableStateOf(false) }

    val filteredCurated = remember(searchQuery, selectedFilter, showOnlyAiSaved) {
        if (showOnlyAiSaved) emptyList()
        else CuratedCatalog.recipes.filter { recipe ->
            val matchesGoal = selectedFilter == null || recipe.goal == selectedFilter
            val matchesSearch = searchQuery.isBlank() ||
                recipe.title.contains(searchQuery, ignoreCase = true) ||
                recipe.subtitle.contains(searchQuery, ignoreCase = true) ||
                recipe.glycemicIndexLabel.contains(searchQuery, ignoreCase = true) ||
                recipe.ingredients.any { it.name.contains(searchQuery, ignoreCase = true) }
            matchesGoal && matchesSearch
        }
    }

    val filteredCustom = remember(customRecipes, searchQuery, selectedFilter, showOnlyAiSaved) {
        customRecipes.filter { rec ->
            val matchesGoal = selectedFilter == null || rec.goalCategory == selectedFilter.name
            val matchesSearch = searchQuery.isBlank() ||
                rec.title.contains(searchQuery, ignoreCase = true) ||
                rec.glycemicNote.contains(searchQuery, ignoreCase = true) ||
                rec.ingredients.any { it.contains(searchQuery, ignoreCase = true) }
            (showOnlyAiSaved || selectedFilter == null || matchesGoal) && matchesSearch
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Menús y Recetas Clínicas",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tu enfoque actual: ${activeGoal.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            item {
                VitaliaSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Buscar por ingrediente, salmón, bajo IG...",
                    modifier = Modifier.testTag("recipes_search_bar")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = !showOnlyAiSaved && selectedFilter == null,
                            onClick = {
                                showOnlyAiSaved = false
                                onSelectFilter(null)
                            },
                            label = { Text("Todas") }
                        )
                    }
                    items(NutritionGoal.entries) { goal ->
                        FilterChip(
                            selected = !showOnlyAiSaved && selectedFilter == goal,
                            onClick = {
                                showOnlyAiSaved = false
                                onSelectFilter(goal)
                            },
                            label = { Text(goal.shortLabel) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = showOnlyAiSaved,
                            onClick = { showOnlyAiSaved = true },
                            label = { Text("Mis IA (${customRecipes.size})") }
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { showAiGeneratorSheet = true },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_ai_recipe_generator")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Crear receta personalizada con Gemini IA")
                }
            }

            if (filteredCustom.isNotEmpty()) {
                item {
                    Text(
                        text = "Recetas generadas con IA (${filteredCustom.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(filteredCustom, key = { it.id.ifBlank { it.title } }) { rec ->
                    CustomRecipeCard(
                        recipe = rec,
                        onLogToday = {
                            onLogCustomMeal(
                                rec.title,
                                MealSlot.ALMUERZO,
                                rec.calories,
                                rec.proteinG,
                                rec.carbsG,
                                rec.fatG,
                                rec.fiberG,
                                "Receta IA"
                            )
                        },
                        onAddToShopping = {
                            onAddCustomIngredientsToShopping(rec.ingredients, rec.title)
                        }
                    )
                }
            }

            items(filteredCurated, key = { it.id }) { recipe ->
                CuratedRecipeCard(
                    recipe = recipe,
                    onClick = { selectedRecipe = recipe },
                    onLogToday = { onLogRecipe(recipe) },
                    onAddIngredients = { onAddIngredientsToShopping(recipe) }
                )
            }

            if (filteredCurated.isEmpty() && filteredCustom.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.RestaurantMenu,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No encontramos recetas con ese filtro.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Prueba creando una receta a medida con Gemini IA arriba.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    selectedRecipe?.let { recipe ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedRecipe = null },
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
                    text = "${recipe.goal.shortLabel} · ${recipe.mealSlot.label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = recipe.benefits,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacroBadge("${recipe.calories} kcal", "", MaterialTheme.colorScheme.primary)
                    MacroBadge("P", "${recipe.proteinG}g", ProteinViolet)
                    MacroBadge("C", "${recipe.carbsG}g", MaterialTheme.colorScheme.tertiary)
                    MacroBadge("F", "${recipe.fiberG}g", AmberAccent)
                }
                HorizontalDivider()
                Text("Ingredientes", style = MaterialTheme.typography.titleMedium)
                recipe.ingredients.forEach { ing ->
                    Text(
                        text = "• ${ing.name} — ${ing.quantity}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                HorizontalDivider()
                Text("Preparación (${recipe.prepMinutes} min)", style = MaterialTheme.typography.titleMedium)
                recipe.steps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onAddIngredientsToShopping(recipe)
                            selectedRecipe = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Al súper")
                    }
                    Button(
                        onClick = {
                            onLogRecipe(recipe)
                            selectedRecipe = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Registrar hoy")
                    }
                }
            }
        }
    }

    if (showAiGeneratorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var targetGoal by remember { mutableStateOf(activeGoal) }
        var targetSlot by remember { mutableStateOf(MealSlot.ALMUERZO) }
        var preferences by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = {
                showAiGeneratorSheet = false
                onClearAiRecipe()
            },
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
                    text = "Generador de Recetas IA",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Crea un plato adaptado a tus calorías y condición clínica.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(NutritionGoal.entries) { g ->
                        FilterChip(
                            selected = targetGoal == g,
                            onClick = { targetGoal = g },
                            label = { Text(g.shortLabel) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MealSlot.entries) { s ->
                        FilterChip(
                            selected = targetSlot == s,
                            onClick = { targetSlot = s },
                            label = { Text(s.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = preferences,
                    onValueChange = { preferences = it },
                    label = { Text("Ingredientes o restricciones (ej: sin lácteos, pollo)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onGenerateAiRecipe(targetGoal, targetSlot, preferences) },
                    enabled = aiRecipeState !is UiState.Loading,
                    modifier = Modifier.fillMaxWidth().testTag("generate_ai_recipe_submit")
                ) {
                    if (aiRecipeState is UiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Diseñando receta con Gemini...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generar receta")
                    }
                }

                when (val state = aiRecipeState) {
                    is UiState.Error -> {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is UiState.Success -> {
                        val gen = state.data
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(gen.title, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${gen.calories} kcal · P ${gen.proteinG}g · C ${gen.carbsG}g · G ${gen.fatG}g · Fibra ${gen.fiberG}g",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(gen.glycemicNote, style = MaterialTheme.typography.bodySmall)
                                HorizontalDivider()
                                Text("Ingredientes:", style = MaterialTheme.typography.titleSmall)
                                gen.ingredients.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                Text("Pasos:", style = MaterialTheme.typography.titleSmall)
                                gen.steps.forEachIndexed { i, step ->
                                    Text("${i + 1}. $step", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onSaveAiRecipe(gen, targetGoal) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Guardar")
                                    }
                                    OutlinedButton(
                                        onClick = { onAddCustomIngredientsToShopping(gen.ingredients, gen.title) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Al súper")
                                    }
                                }
                                Button(
                                    onClick = {
                                        onLogCustomMeal(
                                            gen.title,
                                            targetSlot,
                                            gen.calories,
                                            gen.proteinG,
                                            gen.carbsG,
                                            gen.fatG,
                                            gen.fiberG,
                                            "Receta IA"
                                        )
                                        showAiGeneratorSheet = false
                                        onClearAiRecipe()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Registrar comida hoy")
                                }
                            }
                        }
                    }
                    else -> Unit
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun CuratedRecipeCard(
    recipe: CuratedRecipe,
    onClick: () -> Unit,
    onLogToday: () -> Unit,
    onAddIngredients: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${recipe.goal.shortLabel} · ${recipe.mealSlot.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${recipe.prepMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = recipe.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MacroBadge("${recipe.calories} kcal", "", MaterialTheme.colorScheme.primary)
                MacroBadge("P", "${recipe.proteinG}g", ProteinViolet)
                MacroBadge("C", "${recipe.carbsG}g", MaterialTheme.colorScheme.tertiary)
                MacroBadge(recipe.glycemicIndexLabel, "", AmberAccent)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddIngredients,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ingredientes")
                }
                FilledTonalButton(
                    onClick = onLogToday,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Registrar hoy")
                }
            }
        }
    }
}

@Composable
private fun CustomRecipeCard(
    recipe: CustomRecipe,
    onLogToday: () -> Unit,
    onAddToShopping: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Vitalia IA · ${NutritionGoal.fromRaw(recipe.goalCategory).shortLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(recipe.title, style = MaterialTheme.typography.titleLarge)
            Text(recipe.glycemicNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MacroBadge("${recipe.calories} kcal", "", MaterialTheme.colorScheme.primary)
                MacroBadge("P", "${recipe.proteinG}g", ProteinViolet)
                MacroBadge("C", "${recipe.carbsG}g", MaterialTheme.colorScheme.tertiary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAddToShopping, modifier = Modifier.weight(1f)) {
                    Text("Al súper")
                }
                Button(onClick = onLogToday, modifier = Modifier.weight(1f)) {
                    Text("Registrar hoy")
                }
            }
        }
    }
}
