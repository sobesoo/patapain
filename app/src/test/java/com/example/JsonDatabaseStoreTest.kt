package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.json.BakeLogRecord
import com.example.data.json.JsonDatabaseStore
import com.example.data.json.SavedRecipeRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JsonDatabaseStoreTest {

    @Test
    fun initialize_loadsBundledJsonFlours_andPersistsRecordsToJsonFile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.filesDir, JsonDatabaseStore.DATABASE_FILE_NAME)
        if (dbFile.exists()) dbFile.delete()

        val store = JsonDatabaseStore(context)
        store.initialize()

        val flours = store.flours.first()
        assertEquals(12, flours.size)
        assertTrue(dbFile.exists())

        store.insertRecipe(
            SavedRecipeRecord(
                id = 0L,
                name = "Tradition Test",
                summary = "70% hydr.",
                totalDoughWeightG = 750,
                hydrationPct = 70,
                configJson = "{}"
            )
        )
        store.insertBakeLog(
            BakeLogRecord(
                id = 0L,
                recipeName = "Campagne Test",
                flourSummary = "80% T80 + 20% Seigle",
                hydrationPct = 75,
                ambientTempC = 21.0,
                rating = 5,
                crumbAndCrustNotes = "Mie alvéolée",
                nextTimeAdjustment = "RAS"
            )
        )

        val exported = store.exportFullDatabaseJson()
        assertTrue(exported.contains("Tradition Test"))
        assertTrue(exported.contains("Campagne Test"))

        // Re-initialize from disk file to confirm JSON persistence
        val reloadedStore = JsonDatabaseStore(context)
        reloadedStore.initialize()
        assertEquals(1, reloadedStore.savedRecipes.first().size)
        assertEquals(1, reloadedStore.bakeLogs.first().size)
    }
}
