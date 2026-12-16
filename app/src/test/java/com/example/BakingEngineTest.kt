package com.example

import com.example.domain.AddInIngredient
import com.example.domain.BakingEngine
import com.example.domain.BakingEquipment
import com.example.domain.BreadConfig
import com.example.domain.BreadShape
import com.example.domain.FermentationAgent
import com.example.domain.FermentationEnvironment
import com.example.domain.FlourBlendItem
import com.example.domain.WaterTempPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BakingEngineTest {

    @Test
    fun baseTemperature_calculatesExpectedWaterTemp() {
        val (waterTemp, _) = BakingEngine.calculateWaterTemperature(
            baseTemp = 60.0,
            ambientTempC = 20.0,
            flourTempC = 18.0,
            frictionOffsetC = 4.0,
            preference = WaterTempPreference.AUTO
        )
        assertEquals(18, waterTemp)
    }

    @Test
    fun seedsAddIn_increasesRecommendedHydration() {
        val plain = BakingEngine.calculateRecommendedHydration(
            blend = listOf(FlourBlendItem("t65", 100)),
            addIns = emptySet()
        )
        val withSeeds = BakingEngine.calculateRecommendedHydration(
            blend = listOf(FlourBlendItem("t65", 100)),
            addIns = setOf(AddInIngredient.GRAINES)
        )
        assertTrue(withSeeds > plain)
        assertEquals(plain + 6, withSeeds)
    }

    @Test
    fun reverseTimeline_endsAtTargetTastingMillis() {
        val targetMillis = 1_780_000_000_000L
        val config = BreadConfig(
            useReverseTimeline = true,
            targetTastingMillis = targetMillis
        )
        val recipe = BakingEngine.calculateRecipe(config)
        assertEquals(targetMillis, recipe.steps.last().scheduledEndMillis)
        assertTrue(recipe.steps.first().scheduledStartMillis < targetMillis)
    }

    @Test
    fun airFryer_lowersBakingTemperature() {
        val oven = BakingEngine.calculateRecipe(
            BreadConfig(shape = BreadShape.PETITS_PAINS, equipment = BakingEquipment.TRADITIONAL_OVEN)
        )
        val airFryer = BakingEngine.calculateRecipe(
            BreadConfig(shape = BreadShape.PETITS_PAINS, equipment = BakingEquipment.AIR_FRYER)
        )
        assertTrue(airFryer.bakeTempC < oven.bakeTempC)
    }

    @Test
    fun coldRetard_reducesYeastDosageComparedToAmbient() {
        val ambient = BakingEngine.calculateRecipe(
            BreadConfig(
                agent = FermentationAgent.LEVURE_FRAICHE,
                environment = FermentationEnvironment.AMBIENT
            )
        )
        val cold = BakingEngine.calculateRecipe(
            BreadConfig(
                agent = FermentationAgent.LEVURE_FRAICHE,
                environment = FermentationEnvironment.COLD_RETARD
            )
        )
        assertTrue(cold.fermentG < ambient.fermentG)
    }

    @Test
    fun yeastConverter_convertsFreshToDryConsistently() {
        val res = BakingEngine.convertYeastFromFresh(10.0)
        assertEquals(10.0, res.freshYeastG, 0.01)
        assertEquals(4.8, res.activeDryYeastG, 0.01)
        assertEquals(3.5, res.instantDryYeastG, 0.01)
    }
}
