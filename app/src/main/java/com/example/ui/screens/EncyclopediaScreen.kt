package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.BakingEngine
import com.example.domain.FermentationAgent
import com.example.domain.FlourSpec
import com.example.domain.WaterTempPreference
import com.example.ui.components.ChromeSectionCard
import com.example.ui.components.MetricPill
import com.example.ui.theme.CrustGold
import com.example.ui.theme.FermentMint
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

private enum class EncyclopediaMode(val label: String) {
    FLOURS("Fiches Farines"),
    YEAST_CONVERTER("Convertisseur Levure"),
    BASE_TEMP("Température de Base"),
    BAKER_RATIOS("Ratios Boulangers")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncyclopediaScreen(
    flours: List<FlourSpec>,
    onOpenJsonPreview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(EncyclopediaMode.FLOURS) }
    var searchQuery by remember { mutableStateOf("") }

    // Yeast converter state
    var yeastInputText by remember { mutableStateOf("10") }
    var selectedSourceAgent by remember { mutableStateOf(FermentationAgent.LEVURE_FRAICHE) }

    // Base Temp calculator state
    var baseTemp by remember { mutableDoubleStateOf(60.0) }
    var kitchenTemp by remember { mutableDoubleStateOf(21.0) }
    var flourTemp by remember { mutableDoubleStateOf(20.0) }
    var frictionTemp by remember { mutableDoubleStateOf(4.0) }

    // Ratios state
    var flourGramsInput by remember { mutableStateOf("500") }
    var hydrationPct by remember { mutableIntStateOf(72) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Encyclopédie & Calculateurs", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EncyclopediaMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) }
                        )
                    }
                }
            }

            when (mode) {
                EncyclopediaMode.FLOURS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Base : assets/patapain_database.json",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(onClick = onOpenJsonPreview) {
                                Icon(Icons.Filled.Code, contentDescription = null)
                                Text("  Voir *.json")
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            label = { Text("Rechercher une farine (T65, Seigle, Épeautre…)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val filtered = flours.filter {
                        searchQuery.isBlank() ||
                            it.name.contains(searchQuery, ignoreCase = true) ||
                            it.code.contains(searchQuery, ignoreCase = true) ||
                            it.flavorProfile.contains(searchQuery, ignoreCase = true)
                    }

                    items(filtered, key = { it.id }) { flour ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(flour.name, style = MaterialTheme.typography.titleMedium)
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Hydr. ${flour.recommendedHydrationPct}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MetricPill("Protéines", "${flour.proteinPct}%", modifier = Modifier.weight(1f))
                                    MetricPill("Cendres", "${flour.ashPct}%", modifier = Modifier.weight(1f))
                                    MetricPill("Force W", flour.wIndex, accentColor = CrustGold, modifier = Modifier.weight(1.2f))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Profil : ${flour.flavorProfile}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = flour.usageTips,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                EncyclopediaMode.YEAST_CONVERTER -> {
                    item {
                        ChromeSectionCard(title = "Convertisseur Levure & Levain") {
                            OutlinedTextField(
                                value = yeastInputText,
                                onValueChange = { yeastInputText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Quantité connue (en grammes)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    FermentationAgent.LEVURE_FRAICHE,
                                    FermentationAgent.LEVURE_SECHE_ACTIVE,
                                    FermentationAgent.LEVURE_INSTANTANEE,
                                    FermentationAgent.LEVAIN_LIQUIDE,
                                    FermentationAgent.LEVAIN_DUR
                                ).forEach { agent ->
                                    FilterChip(
                                        selected = selectedSourceAgent == agent,
                                        onClick = { selectedSourceAgent = agent },
                                        label = { Text(agent.label) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            val inputG = yeastInputText.toDoubleOrNull() ?: 0.0
                            val freshEq = BakingEngine.convertToFreshEquivalent(selectedSourceAgent, inputG)
                            val converted = BakingEngine.convertYeastFromFresh(freshEq)

                            ConversionRow("Levure fraîche (cube)", "${converted.freshYeastG} g")
                            ConversionRow("Levure sèche active", "${converted.activeDryYeastG} g")
                            ConversionRow("Levure sèche instantanée", "${converted.instantDryYeastG} g")
                            ConversionRow("Levain liquide (100%)", "${converted.liquidLevainG} g")
                            ConversionRow("Levain dur (50%)", "${converted.stiffLevainG} g")
                        }
                    }
                }

                EncyclopediaMode.BASE_TEMP -> {
                    item {
                        ChromeSectionCard(title = "Règle de la Température de Base") {
                            Text(
                                text = "TB = T° Eau + T° Ambiante + T° Farine + Échauffement",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            SliderRow("Température de Base (TB)", baseTemp, 50f..70f) { baseTemp = it }
                            SliderRow("Température cuisine", kitchenTemp, 12f..34f) { kitchenTemp = it }
                            SliderRow("Température farine", flourTemp, 12f..32f) { flourTemp = it }
                            SliderRow("Échauffement pétrissage", frictionTemp, 0f..12f) { frictionTemp = it }

                            val (waterC, advice) = BakingEngine.calculateWaterTemperature(
                                baseTemp = baseTemp,
                                ambientTempC = kitchenTemp,
                                flourTempC = flourTemp,
                                frictionOffsetC = frictionTemp,
                                preference = WaterTempPreference.AUTO
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text(
                                        text = "Eau de coulage idéale : ${waterC}°C",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = advice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                    }
                }

                EncyclopediaMode.BAKER_RATIOS -> {
                    item {
                        ChromeSectionCard(title = "Calculateur de Ratios Boulangers") {
                            OutlinedTextField(
                                value = flourGramsInput,
                                onValueChange = { flourGramsInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Poids total de farine (g) — Base 100%") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Taux d'hydratation", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "$hydrationPct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = hydrationPct.toFloat(),
                                onValueChange = { hydrationPct = it.roundToInt() },
                                valueRange = 55f..90f
                            )

                            val flourG = (flourGramsInput.toIntOrNull() ?: 500).coerceAtLeast(50)
                            val waterG = (flourG * hydrationPct / 100.0).roundToInt()
                            val saltG = ((flourG * 0.02) * 10.0).roundToInt() / 10.0
                            val freshYeastG = ((flourG * 0.014) * 10.0).roundToInt() / 10.0
                            val levainG = (flourG * 0.20).roundToInt()
                            val totalDough = (flourG + waterG + saltG).roundToInt()

                            ConversionRow("Farine (100%)", "$flourG g")
                            ConversionRow("Eau ($hydrationPct%)", "$waterG g")
                            ConversionRow("Sel (2%)", "$saltG g")
                            ConversionRow("Levure fraîche (1,4%)", "$freshYeastG g")
                            ConversionRow("ou Levain liquide (20%)", "$levainG g")
                            ConversionRow("Poids total pâte (hors ferment)", "$totalDough g")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversionRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = FermentMint
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

@Composable
private fun SliderRow(
    label: String,
    value: Double,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Double) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            "${value.roundToInt()} °C",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.roundToInt().toDouble()) },
        valueRange = range
    )
}
