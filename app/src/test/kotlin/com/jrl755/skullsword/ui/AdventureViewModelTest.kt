package com.jrl755.skullsword.ui

import androidx.lifecycle.SavedStateHandle
import com.jrl755.skullsword.FakeHistoryDao
import com.jrl755.skullsword.data.HistoryEntity
import com.jrl755.skullsword.data.HistoryRepository
import com.jrl755.skullsword.domain.AdventureSlot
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

    @Test
    fun `session roll history supports back forward and truncates forward stack on new roll`() {
        val (vm, _) = newViewModel()
        assertFalse(vm.canGoBack.value)
        assertFalse(vm.canGoForward.value)

        vm.generate(GeneratorKind.ITEM)
        val first = vm.output.value
        assertFalse(vm.canGoBack.value)

        vm.generate(GeneratorKind.CREATURE, base = "Dragon")
        val second = vm.output.value
        assertTrue(vm.canGoBack.value)
        assertFalse(vm.canGoForward.value)

        vm.previousRoll()
        assertEquals(first, vm.output.value)
        assertFalse(vm.canGoBack.value)
        assertTrue(vm.canGoForward.value)

        vm.nextRoll()
        assertEquals(second, vm.output.value)
        assertTrue(vm.canGoBack.value)
        assertFalse(vm.canGoForward.value)

        // Going back then generating a new roll discards forward history.
        vm.previousRoll()
        vm.generate(GeneratorKind.SITE)
        assertEquals(GeneratorKind.SITE, vm.output.value?.kind)
        assertTrue(vm.canGoBack.value)
        assertFalse(vm.canGoForward.value)
    }

    @Test
    fun `reroll generates a fresh prompt with the same kind and base word`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.CREATURE, base = "Wyvern")
        val first = vm.output.value!!
        vm.reroll()
        val second = vm.output.value!!
        assertEquals(GeneratorKind.CREATURE, second.kind)
        assertEquals("Wyvern", second.baseWord)
        assertTrue("Wyvern" in second.text)
        assertTrue(vm.canGoBack.value)
        assertEquals(first.kind, second.kind)
    }

    @Test
    fun `restoreHistoryEntry reinserts deleted entry and re-links saved state`() = runTest {
        val (vm, _) = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.savedHistory.collect {}
        }

        vm.generate(GeneratorKind.ITEM)
        vm.saveCurrent()
        val savedEntry = vm.savedHistory.value.single()
        assertTrue(vm.output.value!!.isSaved)

        vm.deleteHistoryEntry(savedEntry.id)
        assertTrue(vm.savedHistory.value.isEmpty())
        assertFalse(vm.output.value!!.isSaved)

        vm.restoreHistoryEntry(savedEntry)
        assertEquals(1, vm.savedHistory.value.size)
        assertEquals(savedEntry.text, vm.savedHistory.value.single().text)
        assertEquals(savedEntry.generatedAt, vm.savedHistory.value.single().generatedAt)
        assertTrue(vm.output.value!!.isSaved)
    }

    @Test
    fun `adventure lock toggles and reroll returns false when all slots locked`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.ADVENTURE)
        val initialDraft = vm.output.value?.adventureDraft
        assertNotNull(initialDraft)

        vm.toggleAdventureSlotLock(AdventureSlot.ITEM)
        assertTrue(AdventureSlot.ITEM in vm.output.value!!.adventureDraft!!.locked)
        assertTrue(vm.reroll())
        assertTrue(AdventureSlot.ITEM in vm.output.value!!.adventureDraft!!.locked)
        assertEquals(initialDraft!!.item, vm.output.value!!.adventureDraft!!.item)

        // Lock all remaining slots and confirm reroll returns false.
        AdventureSlot.entries.forEach { slot ->
            if (slot !in vm.output.value!!.adventureDraft!!.locked) {
                vm.toggleAdventureSlotLock(slot)
            }
        }
        assertFalse(vm.reroll())
    }

    @Test
    fun `rerollAdventureSlot pushes new roll onto session history`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.ADVENTURE)
        assertFalse(vm.canGoBack.value)

        vm.rerollAdventureSlot(AdventureSlot.CREATURE)
        assertTrue(vm.canGoBack.value)
        assertEquals(GeneratorKind.ADVENTURE, vm.output.value?.kind)
    }

    @Test
    fun `batch generate creates 5 items and saveBatchItem persists and syncs on delete`() = runTest {
        val (vm, _) = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.savedHistory.collect {}
        }

        vm.generate(GeneratorKind.ITEM, count = AdventureViewModel.BATCH_SIZE)
        val out = vm.output.value!!
        assertTrue(out.isBatch)
        assertEquals(5, out.batchItems.size)

        vm.saveBatchItem(0)
        vm.saveBatchItem(0) // duplicate save ignored
        assertEquals(1, vm.savedHistory.value.size)
        assertTrue(vm.output.value!!.batchItems[0].isSaved)
        assertFalse(vm.output.value!!.batchItems[1].isSaved)

        val saved = vm.savedHistory.value.single()
        vm.deleteHistoryEntry(saved.id)
        assertFalse(vm.output.value!!.batchItems[0].isSaved)

        vm.restoreHistoryEntry(saved)
        assertTrue(vm.output.value!!.batchItems[0].isSaved)
    }

    @Test
    fun `saveBatchItems saves multiple selected options and skips already saved`() = runTest {
        val (vm, _) = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.savedHistory.collect {}
        }

        vm.generate(GeneratorKind.ITEM, count = AdventureViewModel.BATCH_SIZE)

        val firstCount = vm.saveBatchItems(setOf(0, 2, 4))
        assertEquals(3, firstCount)
        assertEquals(3, vm.savedHistory.value.size)
        assertTrue(vm.output.value!!.batchItems[0].isSaved)
        assertFalse(vm.output.value!!.batchItems[1].isSaved)
        assertTrue(vm.output.value!!.batchItems[2].isSaved)
        assertFalse(vm.output.value!!.batchItems[3].isSaved)
        assertTrue(vm.output.value!!.batchItems[4].isSaved)

        // Calling again with overlapping indices only saves newly selected items.
        val secondCount = vm.saveBatchItems(setOf(0, 1, 2))
        assertEquals(1, secondCount)
        assertEquals(4, vm.savedHistory.value.size)
        assertTrue(vm.output.value!!.batchItems[1].isSaved)
    }

    @Test
    fun `updateHistoryNote trims note and Undo delete preserves note`() = runTest {
        val (vm, _) = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.savedHistory.collect {}
        }

        vm.generate(GeneratorKind.SITE)
        vm.saveCurrent()
        val id = vm.savedHistory.value.single().id

        vm.updateHistoryNote(id, "  Under Thornkeep  ")
        val annotated = vm.savedHistory.value.single()
        assertEquals("Under Thornkeep", annotated.note)

        vm.deleteHistoryEntry(id)
        assertTrue(vm.savedHistory.value.isEmpty())

        vm.restoreHistoryEntry(annotated)
        assertEquals("Under Thornkeep", vm.savedHistory.value.single().note)
    }

    @Test
    fun `formatHistoryAsMarkdown includes headings timestamps text and notes`() {
        val millis = Instant.parse("2026-05-12T15:30:00Z").toEpochMilli()
        val md = formatHistoryAsMarkdown(
            entries = listOf(
                HistoryEntity(id = 1, kind = "ITEM", text = "The Iron Blade", generatedAt = millis, note = "Boss loot"),
                HistoryEntity(id = 2, kind = "CREATURE", text = "The Dark Hydra", generatedAt = millis, note = ""),
            ),
            zoneId = ZoneId.of("UTC"),
            locale = Locale.US,
        )
        assertTrue(md.startsWith("# Skullsword Saved Adventures"))
        assertTrue("## Item of Mystery — May 12, 2026 3:30 PM" in md)
        assertTrue("The Iron Blade" in md)
        assertTrue("> Note: Boss loot" in md)
        assertTrue("## Monstrous Creature — May 12, 2026 3:30 PM" in md)
        assertTrue("The Dark Hydra" in md)
    }

    @Test
    fun `formatHistoryAsPlainText omits Markdown markers and keeps notes readable`() {
        val plain = formatHistoryAsPlainText(
            entries = listOf(
                HistoryEntity(id = 1, kind = "ITEM", text = "The Iron Blade", generatedAt = 1_000L, note = "Boss loot"),
                HistoryEntity(id = 2, kind = "CREATURE", text = "The Dark Hydra", generatedAt = 2_000L, note = ""),
            ),
        )
        assertFalse("did not expect Markdown heading in plain text: $plain", "#" in plain)
        assertFalse("did not expect Markdown blockquote in plain text: $plain", ">" in plain)
        assertTrue("1. Item of Mystery" in plain)
        assertTrue("The Iron Blade" in plain)
        assertTrue("Note: Boss loot" in plain)
        assertTrue("2. Monstrous Creature" in plain)
        assertTrue("The Dark Hydra" in plain)
    }

    @Test
    fun `deleteHistoryEntries and restoreHistoryEntries handle multiple items`() = runTest {
        val (vm, _) = newViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.savedHistory.collect {}
        }

        vm.generate(GeneratorKind.ITEM)
        vm.saveCurrent()
        vm.generate(GeneratorKind.LOCATION)
        vm.saveCurrent()
        vm.generate(GeneratorKind.CREATURE)
        vm.saveCurrent()

        val initial = vm.savedHistory.value
        assertEquals(3, initial.size)
        val toDelete = initial.take(2)
        vm.deleteHistoryEntries(toDelete.map { it.id })
        assertEquals(1, vm.savedHistory.value.size)

        vm.restoreHistoryEntries(toDelete)
        assertEquals(3, vm.savedHistory.value.size)
    }

    @Test
    fun `loreStats reports loaded category and entry counts`() {
        val (vm, _) = newViewModel()
        assertEquals(LoreStats(categories = 31, entries = 31), vm.loreStats.value)
    }

    @Test
    fun `SavedStateHandle restores Adventure draft locks and savedId across process death`() = runTest {
        val handle = SavedStateHandle()
        val dao = FakeHistoryDao()
        val vm1 = AdventureViewModel(
            lore = sampleLore,
            history = HistoryRepository(dao),
            rng = Random(42),
            savedStateHandle = handle,
        )
        vm1.generate(GeneratorKind.ADVENTURE)
        vm1.toggleAdventureSlotLock(AdventureSlot.SITE)
        vm1.toggleAdventureSlotLock(AdventureSlot.ITEM)
        vm1.saveCurrent()
        val expected = vm1.output.value!!

        // Simulate process recreation with a brand-new ViewModel using the same SavedStateHandle.
        val vm2 = AdventureViewModel(
            lore = sampleLore,
            history = HistoryRepository(dao),
            rng = Random(99),
            savedStateHandle = handle,
        )
        val restored = vm2.output.value
        assertEquals(expected, restored)
        assertEquals(setOf(AdventureSlot.SITE, AdventureSlot.ITEM), restored?.adventureDraft?.locked)
        assertTrue(restored!!.isSaved)
    }

    @Test
    fun `SavedStateHandle restores Roll 5 batch items and per-item savedIds`() = runTest {
        val handle = SavedStateHandle()
        val dao = FakeHistoryDao()
        val vm1 = AdventureViewModel(
            lore = sampleLore,
            history = HistoryRepository(dao),
            rng = Random(42),
            savedStateHandle = handle,
        )
        vm1.generate(GeneratorKind.ITEM, base = "Relic", materialChoice = 1, count = 5)
        vm1.saveBatchItems(setOf(1, 3))
        val expected = vm1.output.value!!

        val vm2 = AdventureViewModel(
            lore = sampleLore,
            history = HistoryRepository(dao),
            rng = Random(99),
            savedStateHandle = handle,
        )
        val restored = vm2.output.value!!
        assertEquals(expected, restored)
        assertEquals(5, restored.batchItems.size)
        assertFalse(restored.batchItems[0].isSaved)
        assertTrue(restored.batchItems[1].isSaved)
        assertTrue(restored.batchItems[3].isSaved)
    }
}
