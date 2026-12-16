package com.jrl755.skullsword.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room DAO round-trip tests running against an in-memory SQLite
 * database via Robolectric.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HistoryDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: HistoryDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        )
            .allowMainThreadQueries()
            .build()
        dao = db.historyDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `insert then observe returns entries ordered newest first`() = runTest {
        val olderId = dao.insert(HistoryEntity(kind = "ITEM", text = "The Iron Sword", generatedAt = 1_000L))
        val newerId = dao.insert(HistoryEntity(kind = "LOCATION", text = "The Dark Peaks", generatedAt = 2_000L))

        val rows = dao.observeAll().first()
        assertEquals(2, rows.size)
        assertEquals(newerId, rows[0].id)
        assertEquals("LOCATION", rows[0].kind)
        assertEquals("The Dark Peaks", rows[0].text)
        assertEquals(olderId, rows[1].id)
    }

    @Test
    fun `delete removes only targeted entry`() = runTest {
        val firstId = dao.insert(HistoryEntity(kind = "ITEM", text = "One", generatedAt = 1_000L))
        val secondId = dao.insert(HistoryEntity(kind = "SITE", text = "Two", generatedAt = 2_000L))

        dao.delete(firstId)

        val rows = dao.observeAll().first()
        assertEquals(1, rows.size)
        assertEquals(secondId, rows[0].id)
    }

    @Test
    fun `clearAll empties the table`() = runTest {
        dao.insert(HistoryEntity(kind = "ITEM", text = "One", generatedAt = 1_000L))
        dao.insert(HistoryEntity(kind = "CREATURE", text = "Two", generatedAt = 2_000L))

        dao.clearAll()

        assertTrue(dao.observeAll().first().isEmpty())
    }
}
