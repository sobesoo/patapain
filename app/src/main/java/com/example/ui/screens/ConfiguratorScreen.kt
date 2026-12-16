package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.json.SavedRecipeRecord
import com.example.domain.AddInIngredient
import com.example.domain.BakingEngine
import com.example.domain.BakingEquipment
import com.example.domain.BakingSurface
import com.example.domain.BreadCategory
import com.example.domain.BreadConfig
import com.example.domain.BreadPreset
import com.example.domain.BreadShape
import com.example.domain.CalculatedRecipe
import com.example.domain.DutchOvenStart
import com.example.domain.FermentationAgent
import com.example.domain.FermentationEnvironment
import com.example.domain.FlourBlendItem
import com.example.domain.FlourCatalogDefaults
import com.example.domain.FlourSpec
import com.example.domain.LeaveningCount
import com.example.domain.OvenHeatMode
import com.example.domain.WaterTempPreference
import com.example.ui.PainLabViewModel
import com.example.ui.components.ChromeSectionCard
import com.example.ui.components.MetricPill
import com.example.ui.theme.CrustGold
import com.example.ui.theme.FermentMint
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ConfiguratorScreen(
    config: BreadConfig,
    recipe: CalculatedRecipe,
    flours: List<FlourSpec>,
    savedRecipes: List<SavedRecipeRecord>,
    viewModel: PainLabViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSavedSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var customRecipeName by remember { mutableStateOf("") }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero summary card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_bread_hero),
                                contentDescription = "Pain artisanal PATAPAIN",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x55161B26),
                                                Color(0xEE161B26)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                                    .align(Alignment.TopEnd),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "PATAPAIN • Simulateur",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    onClick = { showSavedSheet = true },
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("saved_recipes_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Recettes enregistrées",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Recettes (${savedRecipes.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = recipe.recipeName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${recipe.totalDoughWeightG}g de pâte • ${config.agent.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Live metrics row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricPill(
                                label = "Hydratation",
                                value = "${recipe.appliedHydrationPct}%",
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricPill(
                                label = "Eau idéale",
                                value = "${recipe.idealWaterTempC}°C",
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricPill(
                                label = "Cuisson",
                                value = "${recipe.bakeTempC}°C·${recipe.bakeDurationMinutes}m",
                                accentColor = CrustGold,
                                modifier = Modifier.weight(1.15f)
                            )
                        }
                    }
                }
            }

            // ÉTAPE A : Définition du Projet
            item {
                ChromeSectionCard(title = "Définition du projet", stepBadge = "ÉTAPE A") {
                    Text(
                        text = "Type de pain",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BreadPreset.entries.forEach { preset ->
                            val selected = config.preset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectPreset(preset) },
                                label = {
                                    Text(
                                        text = if (preset.category == BreadCategory.COMPOUND) "✦ ${preset.label}" else preset.label
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                    Text(
                        text = config.preset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                    )

                    Text(
                        text = "Ajouts composés (ajuste l'hydratation automatiquement)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AddInIngredient.entries.forEach { addIn ->
                            val active = addIn in config.selectedAddIns
                            FilterChip(
                                selected = active,
                                onClick = { viewModel.toggleAddIn(addIn) },
                                leadingIcon = if (active) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(addIn.label) }
                            )
                        }
                    }
                    if (config.selectedAddIns.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = config.selectedAddIns.joinToString(" • ") { it.note },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Text(
                        text = "Forme & Poids unitaire",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BreadShape.entries.forEach { shape ->
                            FilterChip(
                                selected = config.shape == shape,
                                onClick = { viewModel.selectShape(shape) },
                                label = { Text(shape.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Quantité", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${config.count} × ${config.unitWeightG}g = ${recipe.totalDoughWeightG}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.updateQuantityAndWeight(config.count - 1, config.unitWeightG) },
                                enabled = config.count > 1
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Diminuer la quantité")
                            }
                            Text(
                                text = "${config.count}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily)
                            )
                            IconButton(
                                onClick = { viewModel.updateQuantityAndWeight(config.count + 1, config.unitWeightG) },
                                enabled = config.count < 12
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Augmenter la quantité")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Poids unitaire", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${config.unitWeightG} g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = config.unitWeightG.toFloat(),
                        onValueChange = { viewModel.updateQuantityAndWeight(config.count, it.roundToInt()) },
                        valueRange = config.shape.minWeightG.toFloat()..config.shape.maxWeightG.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }

            // ÉTAPE B : Les Farines (Blend jusqu'à 3 farines)
            item {
                ChromeSectionCard(title = "Blend de farines (jusqu'à 3)", stepBadge = "ÉTAPE B") {
                    FlourBlendBuilder(
                        blend = config.flourBlend,
                        allFlours = flours,
                        onBlendChanged = { viewModel.updateFlourBlend(it) }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hydratation : ${recipe.appliedHydrationPct}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (config.customHydrationOverride) {
                                    "Mode Expert forcé (recommandé : ${recipe.recommendedHydrationPct}%)"
                                } else {
                                    "Calculée automatiquement selon le blend & les ajouts"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Expert", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = config.customHydrationOverride,
                                onCheckedChange = { checked ->
                                    viewModel.setHydrationOverride(checked, recipe.recommendedHydrationPct)
                                }
                            )
                        }
                    }

                    if (config.customHydrationOverride) {
                        Slider(
                            value = config.manualHydrationPct.toFloat(),
                            onValueChange = { viewModel.setHydrationOverride(true, it.roundToInt()) },
                            valueRange = 52f..92f
                        )
                    }
                }
            }

            // ÉTAPE C : Agent de Fermentation
            item {
                ChromeSectionCard(title = "Agent de fermentation", stepBadge = "ÉTAPE C") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FermentationAgent.entries.forEach { agent ->
                            FilterChip(
                                selected = config.agent == agent,
                                onClick = { viewModel.selectAgent(agent) },
                                label = { Text(agent.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Dosage calculé : ${recipe.fermentG} g",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (config.agent.hasPrerequisiteStep) {
                                Text(
                                    text = "Étape préalable ajoutée : ${config.agent.prerequisiteTitle} (${recipe.prefermentFlourG}g farine + ${recipe.prefermentWaterG}g eau)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // ÉTAPE D : L'Eau et la Température (Température de Base)
            item {
                ChromeSectionCard(title = "Eau & Température de base", stepBadge = "ÉTAPE D") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Température cuisine", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${config.ambientTempC.roundToInt()} °C",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = config.ambientTempC.toFloat(),
                        onValueChange = { viewModel.updateTemperatures(it.toDouble(), config.flourTempC, config.waterPreference) },
                        valueRange = 14f..32f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Température farine", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${config.flourTempC.roundToInt()} °C",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = config.flourTempC.toFloat(),
                        onValueChange = { viewModel.updateTemperatures(config.ambientTempC, it.toDouble(), config.waterPreference) },
                        valueRange = 12f..30f
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WaterTempPreference.entries.forEach { pref ->
                            FilterChip(
                                selected = config.waterPreference == pref,
                                onClick = { viewModel.updateTemperatures(config.ambientTempC, config.flourTempC, pref) },
                                label = { Text(pref.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Thermostat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Column {
                                Text(
                                    text = "Eau de coulage idéale : ${recipe.idealWaterTempC}°C",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = recipe.waterTempAdvice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            }

            // ÉTAPE E : Le Scénario de Fermentation
            item {
                ChromeSectionCard(title = "Scénario de fermentation", stepBadge = "ÉTAPE E") {
                    Text(
                        text = "Nombre de levées",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LeaveningCount.entries.forEach { countMode ->
                            FilterChip(
                                selected = config.leaveningCount == countMode,
                                onClick = { viewModel.updateFermentationScenario(leaveningCount = countMode) },
                                label = { Text(countMode.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Environnement de pousse",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FermentationEnvironment.entries.forEach { env ->
                            FilterChip(
                                selected = config.environment == env,
                                onClick = { viewModel.updateFermentationScenario(environment = env) },
                                label = { Text(env.label) }
                            )
                        }
                    }
                    Text(
                        text = config.environment.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    if (config.environment == FermentationEnvironment.COLD_RETARD) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Blocage au froid (4°C)", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${config.fridgeHours} h",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Slider(
                            value = config.fridgeHours.toFloat(),
                            onValueChange = { viewModel.updateFermentationScenario(fridgeHours = it.roundToInt()) },
                            valueRange = 12f..18f
                        )
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        viewModel.updateFermentationScenario(nextDayHour = h, nextDayMinute = m)
                                    },
                                    config.nextDayBakeHour,
                                    config.nextDayBakeMinute,
                                    true
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Cuisson souhaitée demain : %02d:%02d".format(
                                    config.nextDayBakeHour,
                                    config.nextDayBakeMinute
                                )
                            )
                        }
                    }
                }
            }

            // ÉTAPE F : Le Mode de Cuisson
            item {
                ChromeSectionCard(title = "Mode de cuisson", stepBadge = "ÉTAPE F") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BakingEquipment.entries.forEach { equip ->
                            FilterChip(
                                selected = config.equipment == equip,
                                onClick = { viewModel.updateBakingEquipment(equipment = equip) },
                                label = { Text(equip.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    when (config.equipment) {
                        BakingEquipment.TRADITIONAL_OVEN -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OvenHeatMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = config.ovenHeatMode == mode,
                                        onClick = { viewModel.updateBakingEquipment(heatMode = mode) },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BakingSurface.entries.forEach { surf ->
                                    FilterChip(
                                        selected = config.bakingSurface == surf,
                                        onClick = { viewModel.updateBakingEquipment(surface = surf) },
                                        label = { Text(surf.label) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Coup de buée (lèchefrite)", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = config.useSteamTray,
                                    onCheckedChange = { viewModel.updateBakingEquipment(useSteam = it) }
                                )
                            }
                        }
                        BakingEquipment.DUTCH_OVEN -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DutchOvenStart.entries.forEach { startMode ->
                                    FilterChip(
                                        selected = config.dutchOvenStart == startMode,
                                        onClick = { viewModel.updateBakingEquipment(dutchOvenStart = startMode) },
                                        label = { Text(startMode.label) }
                                    )
                                }
                            }
                        }
                        BakingEquipment.AIR_FRYER -> {
                            if (!config.shape.suitableForAirFryer) {
                                Text(
                                    text = "Astuce : passez en « Petits pains individuels » ou « Pain moulé » pour adapter la taille au panier.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrustGold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = recipe.equipmentNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Rétroplanning Inversé
            item {
                ChromeSectionCard(title = "Rétroplanning inversé", icon = Icons.Filled.Schedule) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("« Je veux manger mon pain à… »", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Remonte automatiquement pétrissage, pointage, cuisson et ressuyage",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.useReverseTimeline,
                            onCheckedChange = { enabled ->
                                viewModel.updateReverseTimeline(enabled, config.targetTastingMillis)
                            }
                        )
                    }

                    if (config.useReverseTimeline) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val cal = Calendar.getInstance().apply {
                                        timeInMillis = config.targetTastingMillis
                                    }
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            val updated = Calendar.getInstance().apply {
                                                timeInMillis = config.targetTastingMillis
                                                set(Calendar.HOUR_OF_DAY, hour)
                                                set(Calendar.MINUTE, minute)
                                            }
                                            viewModel.updateReverseTimeline(true, updated.timeInMillis)
                                        },
                                        cal.get(Calendar.HOUR_OF_DAY),
                                        cal.get(Calendar.MINUTE),
                                        true
                                    ).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Heure : ${BakingEngine.formatTimeOnly(config.targetTastingMillis)}")
                            }
                            OutlinedButton(
                                onClick = {
                                    val plusDay = config.targetTastingMillis + 24 * 3600_000L
                                    viewModel.updateReverseTimeline(true, plusDay)
                                }
                            ) {
                                Text("+1 jour")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(
                                text = recipe.startTimeBanner,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = recipe.tastingTimeBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }

            // Formule Boulangère & Actions
            item {
                ChromeSectionCard(title = "Recette sur mesure (${recipe.totalDoughWeightG}g)") {
                    recipe.ingredients.forEach { ing ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ing.name, style = MaterialTheme.typography.bodyMedium)
                                if (ing.note.isNotBlank()) {
                                    Text(
                                        ing.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${ing.bakerPct.roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (ing.grams % 1.0 == 0.0) "${ing.grams.toInt()} g" else "%.1f g".format(ing.grams),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = FermentMint
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                customRecipeName = recipe.recipeName
                                showSaveDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_recipe_button")
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sauvegarder")
                        }
                        Button(
                            onClick = { viewModel.launchLiveCooking() },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("launch_live_cooking_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lancer en cuisine")
                        }
                    }
                }
            }
        }
    }

    // Save Recipe Modal
    if (showSaveDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Enregistrer la recette") },
            text = {
                OutlinedTextField(
                    value = customRecipeName,
                    onValueChange = { customRecipeName = it },
                    label = { Text("Nom de votre recette") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCurrentRecipe(customRecipeName)
                    showSaveDialog = false
                }) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Annuler") }
            }
        )
    }

    // Saved Recipes Sheet
    if (showSavedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSavedSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Recettes enregistrées", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Stockées dans patapain_database.json",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (savedRecipes.isEmpty()) {
                    Text(
                        "Aucune recette sauvegardée pour l'instant. Configurez votre pain et appuyez sur Sauvegarder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 24.dp)
                    ) {
                        items(savedRecipes, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.loadSavedConfig(item)
                                        showSavedSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            item.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteSavedRecipe(item.id) }) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Supprimer",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlourBlendBuilder(
    blend: List<FlourBlendItem>,
    allFlours: List<FlourSpec>,
    onBlendChanged: (List<FlourBlendItem>) -> Unit
) {
    val availableFlours = allFlours.ifEmpty { FlourCatalogDefaults.allFlours }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blend.forEachIndexed { index, slot ->
            val spec = availableFlours.firstOrNull { it.id == slot.flourId } ?: availableFlours.first()
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Farine ${index + 1} : ${spec.name}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${slot.percentage}%",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (blend.size > 1) {
                            IconButton(
                                onClick = {
                                    val filtered = blend.filterIndexed { i, _ -> i != index }
                                    onBlendChanged(rebalanceTo100(filtered))
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Retirer farine", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableFlours.forEach { flourOption ->
                            FilterChip(
                                selected = flourOption.id == slot.flourId,
                                onClick = {
                                    val updated = blend.mapIndexed { i, item ->
                                        if (i == index) item.copy(flourId = flourOption.id) else item
                                    }
                                    onBlendChanged(updated)
                                },
                                label = { Text(flourOption.code) }
                            )
                        }
                    }
                    if (blend.size > 1) {
                        Slider(
                            value = slot.percentage.toFloat(),
                            onValueChange = { newPct ->
                                val clamped = newPct.roundToInt().coerceIn(5, 90)
                                val updated = updateSlotPercentage(blend, index, clamped)
                                onBlendChanged(updated)
                            },
                            valueRange = 5f..90f
                        )
                    }
                }
            }
        }

        if (blend.size < 3) {
            OutlinedButton(
                onClick = {
                    val usedIds = blend.map { it.flourId }.toSet()
                    val nextFlour = availableFlours.firstOrNull { it.id !in usedIds } ?: availableFlours.first()
                    val updated = rebalanceTo100(blend + FlourBlendItem(nextFlour.id, 15))
                    onBlendChanged(updated)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ajouter une farine au blend (${blend.size}/3)")
            }
        }
    }
}

private fun updateSlotPercentage(
    blend: List<FlourBlendItem>,
    changedIndex: Int,
    newPct: Int
): List<FlourBlendItem> {
    if (blend.size <= 1) return listOf(blend.first().copy(percentage = 100))
    val remaining = 100 - newPct
    val othersSum = blend.filterIndexed { i, _ -> i != changedIndex }.sumOf { it.percentage }.coerceAtLeast(1)
    val mutable = blend.mapIndexed { i, item ->
        if (i == changedIndex) item.copy(percentage = newPct)
        else {
            val scaled = ((item.percentage.toDouble() / othersSum) * remaining).roundToInt().coerceAtLeast(1)
            item.copy(percentage = scaled)
        }
    }.toMutableList()
    // Fix rounding drift on last non-changed slot
    val drift = 100 - mutable.sumOf { it.percentage }
    val fixIdx = mutable.indices.lastOrNull { it != changedIndex } ?: 0
    mutable[fixIdx] = mutable[fixIdx].copy(percentage = (mutable[fixIdx].percentage + drift).coerceAtLeast(1))
    return mutable
}

private fun rebalanceTo100(blend: List<FlourBlendItem>): List<FlourBlendItem> {
    if (blend.isEmpty()) return listOf(FlourBlendItem("t65", 100))
    val total = blend.sumOf { it.percentage }.coerceAtLeast(1)
    val scaled = blend.map {
        it.copy(percentage = ((it.percentage.toDouble() / total) * 100.0).roundToInt().coerceAtLeast(5))
    }.toMutableList()
    val drift = 100 - scaled.sumOf { it.percentage }
    scaled[0] = scaled[0].copy(percentage = (scaled[0].percentage + drift).coerceAtLeast(5))
    return scaled
}
