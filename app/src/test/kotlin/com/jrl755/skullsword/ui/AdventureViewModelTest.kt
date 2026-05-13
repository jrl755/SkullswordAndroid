package com.jrl755.skullsword.ui

import com.jrl755.skullsword.data.HistoryDao
import com.jrl755.skullsword.data.HistoryEntity
import com.jrl755.skullsword.data.HistoryRepository
import com.jrl755.skullsword.domain.Lore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

/** In-memory fake DAO — lets the ViewModel exercise save/observe/delete
 *  flows without bringing up Room runtime or an Android Context. */
private class FakeHistoryDao : HistoryDao {
    private val rows = mutableListOf<HistoryEntity>()
    private val flow = MutableStateFlow<List<HistoryEntity>>(emptyList())
    private var nextId: Long = 1

    override fun observeAll(): Flow<List<HistoryEntity>> = flow.asStateFlow()

    override suspend fun insert(entry: HistoryEntity): Long {
        val id = nextId++
        rows.add(entry.copy(id = id))
        flow.value = rows.toList()
        return id
    }

    override suspend fun delete(id: Long) {
        rows.removeAll { it.id == id }
        flow.value = rows.toList()
    }

    override suspend fun clearAll() {
        rows.clear()
        flow.value = emptyList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdventureViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val sampleLore: Lore = mapOf(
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

    private fun newViewModel(): Pair<AdventureViewModel, FakeHistoryDao> {
        val dao = FakeHistoryDao()
        val vm = AdventureViewModel(
            lore = sampleLore,
            history = HistoryRepository(dao),
            rng = Random(42),
        )
        return vm to dao
    }

    @Test
    fun `initial output is null`() {
        val (vm, _) = newViewModel()
        assertNull(vm.output.value)
    }

    @Test
    fun `generate location produces non-empty output of correct kind`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.LOCATION)
        val out = vm.output.value
        assertNotNull(out)
        assertEquals(GeneratorKind.LOCATION, out?.kind)
        assertTrue("expected non-empty text", out?.text?.isNotEmpty() == true)
    }

    @Test
    fun `generate adventure produces text containing setup + creature components`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.ADVENTURE)
        val text = vm.output.value?.text
        assertNotNull(text)
        assertTrue("missing PERSON in: $text", text!!.lowercase().contains("person"))
        assertTrue("missing CTAIL/Ctail in: $text", text.contains("Ctail"))
    }

    @Test
    fun `clear resets output to null`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.CREATURE)
        assertNotNull(vm.output.value)
        vm.clear()
        assertNull(vm.output.value)
    }

    @Test
    fun `successive generate calls update output`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.ITEM)
        val first = vm.output.value
        vm.generate(GeneratorKind.CREATURE)
        val second = vm.output.value
        assertNotNull(first)
        assertNotNull(second)
        assertEquals(GeneratorKind.ITEM, first?.kind)
        assertEquals(GeneratorKind.CREATURE, second?.kind)
    }

    @Test
    fun `base word is forwarded to generator`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.CREATURE, base = "Dragon")
        val text = vm.output.value?.text
        assertNotNull(text)
        assertTrue("base word missing: $text", text!!.contains("Dragon"))
    }

    @Test
    fun `saveCurrent persists generated output to history`() = runTest {
        val (vm, dao) = newViewModel()
        vm.generate(GeneratorKind.ADVENTURE)
        vm.saveCurrent()
        val rows = dao.observeAll().first()
        assertEquals(1, rows.size)
        assertEquals(GeneratorKind.ADVENTURE.name, rows[0].kind)
        assertTrue(rows[0].text.isNotEmpty())
    }

    @Test
    fun `saveCurrent is a no-op when output is null`() = runTest {
        val (vm, dao) = newViewModel()
        vm.saveCurrent()
        assertEquals(0, dao.observeAll().first().size)
    }

    @Test
    fun `deleteHistoryEntry removes the row`() = runTest {
        val (vm, dao) = newViewModel()
        vm.generate(GeneratorKind.ITEM); vm.saveCurrent()
        vm.generate(GeneratorKind.LOCATION); vm.saveCurrent()
        val initial = dao.observeAll().first()
        assertEquals(2, initial.size)
        vm.deleteHistoryEntry(initial[0].id)
        val after = dao.observeAll().first()
        assertEquals(1, after.size)
    }
}
