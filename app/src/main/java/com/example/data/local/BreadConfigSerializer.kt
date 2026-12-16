package com.example.data.local

import com.example.domain.AddInIngredient
import com.example.domain.BakingEquipment
import com.example.domain.BakingSurface
import com.example.domain.BreadConfig
import com.example.domain.BreadPreset
import com.example.domain.BreadShape
import com.example.domain.DutchOvenStart
import com.example.domain.FermentationAgent
import com.example.domain.FermentationEnvironment
import com.example.domain.FlourBlendItem
import com.example.domain.LeaveningCount
import com.example.domain.OvenHeatMode
import com.example.domain.WaterTempPreference
import org.json.JSONArray
import org.json.JSONObject

object BreadConfigSerializer {
    fun toJson(config: BreadConfig): String {
        val obj = JSONObject()
        obj.put("preset", config.preset.name)
        obj.put("addIns", JSONArray(config.selectedAddIns.map { it.name }))
        obj.put("shape", config.shape.name)
        obj.put("count", config.count)
        obj.put("unitWeightG", config.unitWeightG)
        val blendArr = JSONArray()
        config.flourBlend.forEach { item ->
            blendArr.put(JSONObject().apply {
                put("flourId", item.flourId)
                put("pct", item.percentage)
            })
        }
        obj.put("flourBlend", blendArr)
        obj.put("customHydrationOverride", config.customHydrationOverride)
        obj.put("manualHydrationPct", config.manualHydrationPct)
        obj.put("agent", config.agent.name)
        obj.put("ambientTempC", config.ambientTempC)
        obj.put("flourTempC", config.flourTempC)
        obj.put("waterPref", config.waterPreference.name)
        obj.put("leaveningCount", config.leaveningCount.name)
        obj.put("environment", config.environment.name)
        obj.put("fridgeHours", config.fridgeHours)
        obj.put("nextDayBakeHour", config.nextDayBakeHour)
        obj.put("nextDayBakeMinute", config.nextDayBakeMinute)
        obj.put("equipment", config.equipment.name)
        obj.put("ovenHeatMode", config.ovenHeatMode.name)
        obj.put("bakingSurface", config.bakingSurface.name)
        obj.put("useSteamTray", config.useSteamTray)
        obj.put("dutchOvenStart", config.dutchOvenStart.name)
        return obj.toString()
    }

    fun fromJson(json: String?): BreadConfig? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(json)
            val addInsArr = obj.optJSONArray("addIns") ?: JSONArray()
            val addIns = buildSet {
                for (i in 0 until addInsArr.length()) {
                    runCatching { add(AddInIngredient.valueOf(addInsArr.getString(i))) }
                }
            }
            val blendArr = obj.optJSONArray("flourBlend") ?: JSONArray()
            val blend = buildList {
                for (i in 0 until blendArr.length()) {
                    val item = blendArr.getJSONObject(i)
                    add(FlourBlendItem(item.getString("flourId"), item.getInt("pct")))
                }
            }.ifEmpty { listOf(FlourBlendItem("t65", 100)) }

            BreadConfig(
                preset = BreadPreset.valueOf(obj.optString("preset", BreadPreset.TRADITION.name)),
                selectedAddIns = addIns,
                shape = BreadShape.valueOf(obj.optString("shape", BreadShape.BAGUETTES.name)),
                count = obj.optInt("count", 3),
                unitWeightG = obj.optInt("unitWeightG", 250),
                flourBlend = blend,
                customHydrationOverride = obj.optBoolean("customHydrationOverride", false),
                manualHydrationPct = obj.optInt("manualHydrationPct", 70),
                agent = FermentationAgent.valueOf(obj.optString("agent", FermentationAgent.POOLISH.name)),
                ambientTempC = obj.optDouble("ambientTempC", 21.0),
                flourTempC = obj.optDouble("flourTempC", 20.0),
                waterPreference = WaterTempPreference.valueOf(obj.optString("waterPref", WaterTempPreference.AUTO.name)),
                leaveningCount = LeaveningCount.valueOf(obj.optString("leaveningCount", LeaveningCount.DOUBLE_RISE.name)),
                environment = FermentationEnvironment.valueOf(obj.optString("environment", FermentationEnvironment.AMBIENT.name)),
                fridgeHours = obj.optInt("fridgeHours", 14),
                nextDayBakeHour = obj.optInt("nextDayBakeHour", 8),
                nextDayBakeMinute = obj.optInt("nextDayBakeMinute", 0),
                equipment = BakingEquipment.valueOf(obj.optString("equipment", BakingEquipment.TRADITIONAL_OVEN.name)),
                ovenHeatMode = OvenHeatMode.valueOf(obj.optString("ovenHeatMode", OvenHeatMode.STATIC.name)),
                bakingSurface = BakingSurface.valueOf(obj.optString("bakingSurface", BakingSurface.PIZZA_STONE.name)),
                useSteamTray = obj.optBoolean("useSteamTray", true),
                dutchOvenStart = DutchOvenStart.valueOf(obj.optString("dutchOvenStart", DutchOvenStart.PREHEATED.name))
            )
        }.getOrNull()
    }
}
