package com.example.data.json

data class SavedRecipeRecord(
    val id: Long,
    val name: String,
    val summary: String,
    val totalDoughWeightG: Int,
    val hydrationPct: Int,
    val configJson: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class BakeLogRecord(
    val id: Long,
    val recipeName: String,
    val flourSummary: String,
    val hydrationPct: Int,
    val ambientTempC: Double,
    val rating: Int,
    val crumbAndCrustNotes: String,
    val nextTimeAdjustment: String,
    val photoUri: String? = null,
    val configJson: String? = null,
    val bakedAtMillis: Long = System.currentTimeMillis()
)

data class JsonImportSummary(
    val recipesImported: Int,
    val logsImported: Int,
    val floursLoaded: Int
)
