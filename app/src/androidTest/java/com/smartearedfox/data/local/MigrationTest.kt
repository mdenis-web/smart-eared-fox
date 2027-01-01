package com.smartearedfox.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val helper = MigrationTestHelper(instrumentation, NotebookDatabase::class.java)

    @Test
    fun draftsOfVersion1Stay() = runTest {
        helper.createDatabase(NAME, 1).use {
            it.execSQL("INSERT INTO voice_drafts VALUES ('d', 'p', 'купить молоко', 'ru', 1000)")
        }
        helper.runMigrationsAndValidate(NAME, 2, true).close()
        val database = Room.databaseBuilder(instrumentation.targetContext, NotebookDatabase::class.java, NAME).build()
        val draft = RoomVoiceDraftRepository(database.drafts(), Clock.systemUTC()).drafts.first().single()
        database.close()
        assertEquals(listOf("купить молоко", ""), listOf(draft.text, draft.title))
        assertNull(draft.body)
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
