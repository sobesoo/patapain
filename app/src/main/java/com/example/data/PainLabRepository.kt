package com.example.data

import com.example.data.json.BakeLogRecord
import com.example.data.json.JsonDatabaseStore
import com.example.data.json.JsonImportSummary
import com.example.data.json.SavedRecipeRecord
import com.example.domain.FlourSpec
import kotlinx.coroutines.flow.Flow

class PainLabRepository(
    private val jsonStore: JsonDatabaseStore
) {
    val flours: Flow<List<FlourSpec>> = jsonStore.flours

    val savedRecipes: Flow<List<SavedRecipeRecord>> = jsonStore.savedRecipes

    val bakeLogs: Flow<List<BakeLogRecord>> = jsonStore.bakeLogs

    suspend fun initializeDatabase() {
        jsonStore.initialize()
    }

    suspend fun saveRecipe(recipe: SavedRecipeRecord): Long = jsonStore.insertRecipe(recipe)

    suspend fun deleteSavedRecipe(id: Long) = jsonStore.deleteRecipeById(id)

    suspend fun addBakeLog(log: BakeLogRecord): Long = jsonStore.insertBakeLog(log)

    suspend fun deleteBakeLog(id: Long) = jsonStore.deleteBakeLogById(id)

    suspend fun exportDatabaseJson(): String = jsonStore.exportFullDatabaseJson()

    suspend fun importDatabaseJson(rawJson: String): Result<JsonImportSummary> =
        jsonStore.importDatabaseJson(rawJson)

    fun databaseFileName(): String = JsonDatabaseStore.DATABASE_FILE_NAME
}
