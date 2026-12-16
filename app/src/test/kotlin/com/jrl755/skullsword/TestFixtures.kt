package com.jrl755.skullsword

import com.jrl755.skullsword.data.HistoryDao
import com.jrl755.skullsword.data.HistoryEntity
import com.jrl755.skullsword.domain.Lore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Distinctive single-element lore lists so output classification is
 * unambiguous across generator, ViewModel, and Compose UI tests.
 */
internal val sampleLore: Lore = mapOf(
    "belief_list" to listOf("BELIEF"),
    "creature_descriptor_list" to listOf("CDESCR"),
    "creature_tail_list" to listOf("CTAIL"),
    "creature_type_list" to listOf("CTYPE"),
    "day_desc_list" to listOf("DAYDESC"),
    "descriptor_list" to listOf("DESCRIPTOR"),
    "direction_list" to listOf("DIRECTION"),
    "dwelling_list" to listOf("DWELLING"),
    "geo_descriptor_list" to listOf("GEODESC"),
    "geo_of_the_list" to listOf("GEOOFTHE"),
    "geography_list" to listOf("GEOGRAPHY"),
    "hard_item_list" to listOf("HARDITEM"),
    "hard_material_list" to listOf("HARDMAT"),
    "how_met_list" to listOf("HOWMET"),
    "how_tell_list" to listOf("HOWTELL"),
    "how_travel_list" to listOf("HOWTRAVEL"),
    "location_list" to listOf("LOCATION"),
    "meeting_list" to listOf("MEETING"),
    "of_item_list" to listOf("OFITEM"),
    "of_list" to listOf("OFVAL"),
    "of_the_list" to listOf("OFTHEVAL"),
    "person_desc_list" to listOf("PERSONDESC"),
    "person_desc_list2" to listOf("PERSONDESC2"),
    "person_list" to listOf("PERSON"),
    "placement_list" to listOf("PLACEMENT"),
    "placement_list2" to listOf("PLACEMENT2"),
    "proximity_list" to listOf("PROXIMITY"),
    "soft_item_list" to listOf("SOFTITEM"),
    "soft_material_list" to listOf("SOFTMAT"),
    "time_list" to listOf("TIMEVAL"),
    "warning_list" to listOf("WARNING"),
)

/**
 * In-memory fake DAO mirroring [HistoryDao]'s descending `generatedAt`
 * sort order for fast ViewModel and Compose UI tests.
 */
internal class FakeHistoryDao : HistoryDao {
    private val rows = mutableListOf<HistoryEntity>()
    private val flow = MutableStateFlow<List<HistoryEntity>>(emptyList())
    private var nextId: Long = 1

    override fun observeAll(): Flow<List<HistoryEntity>> = flow.asStateFlow()

    override suspend fun insert(entry: HistoryEntity): Long {
        val id = nextId++
        rows.add(entry.copy(id = id))
        emitSorted()
        return id
    }

    override suspend fun updateNote(id: Long, note: String) {
        val index = rows.indexOfFirst { it.id == id }
        if (index >= 0) {
            rows[index] = rows[index].copy(note = note)
            emitSorted()
        }
    }

    override suspend fun delete(id: Long) {
        rows.removeAll { it.id == id }
        emitSorted()
    }

    override suspend fun clearAll() {
        rows.clear()
        flow.value = emptyList()
    }

    private fun emitSorted() {
        flow.value = rows.sortedByDescending { it.generatedAt }
    }
}
