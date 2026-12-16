package com.jrl755.skullsword.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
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

    @Test
    fun `updateNote persists note on existing entry`() = runTest {
        val id = dao.insert(HistoryEntity(kind = "SITE", text = "The Sunken Vault", generatedAt = 1_000L))

        dao.updateNote(id, "Session 4 dungeon")

        val row = dao.observeAll().first().single()
        assertEquals("Session 4 dungeon", row.note)
    }

    @Test
    fun `migration 1 to 2 preserves existing rows adds note default and creates generatedAt index`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration-1-to-2-test.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Seed a genuine v1 Room database using the exact schema from 1.json.
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `history` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`kind` TEXT NOT NULL, " +
                    "`text` TEXT NOT NULL, " +
                    "`generatedAt` INTEGER NOT NULL)",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)",
            )
            sqlite.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id, identity_hash) " +
                    "VALUES(42, 'f6d80da738f315b0c6ca0550a58d6f43')",
            )
            sqlite.execSQL(
                "INSERT INTO `history` (`id`, `kind`, `text`, `generatedAt`) " +
                    "VALUES (1, 'ITEM', 'The Iron Sword', 12345)",
            )
            sqlite.version = 1
        }

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            val rows = migratedDb.historyDao().observeAll().first()
            assertEquals(1, rows.size)
            assertEquals("The Iron Sword", rows[0].text)
            assertEquals("", rows[0].note)

            // Verify note updates work on migrated row.
            migratedDb.historyDao().updateNote(rows[0].id, "Found in goblin hoard")
            assertEquals("Found in goblin hoard", migratedDb.historyDao().observeAll().first().single().note)

            // Verify generatedAt index was created.
            val indexNames = mutableListOf<String>()
            migratedDb.openHelper.readableDatabase.query("PRAGMA index_list(`history`)").use { cursor ->
                val nameCol = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) {
                    indexNames.add(cursor.getString(nameCol))
                }
            }
            assertTrue("expected index_history_generatedAt in $indexNames", "index_history_generatedAt" in indexNames)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
