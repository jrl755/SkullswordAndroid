package com.jrl755.skullsword.ui

import com.jrl755.skullsword.FakeHistoryDao
import com.jrl755.skullsword.data.HistoryRepository
import com.jrl755.skullsword.sampleLore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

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
        assertEquals(LoreLoadState.Ready, vm.loreState.value)
    }

    @Test
    fun `async lore loader transitions from Loading to Ready`() = runTest {
        val deferred = CompletableDeferred<Map<String, List<String>>>()
        val vm = AdventureViewModel(
            loreLoader = { deferred.await() },
            history = HistoryRepository(FakeHistoryDao()),
            rng = Random(42),
        )
        assertEquals(LoreLoadState.Loading, vm.loreState.value)
        vm.generate(GeneratorKind.LOCATION)
        assertNull("generate should no-op while lore is still loading", vm.output.value)

        deferred.complete(sampleLore)
        assertEquals(LoreLoadState.Ready, vm.loreState.value)

        vm.generate(GeneratorKind.LOCATION)
        assertNotNull(vm.output.value)
    }

    @Test
    fun `async lore loader exposes Error and succeeds on retry`() = runTest {
        var attempts = 0
        val vm = AdventureViewModel(
            loreLoader = {
                attempts++
                if (attempts == 1) error("corrupt asset")
                sampleLore
            },
            history = HistoryRepository(FakeHistoryDao()),
            rng = Random(42),
        )
        val errorState = vm.loreState.value as? LoreLoadState.Error
        assertNotNull("expected Error state on first load", errorState)
        assertEquals("corrupt asset", errorState?.message)

        vm.retryLoadLore()
        assertEquals(LoreLoadState.Ready, vm.loreState.value)
    }

    @Test
    fun `generate location produces non-empty output of correct kind`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.LOCATION)
        val out = vm.output.value
        assertNotNull(out)
        assertEquals(GeneratorKind.LOCATION, out?.kind)
        assertTrue("expected non-empty text", out?.text?.isNotEmpty() == true)
        assertFalse(out!!.isSaved)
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
    fun `saveCurrent persists generated output and prevents duplicates`() = runTest {
        val (vm, dao) = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.savedHistory.collect {}
        }

        vm.generate(GeneratorKind.ADVENTURE)
        vm.saveCurrent()
        vm.saveCurrent() // duplicate tap should be ignored

        val rows = vm.savedHistory.value
        assertEquals(1, rows.size)
        assertEquals(GeneratorKind.ADVENTURE.name, rows[0].kind)
        assertTrue(rows[0].text.isNotEmpty())
        assertTrue(vm.output.value!!.isSaved)
        assertEquals(1, dao.observeAll().first().size)
    }

    @Test
    fun `saveCurrent is a no-op when output is null`() = runTest {
        val (vm, dao) = newViewModel()
        vm.saveCurrent()
        assertEquals(0, dao.observeAll().first().size)
    }

    @Test
    fun `deleteHistoryEntry removes the row and resets isSaved when matching current`() = runTest {
        val (vm, _) = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.savedHistory.collect {}
        }

        vm.generate(GeneratorKind.ITEM)
        vm.saveCurrent()
        vm.generate(GeneratorKind.LOCATION)
        vm.saveCurrent()

        val savedCurrentId = vm.output.value!!.savedId!!
        assertEquals(2, vm.savedHistory.value.size)

        vm.deleteHistoryEntry(savedCurrentId)
        assertEquals(1, vm.savedHistory.value.size)
        assertFalse(vm.output.value!!.isSaved)
    }

    @Test
    fun `clearAllHistory empties history and resets isSaved`() = runTest {
        val (vm, _) = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.savedHistory.collect {}
        }

        vm.generate(GeneratorKind.ITEM)
        vm.saveCurrent()
        vm.generate(GeneratorKind.SITE)
        vm.saveCurrent()
        assertEquals(2, vm.savedHistory.value.size)

        vm.clearAllHistory()
        assertTrue(vm.savedHistory.value.isEmpty())
        assertFalse(vm.output.value!!.isSaved)
    }

    @Test
    fun `formatTimestamp formats deterministically for explicit zone and locale`() {
        val millis = Instant.parse("2026-05-12T15:30:00Z").toEpochMilli()
        val formatted = formatTimestamp(millis, zoneId = ZoneId.of("UTC"), locale = Locale.US)
        assertEquals("May 12, 2026 3:30 PM", formatted)
    }
}
