package com.example.data.json

import android.content.Context
import com.example.domain.FlourCatalogDefaults
import com.example.domain.FlourSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class JsonDatabaseStore(private val context: Context) {

    private val mutex = Mutex()
    private val dbFile: File
        get() = File(context.filesDir, DATABASE_FILE_NAME)

    private val _flours = MutableStateFlow<List<FlourSpec>>(FlourCatalogDefaults.allFlours)
    val flours: Flow<List<FlourSpec>> = _flours.asStateFlow()

    private val _savedRecipes = MutableStateFlow<List<SavedRecipeRecord>>(emptyList())
    val savedRecipes: Flow<List<SavedRecipeRecord>> = _savedRecipes.asStateFlow()

    private val _bakeLogs = MutableStateFlow<List<BakeLogRecord>>(emptyList())
    val bakeLogs: Flow<List<BakeLogRecord>> = _bakeLogs.asStateFlow()

    suspend fun initialize() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val bundledJsonText = readBundledAssetJson()
            val bundledObj = runCatching { JSONObject(bundledJsonText) }.getOrNull()
            val bundledFlours = bundledObj?.let { parseFlours(it.optJSONArray("flours")) }
                ?.takeIf { it.isNotEmpty() }
                ?: FlourCatalogDefaults.allFlours

            if (!dbFile.exists()) {
                val legacyFile = File(context.filesDir, "painlab_database.json")
                if (legacyFile.exists()) {
                    legacyFile.copyTo(dbFile, overwrite = true)
                } else {
                    val initialRoot = buildRootJson(
                        flours = bundledFlours,
                        recipes = bundledObj?.let { parseSavedRecipes(it.optJSONArray("savedRecipes")) }.orEmpty(),
                        logs = bundledObj?.let { parseBakeLogs(it.optJSONArray("bakeLogs")) }.orEmpty()
                    )
                    writeFileAtomically(initialRoot.toString(2))
                }
            }

            val localObj = runCatching { JSONObject(dbFile.readText()) }.getOrNull()
            val localFlours = localObj?.let { parseFlours(it.optJSONArray("flours")) }
                ?.takeIf { it.isNotEmpty() }
                ?: bundledFlours
            val recipes = localObj?.let { parseSavedRecipes(it.optJSONArray("savedRecipes")) }
                .orEmpty()
                .sortedByDescending { it.createdAtMillis }
            val logs = localObj?.let { parseBakeLogs(it.optJSONArray("bakeLogs")) }
                .orEmpty()
                .sortedByDescending { it.bakedAtMillis }

            // Always sync catalog flours from bundled source JSON if user file had none
            _flours.value = if (bundledFlours.isNotEmpty()) bundledFlours else localFlours
            _savedRecipes.value = recipes
            _bakeLogs.value = logs
        }
    }

    suspend fun insertRecipe(recipe: SavedRecipeRecord): Long = withContext(Dispatchers.IO) {
        mutex.withLock {
            val nextId = (recipe.id.takeIf { it > 0L }
                ?: ((_savedRecipes.value.maxOfOrNull { it.id } ?: 0L) + 1L))
            val stored = recipe.copy(id = nextId)
            val updated = (listOf(stored) + _savedRecipes.value.filterNot { it.id == nextId })
                .sortedByDescending { it.createdAtMillis }
            _savedRecipes.value = updated
            persistLocked()
            nextId
        }
    }

    suspend fun deleteRecipeById(id: Long) = withContext(Dispatchers.IO) {
        mutex.withLock {
            _savedRecipes.value = _savedRecipes.value.filterNot { it.id == id }
            persistLocked()
        }
    }

    suspend fun insertBakeLog(log: BakeLogRecord): Long = withContext(Dispatchers.IO) {
        mutex.withLock {
            val nextId = (log.id.takeIf { it > 0L }
                ?: ((_bakeLogs.value.maxOfOrNull { it.id } ?: 0L) + 1L))
            val stored = log.copy(id = nextId)
            val updated = (listOf(stored) + _bakeLogs.value.filterNot { it.id == nextId })
                .sortedByDescending { it.bakedAtMillis }
            _bakeLogs.value = updated
            persistLocked()
            nextId
        }
    }

    suspend fun deleteBakeLogById(id: Long) = withContext(Dispatchers.IO) {
        mutex.withLock {
            _bakeLogs.value = _bakeLogs.value.filterNot { it.id == id }
            persistLocked()
        }
    }

    suspend fun exportFullDatabaseJson(): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            buildRootJson(
                flours = _flours.value,
                recipes = _savedRecipes.value,
                logs = _bakeLogs.value
            ).toString(2)
        }
    }

    suspend fun importDatabaseJson(rawJson: String): Result<JsonImportSummary> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val root = JSONObject(rawJson)
                val parsedFlours = parseFlours(root.optJSONArray("flours"))
                val parsedRecipes = parseSavedRecipes(root.optJSONArray("savedRecipes"))
                val parsedLogs = parseBakeLogs(root.optJSONArray("bakeLogs"))

                val activeFlours = if (parsedFlours.isNotEmpty()) parsedFlours else _flours.value
                _flours.value = activeFlours
                _savedRecipes.value = parsedRecipes.sortedByDescending { it.createdAtMillis }
                _bakeLogs.value = parsedLogs.sortedByDescending { it.bakedAtMillis }
                persistLocked()

                JsonImportSummary(
                    recipesImported = parsedRecipes.size,
                    logsImported = parsedLogs.size,
                    floursLoaded = activeFlours.size
                )
            }
        }
    }

    fun getDatabaseFilePath(): String = dbFile.absolutePath

    private fun persistLocked() {
        val root = buildRootJson(
            flours = _flours.value,
            recipes = _savedRecipes.value,
            logs = _bakeLogs.value
        )
        writeFileAtomically(root.toString(2))
    }

    private fun writeFileAtomically(content: String) {
        val parent = dbFile.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val temp = File(parent, "$DATABASE_FILE_NAME.tmp")
        temp.writeText(content, Charsets.UTF_8)
        if (!temp.renameTo(dbFile)) {
            dbFile.writeText(content, Charsets.UTF_8)
            temp.delete()
        }
    }

    private fun readBundledAssetJson(): String {
        return runCatching {
            context.assets.open(DATABASE_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrDefault("{}")
    }

    private fun buildRootJson(
        flours: List<FlourSpec>,
        recipes: List<SavedRecipeRecord>,
        logs: List<BakeLogRecord>
    ): JSONObject {
        return JSONObject().apply {
            put("schemaVersion", 1)
            put("appName", "PATAPAIN")
            put("description", "Base de données JSON locale PATAPAIN : farines, recettes sauvegardées et carnet de bord.")
            put("flours", JSONArray().apply {
                flours.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("code", f.code)
                        put("recommendedHydrationPct", f.recommendedHydrationPct)
                        put("proteinPct", f.proteinPct)
                        put("ashPct", f.ashPct)
                        put("wIndex", f.wIndex)
                        put("baseTempOffset", f.baseTempOffset)
                        put("flavorProfile", f.flavorProfile)
                        put("usageTips", f.usageTips)
                        put("isGlutenFree", f.isGlutenFree)
                    })
                }
            })
            put("savedRecipes", JSONArray().apply {
                recipes.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("summary", r.summary)
                        put("totalDoughWeightG", r.totalDoughWeightG)
                        put("hydrationPct", r.hydrationPct)
                        put("configJson", r.configJson)
                        put("createdAtMillis", r.createdAtMillis)
                    })
                }
            })
            put("bakeLogs", JSONArray().apply {
                logs.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("recipeName", l.recipeName)
                        put("flourSummary", l.flourSummary)
                        put("hydrationPct", l.hydrationPct)
                        put("ambientTempC", l.ambientTempC)
                        put("rating", l.rating)
                        put("crumbAndCrustNotes", l.crumbAndCrustNotes)
                        put("nextTimeAdjustment", l.nextTimeAdjustment)
                        put("photoUri", l.photoUri ?: JSONObject.NULL)
                        put("configJson", l.configJson ?: JSONObject.NULL)
                        put("bakedAtMillis", l.bakedAtMillis)
                    })
                }
            })
        }
    }

    private fun parseFlours(array: JSONArray?): List<FlourSpec> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    FlourSpec(
                        id = id,
                        name = name,
                        code = obj.optString("code", id.uppercase()),
                        recommendedHydrationPct = obj.optInt("recommendedHydrationPct", 70),
                        proteinPct = obj.optDouble("proteinPct", 11.5),
                        ashPct = obj.optDouble("ashPct", 0.65),
                        wIndex = obj.optString("wIndex", "220"),
                        baseTempOffset = obj.optDouble("baseTempOffset", 0.0),
                        flavorProfile = obj.optString("flavorProfile", ""),
                        usageTips = obj.optString("usageTips", ""),
                        isGlutenFree = obj.optBoolean("isGlutenFree", false)
                    )
                )
            }
        }
    }

    private fun parseSavedRecipes(array: JSONArray?): List<SavedRecipeRecord> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    SavedRecipeRecord(
                        id = obj.optLong("id", (i + 1).toLong()),
                        name = obj.optString("name", "Recette PATAPAIN"),
                        summary = obj.optString("summary", ""),
                        totalDoughWeightG = obj.optInt("totalDoughWeightG", 750),
                        hydrationPct = obj.optInt("hydrationPct", 70),
                        configJson = obj.optString("configJson", "{}"),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun parseBakeLogs(array: JSONArray?): List<BakeLogRecord> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val photoUri = if (obj.isNull("photoUri")) null else obj.optString("photoUri").takeIf { it.isNotBlank() }
                val configJson = if (obj.isNull("configJson")) null else obj.optString("configJson").takeIf { it.isNotBlank() }
                add(
                    BakeLogRecord(
                        id = obj.optLong("id", (i + 1).toLong()),
                        recipeName = obj.optString("recipeName", "Fournée"),
                        flourSummary = obj.optString("flourSummary", ""),
                        hydrationPct = obj.optInt("hydrationPct", 70),
                        ambientTempC = obj.optDouble("ambientTempC", 21.0),
                        rating = obj.optInt("rating", 4).coerceIn(1, 5),
                        crumbAndCrustNotes = obj.optString("crumbAndCrustNotes", ""),
                        nextTimeAdjustment = obj.optString("nextTimeAdjustment", ""),
                        photoUri = photoUri,
                        configJson = configJson,
                        bakedAtMillis = obj.optLong("bakedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    companion object {
        const val DATABASE_FILE_NAME = "patapain_database.json"

        @Volatile
        private var INSTANCE: JsonDatabaseStore? = null

        fun getInstance(context: Context): JsonDatabaseStore {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: JsonDatabaseStore(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
