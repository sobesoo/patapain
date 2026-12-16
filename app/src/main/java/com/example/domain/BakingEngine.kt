package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

object BakingEngine {

    private val frDateTimeFormat = SimpleDateFormat("EEE HH:mm", Locale.FRANCE)
    private val frTimeOnlyFormat = SimpleDateFormat("HH:mm", Locale.FRANCE)

    fun formatDayTime(millis: Long): String {
        return frDateTimeFormat.format(Date(millis)).replaceFirstChar { it.lowercase(Locale.FRANCE) }
    }

    fun formatTimeOnly(millis: Long): String {
        return frTimeOnlyFormat.format(Date(millis))
    }

    /**
     * Arrhenius-inspired fermentation rate multiplier relative to 24°C baseline.
     */
    fun fermentationRateFactor(tempC: Double): Double {
        val clamped = tempC.coerceIn(2.0, 34.0)
        return 2.0.pow((clamped - 24.0) / 8.5)
    }

    /**
     * Rule of Base Temperature (Température de Base):
     * T_eau = T_base - T_ambiante - T_farine - T_échauffement
     */
    fun calculateWaterTemperature(
        baseTemp: Double,
        ambientTempC: Double,
        flourTempC: Double,
        frictionOffsetC: Double = 4.0,
        preference: WaterTempPreference = WaterTempPreference.AUTO
    ): Pair<Int, String> {
        val raw = baseTemp - ambientTempC - flourTempC - frictionOffsetC + preference.deltaC
        val rounded = raw.roundToInt().coerceIn(4, 45)
        val advice = when {
            raw < 8.0 -> "Eau très fraîche (${rounded}°C) — ajoutez quelques glaçons pour éviter le sur-échauffement."
            raw > 36.0 -> "Eau chaude (${rounded}°C) — ne dépassez pas 38°C au contact de la levure."
            else -> "Utilisez une eau à ${rounded}°C pour obtenir une pâte à 24–25°C en fin de pétrissage."
        }
        return rounded to advice
    }

    fun calculateRecommendedHydration(
        blend: List<FlourBlendItem>,
        addIns: Set<AddInIngredient>
    ): Int {
        val totalPct = blend.sumOf { it.percentage }.coerceAtLeast(1)
        val flourWeighted = blend.sumOf { item ->
            val spec = FlourCatalogDefaults.byId(item.flourId)
            spec.recommendedHydrationPct * (item.percentage.toDouble() / totalPct)
        }
        val addInDelta = addIns.sumOf { it.waterDeltaPct }
        return (flourWeighted + addInDelta).roundToInt().coerceIn(55, 95)
    }

    fun calculateRecipe(config: BreadConfig, nowMillis: Long = System.currentTimeMillis()): CalculatedRecipe {
        val totalDoughTargetG = (config.count * config.unitWeightG).coerceAtLeast(150)

        // Normalized blend
        val sumPct = config.flourBlend.sumOf { it.percentage }.coerceAtLeast(1)
        val normalizedBlend = config.flourBlend.map {
            it.copy(percentage = ((it.percentage.toDouble() / sumPct) * 100.0).roundToInt())
        }

        val recommendedHydration = calculateRecommendedHydration(normalizedBlend, config.selectedAddIns)
        val appliedHydration = if (config.customHydrationOverride) {
            config.manualHydrationPct.coerceIn(50, 95)
        } else {
            recommendedHydration
        }

        // Effective fermentation temperature & rate factor
        val effectiveFermentTempC = when (config.environment) {
            FermentationEnvironment.AMBIENT -> config.ambientTempC
            FermentationEnvironment.PROOFER -> 27.0
            FermentationEnvironment.COLD_RETARD -> 4.0
        }
        val rate = fermentationRateFactor(effectiveFermentTempC)

        // Yeast/starter dosage adjusted by scenario & environment
        val baseAgentPct = config.agent.defaultPctOfFlour
        val adjustedAgentPct = when (config.environment) {
            FermentationEnvironment.COLD_RETARD -> {
                // Slow cold ferment needs much less yeast or balanced starter
                when (config.agent.category) {
                    FermentationCategory.YEAST -> (baseAgentPct * 0.45).coerceAtLeast(0.18)
                    FermentationCategory.SOURDOUGH -> (baseAgentPct * 0.85).coerceAtLeast(12.0)
                    FermentationCategory.PREFERMENT -> baseAgentPct
                }
            }
            FermentationEnvironment.PROOFER -> {
                when (config.agent.category) {
                    FermentationCategory.YEAST -> baseAgentPct * 0.85
                    else -> baseAgentPct
                }
            }
            FermentationEnvironment.AMBIENT -> {
                val factor = (1.0 / rate).coerceIn(0.65, 1.45)
                if (config.agent.category == FermentationCategory.YEAST) baseAgentPct * factor else baseAgentPct
            }
        }

        val saltPct = config.preset.saltPct
        val fatPct = config.preset.extraFatPct
        val sugarPct = config.preset.extraSugarPct
        val addInsPct = config.selectedAddIns.sumOf { it.pctOfFlour }

        // Baker's math: Total Dough = Flour * (1 + hydration + salt + agent + fat + sugar + addIns)
        val totalBakerFactor = 1.0 +
            (appliedHydration / 100.0) +
            (saltPct / 100.0) +
            (if (config.agent.category == FermentationCategory.YEAST) adjustedAgentPct / 100.0 else 0.0) +
            (fatPct / 100.0) +
            (sugarPct / 100.0) +
            (addInsPct / 100.0)

        val totalFlourG = (totalDoughTargetG / totalBakerFactor).roundToInt().coerceAtLeast(100)
        val totalWaterG = (totalFlourG * (appliedHydration / 100.0)).roundToInt()
        val saltG = ((totalFlourG * (saltPct / 100.0)) * 10.0).roundToInt() / 10.0

        // Preferment vs final mix split
        var prefermentFlourG = 0
        var prefermentWaterG = 0
        val fermentDisplayG: Double

        if (config.agent.category == FermentationCategory.PREFERMENT) {
            prefermentFlourG = (totalFlourG * (adjustedAgentPct / 100.0)).roundToInt()
            prefermentWaterG = (prefermentFlourG * (config.agent.hydrationPct / 100.0)).roundToInt()
            fermentDisplayG = (prefermentFlourG + prefermentWaterG).toDouble()
        } else {
            fermentDisplayG = ((totalFlourG * (adjustedAgentPct / 100.0)) * 10.0).roundToInt() / 10.0
        }

        val finalMixFlourG = (totalFlourG - prefermentFlourG).coerceAtLeast(0)
        val finalMixWaterG = (totalWaterG - prefermentWaterG).coerceAtLeast(0)

        // Base Temp calculation
        val blendBaseOffset = normalizedBlend.sumOf { item ->
            FlourCatalogDefaults.byId(item.flourId).baseTempOffset * (item.percentage / 100.0)
        }
        val effectiveBaseTemp = config.preset.baseTemp + blendBaseOffset
        val frictionC = if (config.waterPreference == WaterTempPreference.FROIDE) 6.0 else 4.0
        val (idealWaterTempC, waterAdvice) = calculateWaterTemperature(
            baseTemp = effectiveBaseTemp,
            ambientTempC = config.ambientTempC,
            flourTempC = config.flourTempC,
            frictionOffsetC = frictionC,
            preference = config.waterPreference
        )

        // Baking Temp & Duration based on shape + equipment
        val weightRatio = (config.unitWeightG.toDouble() / config.shape.defaultUnitWeightG.toDouble()).pow(0.32)
        var bakeTempC = config.shape.baseBakeTempC
        var bakeMinutes = (config.shape.baseBakeMinutes * weightRatio).roundToInt().coerceIn(12, 65)

        val equipmentNotes = when (config.equipment) {
            BakingEquipment.TRADITIONAL_OVEN -> {
                bakeTempC += config.ovenHeatMode.tempAdjustC
                bakeMinutes += config.bakingSurface.bakeMinutesDelta
                val steamNote = if (config.useSteamTray) "avec coup de buée (lèchefrite)" else "sans buée"
                "${config.ovenHeatMode.label} sur ${config.bakingSurface.label.lowercase()} $steamNote."
            }
            BakingEquipment.DUTCH_OVEN -> {
                bakeMinutes += config.dutchOvenStart.bakeMinutesDelta
                bakeTempC = (bakeTempC + 5).coerceAtMost(255)
                if (config.dutchOvenStart == DutchOvenStart.COLD_START) {
                    "Cocotte démarrage à froid : enfournez dans four froid, retirez le couvercle après ${(bakeMinutes * 0.6).roundToInt()} min."
                } else {
                    "Cocotte préchauffée : cuisez couvert ${(bakeMinutes * 0.55).roundToInt()} min, puis découvert pour dorer."
                }
            }
            BakingEquipment.AIR_FRYER -> {
                bakeTempC = (bakeTempC - 20).coerceIn(165, 205)
                bakeMinutes = (bakeMinutes * 0.85).roundToInt().coerceIn(12, 42)
                "Mode Air Fryer (-20°C) : format adapté au panier, retournez le pain à mi-cuisson."
            }
        }

        // Ingredients list
        val ingredients = mutableListOf<IngredientLine>()
        normalizedBlend.forEach { slot ->
            val spec = FlourCatalogDefaults.byId(slot.flourId)
            val grams = (totalFlourG * (slot.percentage / 100.0)).roundToInt()
            ingredients += IngredientLine(
                name = spec.name,
                grams = grams.toDouble(),
                bakerPct = slot.percentage.toDouble(),
                note = if (prefermentFlourG > 0 && slot == normalizedBlend.first()) {
                    "dont ${prefermentFlourG}g dans ${config.agent.label}"
                } else ""
            )
        }
        ingredients += IngredientLine(
            name = "Eau de coulage (${idealWaterTempC}°C)",
            grams = totalWaterG.toDouble(),
            bakerPct = appliedHydration.toDouble(),
            note = if (prefermentWaterG > 0) "dont ${prefermentWaterG}g en pré-ferment" else ""
        )
        ingredients += IngredientLine(
            name = "Sel fin",
            grams = saltG,
            bakerPct = saltPct
        )
        ingredients += IngredientLine(
            name = config.agent.label,
            grams = fermentDisplayG,
            bakerPct = ((adjustedAgentPct * 10.0).roundToInt() / 10.0),
            note = if (config.agent.category == FermentationCategory.PREFERMENT) {
                "${prefermentFlourG}g farine + ${prefermentWaterG}g eau + 1g levure"
            } else ""
        )
        if (fatPct > 0) {
            ingredients += IngredientLine("Beurre doux", (totalFlourG * fatPct / 100.0).roundToInt().toDouble(), fatPct)
        }
        if (sugarPct > 0) {
            ingredients += IngredientLine("Sucre / Miel", (totalFlourG * sugarPct / 100.0).roundToInt().toDouble(), sugarPct)
        }
        config.selectedAddIns.forEach { addIn ->
            ingredients += IngredientLine(
                name = addIn.label,
                grams = (totalFlourG * addIn.pctOfFlour / 100.0).roundToInt().toDouble(),
                bakerPct = addIn.pctOfFlour,
                note = "À incorporer en fin de pétrissage"
            )
        }

        // Fermentation durations
        val isSourdough = config.agent.category == FermentationCategory.SOURDOUGH
        val baseBulkMin = if (isSourdough) 195 else 90
        val bulkMinutes = when (config.leaveningCount) {
            LeaveningCount.SINGLE_RISE -> 15 // simple détente
            LeaveningCount.DOUBLE_RISE -> when (config.environment) {
                FermentationEnvironment.AMBIENT -> (baseBulkMin / rate).roundToInt().coerceIn(55, 260)
                FermentationEnvironment.PROOFER -> (baseBulkMin * 0.72).roundToInt()
                FermentationEnvironment.COLD_RETARD -> 90 // initial warm bulk before cold retard
            }
        }

        val proofMinutes = when (config.environment) {
            FermentationEnvironment.COLD_RETARD -> config.fridgeHours * 60
            FermentationEnvironment.PROOFER -> if (isSourdough) 90 else 40
            FermentationEnvironment.AMBIENT -> {
                val baseProof = if (isSourdough) 115 else 55
                val directExtra = if (config.leaveningCount == LeaveningCount.SINGLE_RISE) 25 else 0
                ((baseProof + directExtra) / rate).roundToInt().coerceIn(35, 180)
            }
        }

        val preheatMinutes = when (config.equipment) {
            BakingEquipment.TRADITIONAL_OVEN -> when (config.bakingSurface) {
                BakingSurface.PIZZA_STONE -> 40
                BakingSurface.BAKING_STEEL -> 35
                BakingSurface.BAKING_SHEET -> 25
            }
            BakingEquipment.DUTCH_OVEN -> config.dutchOvenStart.preheatDelta
            BakingEquipment.AIR_FRYER -> 5
        }

        val coolingMinutes = (35 * weightRatio).roundToInt().coerceIn(20, 60)

        // Build raw steps list (duration + content)
        data class RawStep(
            val title: String,
            val description: String,
            val durationMin: Int,
            val tempC: Int? = null,
            val gesture: GestureType,
            val critical: Boolean = false,
            val tip: String
        )

        val rawSteps = mutableListOf<RawStep>()

        if (config.agent.hasPrerequisiteStep) {
            rawSteps += RawStep(
                title = config.agent.prerequisiteTitle,
                description = "Mélangez ${prefermentFlourG}g de farine, ${prefermentWaterG}g d'eau et 1g de levure fraîche (ou 0,4g sèche). Couvrez et laissez maturer.",
                durationMin = config.agent.prerequisiteLeadHours * 60,
                tempC = 21,
                gesture = GestureType.PREFERMENT,
                critical = true,
                tip = "Le mélange doit buller et former un dôme léger avant le pétrissage."
            )
        }

        if (appliedHydration >= 68 || config.selectedAddIns.isNotEmpty() || isSourdough) {
            rawSteps += RawStep(
                title = "Autolyse (hydratation)",
                description = "Mélangez ${finalMixFlourG}g de farine avec ${finalMixWaterG}g d'eau à ${idealWaterTempC}°C sans sel ni ferment. Couvrez.",
                durationMin = 35,
                tempC = config.ambientTempC.roundToInt(),
                gesture = GestureType.AUTOLYSE,
                critical = false,
                tip = "L'autolyse détend le réseau de gluten et réduit le pétrissage de moitié."
            )
        }

        rawSteps += RawStep(
            title = "Frasage & Pétrissage",
            description = "Incorporez ${saltG}g de sel et ${fermentDisplayG}g de ${config.agent.label.lowercase()}." +
                if (config.selectedAddIns.isNotEmpty()) " Ajoutez les garnitures en toute fin de pétrissage." else "",
            durationMin = 12,
            tempC = 24,
            gesture = GestureType.FRASAGE,
            critical = false,
            tip = "La pâte doit se décoller des parois et rester souple, autour de 24–25°C."
        )

        if (config.leaveningCount == LeaveningCount.DOUBLE_RISE) {
            val foldInterval = (bulkMinutes / 3).coerceAtLeast(20)
            rawSteps += RawStep(
                title = "Pointage & Rabats (1/2)",
                description = "Première partie de la pousse en masse. Effectuez 1 série de 4 rabats (Stretch & Fold) après $foldInterval min.",
                durationMin = foldInterval,
                tempC = if (config.environment == FermentationEnvironment.PROOFER) 27 else config.ambientTempC.roundToInt(),
                gesture = GestureType.STRETCH_AND_FOLD,
                critical = true,
                tip = "C'est l'heure de faire un rabat sur la pâte pour structurer le gluten."
            )
            rawSteps += RawStep(
                title = "Pointage final en masse",
                description = "Effectuez un dernier rabat puis laissez la pâte gonfler (+40 à +60% de volume) sans la brusquer.",
                durationMin = (bulkMinutes - foldInterval).coerceAtLeast(25),
                tempC = if (config.environment == FermentationEnvironment.PROOFER) 27 else config.ambientTempC.roundToInt(),
                gesture = GestureType.STRETCH_AND_FOLD,
                critical = false,
                tip = "Des bulles en surface et une texture tremblotante indiquent un pointage réussi."
            )
        }

        rawSteps += RawStep(
            title = "Division, Boulage & Détente",
            description = "Divisez en ${config.count} pâton(s) d'environ ${config.unitWeightG}g. Boulez sans écraser les bulles et laissez détendre.",
            durationMin = 15,
            gesture = GestureType.BOULAGE,
            critical = false,
            tip = "Ne farinez pas excessivement le plan de travail pour garder de l'adhérence."
        )

        rawSteps += RawStep(
            title = "Façonnage (${config.shape.label})",
            description = "Façonnez délicatement en ${config.shape.label.lowercase()} et placez en banneton ou sur couche farinée.",
            durationMin = 10,
            gesture = GestureType.FACONNAGE,
            critical = false,
            tip = "Soudez bien la clé pour éviter qu'elle ne s'ouvre de façon incontrôlée."
        )

        if (config.environment == FermentationEnvironment.COLD_RETARD) {
            rawSteps += RawStep(
                title = "Blocage au froid (4°C)",
                description = "Placez les pâtons couverts au réfrigérateur à 4°C pour une maturation aromatique lente.",
                durationMin = proofMinutes,
                tempC = 4,
                gesture = GestureType.STRETCH_AND_FOLD,
                critical = true,
                tip = "La pâte froide sera beaucoup plus facile à scarifier juste avant d'enfourner."
            )
        } else {
            rawSteps += RawStep(
                title = "Apprêt (levée finale)",
                description = "Laissez lever à couvert jusqu'à ce que l'empreinte du doigt remonte lentement.",
                durationMin = proofMinutes,
                tempC = if (config.environment == FermentationEnvironment.PROOFER) 27 else config.ambientTempC.roundToInt(),
                gesture = GestureType.FACONNAGE,
                critical = true,
                tip = "Test du doigt : la pâte doit reprendre sa forme en 2–3 secondes."
            )
        }

        if (preheatMinutes > 0) {
            rawSteps += RawStep(
                title = "Préchauffage à ${bakeTempC}°C",
                description = when (config.equipment) {
                    BakingEquipment.TRADITIONAL_OVEN -> "Allumez le four à ${bakeTempC}°C (${config.ovenHeatMode.label}) avec ${config.bakingSurface.label.lowercase()}" +
                        if (config.useSteamTray) " et une lèchefrite vide en bas." else "."
                    BakingEquipment.DUTCH_OVEN -> "Préchauffez le four et la cocotte vide couvercle posé à ${bakeTempC}°C."
                    BakingEquipment.AIR_FRYER -> "Préchauffez le panier de l'Air Fryer à ${bakeTempC}°C."
                },
                durationMin = preheatMinutes,
                tempC = bakeTempC,
                gesture = GestureType.BAKING,
                critical = true,
                tip = "Allumez le four maintenant pour que la sole accumule un maximum de chaleur."
            )
        }

        rawSteps += RawStep(
            title = "Scarification (Grignage)",
            description = "Farinez légèrement le dessus, incisez d'un geste franc à 45° et enfournez immédiatement.",
            durationMin = 4,
            gesture = GestureType.SCARIFICATION,
            critical = false,
            tip = "La lame doit glisser à 30–45° sous la peau de la pâte pour créer une belle grigne."
        )

        val midBakeMin = (bakeMinutes * 0.55).roundToInt().coerceAtLeast(8)
        val restBakeMin = (bakeMinutes - midBakeMin).coerceAtLeast(5)

        when (config.equipment) {
            BakingEquipment.DUTCH_OVEN -> {
                rawSteps += RawStep(
                    title = "Cuisson sous couvercle",
                    description = "Enfournez cocotte fermée à ${bakeTempC}°C pour développer le volume grâce à l'humidité naturelle.",
                    durationMin = midBakeMin,
                    tempC = bakeTempC,
                    gesture = GestureType.BAKING,
                    critical = true,
                    tip = "N'ouvrez pas le couvercle avant la sonnerie !"
                )
                rawSteps += RawStep(
                    title = "Cuisson découvert (dorage)",
                    description = "Enlevez le couvercle de la cocotte et poursuivez la cuisson pour caraméliser la croûte.",
                    durationMin = restBakeMin,
                    tempC = (bakeTempC - 15).coerceAtLeast(190),
                    gesture = GestureType.BAKING,
                    critical = true,
                    tip = "Enlevez le couvercle maintenant pour obtenir une croûte fine et croustillante."
                )
            }
            BakingEquipment.AIR_FRYER -> {
                rawSteps += RawStep(
                    title = "Cuisson Air Fryer (Face 1)",
                    description = "Cuisez dans le panier à ${bakeTempC}°C pendant $midBakeMin min.",
                    durationMin = midBakeMin,
                    tempC = bakeTempC,
                    gesture = GestureType.BAKING,
                    critical = true,
                    tip = "Surveillez la coloration sur la fin de cette première phase."
                )
                rawSteps += RawStep(
                    title = "Retournement & Finition",
                    description = "Retournez délicatement le pain dans le panier et terminez la cuisson $restBakeMin min.",
                    durationMin = restBakeMin,
                    tempC = bakeTempC,
                    gesture = GestureType.BAKING,
                    critical = true,
                    tip = "Le dessous doit sonner creux une fois cuit."
                )
            }
            BakingEquipment.TRADITIONAL_OVEN -> {
                rawSteps += RawStep(
                    title = "Cuisson avec buée",
                    description = "Enfournez à ${bakeTempC}°C" +
                        if (config.useSteamTray) " et versez 100 ml d'eau bouillante sur la lèchefrite pour le coup de buée." else ".",
                    durationMin = midBakeMin,
                    tempC = bakeTempC,
                    gesture = GestureType.BAKING,
                    critical = false,
                    tip = "La vapeur empêche la croûte de figer trop vite et maximise la grigne."
                )
                rawSteps += RawStep(
                    title = "Finition croûte dorée",
                    description = "Retirez l'excès d'humidité et poursuivez $restBakeMin min à ${(bakeTempC - 15).coerceAtLeast(195)}°C.",
                    durationMin = restBakeMin,
                    tempC = (bakeTempC - 15).coerceAtLeast(195),
                    gesture = GestureType.BAKING,
                    critical = true,
                    tip = "Tapotez le dessous du pain : il doit sonner creux."
                )
            }
        }

        rawSteps += RawStep(
            title = "Ressuyage sur grille",
            description = "Sortez le pain du four et laissez-le refroidir entièrement sur grille avant de le trancher.",
            durationMin = coolingMinutes,
            gesture = GestureType.COOLING,
            critical = false,
            tip = "Couper le pain chaud rend la mie collante : l'humidité finit de s'évaporer ici."
        )

        val totalMinutes = rawSteps.sumOf { it.durationMin }

        // Compute timestamps (either Reverse Timeline or Forward from now, or Cold Retard target)
        val anchorEndMillis: Long = when {
            config.useReverseTimeline -> config.targetTastingMillis
            config.environment == FermentationEnvironment.COLD_RETARD -> {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, config.nextDayBakeHour)
                    set(Calendar.MINUTE, config.nextDayBakeMinute)
                    set(Calendar.SECOND, 0)
                }
                // Next-day target bake time + bake + cooling
                cal.timeInMillis + (bakeMinutes + coolingMinutes) * 60_000L
            }
            else -> nowMillis + totalMinutes * 60_000L
        }

        val anchorStartMillis = anchorEndMillis - totalMinutes * 60_000L
        var cursor = anchorStartMillis
        val scheduledSteps = rawSteps.mapIndexed { idx, raw ->
            val start = cursor
            val end = start + raw.durationMin * 60_000L
            cursor = end
            BakingStep(
                id = idx + 1,
                title = raw.title,
                description = raw.description,
                durationMinutes = raw.durationMin,
                targetTempC = raw.tempC,
                gestureType = raw.gesture,
                isAlertCritical = raw.critical,
                scheduledStartMillis = start,
                scheduledEndMillis = end,
                tip = raw.tip
            )
        }

        // Identify kneading start step (after optional preferment)
        val kneadingStep = scheduledSteps.firstOrNull { it.gestureType == GestureType.AUTOLYSE || it.gestureType == GestureType.FRASAGE }
            ?: scheduledSteps.first()
        val firstStep = scheduledSteps.first()

        val startBanner = if (config.agent.hasPrerequisiteStep) {
            "Pré-ferment ${formatDayTime(firstStep.scheduledStartMillis)} • Pétrissage ${formatDayTime(kneadingStep.scheduledStartMillis)}"
        } else {
            "Début du pétrissage : ${formatDayTime(kneadingStep.scheduledStartMillis)}"
        }
        val tastingBanner = "Dégustation prête : ${formatDayTime(anchorEndMillis)}"

        val recipeTitle = buildString {
            append(config.preset.label)
            append(" • ")
            append("${config.count} ${config.shape.label.lowercase()}")
        }

        return CalculatedRecipe(
            recipeName = recipeTitle,
            totalDoughWeightG = totalDoughTargetG,
            totalFlourG = totalFlourG,
            waterG = totalWaterG,
            saltG = saltG,
            fermentG = fermentDisplayG,
            prefermentFlourG = prefermentFlourG,
            prefermentWaterG = prefermentWaterG,
            finalMixFlourG = finalMixFlourG,
            finalMixWaterG = finalMixWaterG,
            recommendedHydrationPct = recommendedHydration,
            appliedHydrationPct = appliedHydration,
            idealWaterTempC = idealWaterTempC,
            waterTempAdvice = waterAdvice,
            bakeTempC = bakeTempC,
            bakeDurationMinutes = bakeMinutes,
            totalDurationMinutes = totalMinutes,
            ingredients = ingredients,
            steps = scheduledSteps,
            startTimeBanner = startBanner,
            tastingTimeBanner = tastingBanner,
            equipmentNotes = equipmentNotes
        )
    }

    /**
     * Encyclopedia Yeast & Starter Converter
     */
    data class YeastConversionResult(
        val freshYeastG: Double,
        val activeDryYeastG: Double,
        val instantDryYeastG: Double,
        val liquidLevainG: Double,
        val stiffLevainG: Double
    )

    fun convertYeastFromFresh(freshGrams: Double): YeastConversionResult {
        val f = freshGrams.coerceAtLeast(0.0)
        return YeastConversionResult(
            freshYeastG = round1(f),
            activeDryYeastG = round1(f * 0.48),
            instantDryYeastG = round1(f * 0.35),
            liquidLevainG = round1(f * 14.0), // approx equivalence for artisan pace
            stiffLevainG = round1(f * 11.0)
        )
    }

    fun convertToFreshEquivalent(agent: FermentationAgent, grams: Double): Double {
        return when (agent) {
            FermentationAgent.LEVURE_FRAICHE -> grams
            FermentationAgent.LEVURE_SECHE_ACTIVE -> grams / 0.48
            FermentationAgent.LEVURE_INSTANTANEE -> grams / 0.35
            FermentationAgent.LEVAIN_LIQUIDE -> grams / 14.0
            FermentationAgent.LEVAIN_DUR -> grams / 11.0
            FermentationAgent.LEVAIN_DESHYDRATE -> grams / 3.2
            else -> grams
        }
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
