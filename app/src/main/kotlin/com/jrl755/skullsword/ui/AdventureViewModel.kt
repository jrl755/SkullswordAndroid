package com.jrl755.skullsword.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jrl755.skullsword.R
import com.jrl755.skullsword.data.AppDatabase
import com.jrl755.skullsword.data.HistoryEntity
import com.jrl755.skullsword.data.HistoryRepository
import com.jrl755.skullsword.data.LoreRepository
import com.jrl755.skullsword.domain.AdventureDraft
import com.jrl755.skullsword.domain.AdventureSlot
import com.jrl755.skullsword.domain.Lore
import com.jrl755.skullsword.domain.SiteOutput
import com.jrl755.skullsword.domain.createAdventureDraft
import com.jrl755.skullsword.domain.createCreature
import com.jrl755.skullsword.domain.createItem
import com.jrl755.skullsword.domain.createLocation
import com.jrl755.skullsword.domain.createSite
import com.jrl755.skullsword.domain.rerollAdventureDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class GeneratorKind(
    val label: String,
    @get:DrawableRes val iconRes: Int,
) {
    ITEM("Item of Mystery", R.drawable.ic_category_item),
    LOCATION("Geographic Location", R.drawable.ic_category_location),
    SITE("Adventure Site", R.drawable.ic_category_site),
    CREATURE("Monstrous Creature", R.drawable.ic_category_creature),
    ADVENTURE("Full Adventure", R.drawable.ic_category_adventure);

    companion object {
        fun fromNameOrNull(name: String): GeneratorKind? =
            runCatching { valueOf(name) }.getOrNull()

        fun displayLabel(name: String): String =
            fromNameOrNull(name)?.label ?: name
    }
}

enum class ItemMaterial(val label: String, val code: Int) {
    ANY("Any", 0),
    HARD("Hard", 1),
    SOFT("Soft", 2),
}

sealed interface LoreLoadState {
    data object Loading : LoreLoadState
    data object Ready : LoreLoadState
    data class Error(val message: String) : LoreLoadState
}

data class LoreStats(val categories: Int, val entries: Int)

data class BatchRollItem(
    val kind: GeneratorKind,
    val text: String,
    val savedId: Long? = null,
) {
    val isSaved: Boolean get() = savedId != null
}

data class GeneratorOutput(
    val kind: GeneratorKind,
    val text: String,
    val savedId: Long? = null,
    val baseWord: String = "",
    val materialChoice: Int = 0,
    val adventureDraft: AdventureDraft? = null,
    val batchItems: List<BatchRollItem> = emptyList(),
) {
    val isSaved: Boolean get() = savedId != null
    val isBatch: Boolean get() = batchItems.isNotEmpty()
}

class AdventureViewModel(
    private val loreLoader: suspend () -> Lore,
    private val history: HistoryRepository,
    private val rng: Random = Random(System.currentTimeMillis()),
    initialLore: Lore? = null,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    constructor(
        lore: Lore,
        history: HistoryRepository,
        rng: Random = Random(System.currentTimeMillis()),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ) : this(
        loreLoader = { lore },
        history = history,
        rng = rng,
        initialLore = lore,
        savedStateHandle = savedStateHandle,
    )

    private var loadedLore: Lore? = initialLore
    private var isSaving: Boolean = false
    private val savingBatchKeys = mutableSetOf<Pair<Int, Int>>()
    private val sessionRolls = mutableListOf<GeneratorOutput>()
    private var sessionIndex: Int = -1

    private val _loreState = MutableStateFlow<LoreLoadState>(
        if (initialLore != null) LoreLoadState.Ready else LoreLoadState.Loading,
    )
    val loreState: StateFlow<LoreLoadState> = _loreState.asStateFlow()

    private val _loreStats = MutableStateFlow(initialLore?.toStats())
    val loreStats: StateFlow<LoreStats?> = _loreStats.asStateFlow()

    private val _output = MutableStateFlow<GeneratorOutput?>(null)
    val output: StateFlow<GeneratorOutput?> = _output.asStateFlow()

    private val _canGoBack = MutableStateFlow(false)
    val canGoBack: StateFlow<Boolean> = _canGoBack.asStateFlow()

    private val _canGoForward = MutableStateFlow(false)
    val canGoForward: StateFlow<Boolean> = _canGoForward.asStateFlow()

    val savedHistory: StateFlow<List<HistoryEntity>> = history.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = emptyList(),
        )

    init {
        restoreFromSavedState()?.let { restored ->
            sessionRolls.add(restored)
            sessionIndex = 0
            _output.value = restored
        }
        if (initialLore == null) {
            loadLore()
        }
    }

    fun retryLoadLore() {
        if (_loreState.value is LoreLoadState.Ready) return
        loadLore()
    }

    private fun loadLore() {
        _loreState.value = LoreLoadState.Loading
        viewModelScope.launch {
            runCatching { loreLoader() }
                .onSuccess { lore ->
                    loadedLore = lore
                    _loreStats.value = lore.toStats()
                    _loreState.value = LoreLoadState.Ready
                }
                .onFailure { error ->
                    _loreState.value = LoreLoadState.Error(
                        error.message ?: "Failed to load lore inventory",
                    )
                }
        }
    }

    fun generate(
        kind: GeneratorKind,
        base: String = "",
        materialChoice: Int = 0,
        count: Int = 1,
    ) {
        val lore = loadedLore ?: return
        val cleanBase = if (kind == GeneratorKind.ADVENTURE) "" else base.trim()
        val entry = if (count > 1) {
            val generated = mutableListOf<BatchRollItem>()
            val seen = mutableSetOf<String>()
            repeat(count) {
                var candidate = rollText(lore, kind, cleanBase, materialChoice)
                var attempts = 0
                while (candidate in seen && attempts < 4) {
                    candidate = rollText(lore, kind, cleanBase, materialChoice)
                    attempts++
                }
                seen.add(candidate)
                generated.add(BatchRollItem(kind = kind, text = candidate))
            }
            GeneratorOutput(
                kind = kind,
                text = generated.mapIndexed { idx, item -> "${idx + 1}. ${item.text}" }.joinToString("\n\n"),
                baseWord = cleanBase,
                materialChoice = materialChoice,
                batchItems = generated,
            )
        } else if (kind == GeneratorKind.ADVENTURE) {
            val draft = createAdventureDraft(rng, lore)
            GeneratorOutput(
                kind = GeneratorKind.ADVENTURE,
                text = draft.render(),
                adventureDraft = draft,
            )
        } else {
            val text = rollText(lore, kind, cleanBase, materialChoice)
            GeneratorOutput(
                kind = kind,
                text = text,
                baseWord = cleanBase,
                materialChoice = materialChoice,
            )
        }
        pushRoll(entry)
    }

    /**
     * Rerolls the currently displayed output. For a single Adventure with locked
     * slots, only unlocked slots are regenerated. Returns false if all 5 slots
     * are locked and nothing could be rerolled.
     */
    fun reroll(): Boolean {
        val current = _output.value ?: return false
        val lore = loadedLore ?: return false
        val draft = current.adventureDraft
        if (draft != null && !current.isBatch) {
            if (draft.locked.size >= AdventureSlot.entries.size) {
                return false
            }
            val nextDraft = rerollAdventureDraft(rng, lore, draft, targetSlot = null)
            pushRoll(
                GeneratorOutput(
                    kind = GeneratorKind.ADVENTURE,
                    text = nextDraft.render(),
                    adventureDraft = nextDraft,
                ),
            )
            return true
        }
        generate(
            kind = current.kind,
            base = current.baseWord,
            materialChoice = current.materialChoice,
            count = if (current.isBatch) current.batchItems.size else 1,
        )
        return true
    }

    fun toggleAdventureSlotLock(slot: AdventureSlot) {
        val current = _output.value ?: return
        val draft = current.adventureDraft ?: return
        val updatedLocks = if (slot in draft.locked) {
            draft.locked - slot
        } else {
            draft.locked + slot
        }
        val updated = current.copy(adventureDraft = draft.copy(locked = updatedLocks))
        if (sessionIndex in sessionRolls.indices) {
            sessionRolls[sessionIndex] = updated
        }
        _output.value = updated
        persistCurrentOutput(updated)
    }

    fun rerollAdventureSlot(slot: AdventureSlot) {
        val current = _output.value ?: return
        val draft = current.adventureDraft ?: return
        val lore = loadedLore ?: return
        val nextDraft = rerollAdventureDraft(rng, lore, draft, targetSlot = slot)
        pushRoll(
            GeneratorOutput(
                kind = GeneratorKind.ADVENTURE,
                text = nextDraft.render(),
                adventureDraft = nextDraft,
            ),
        )
    }

    fun previousRoll() {
        if (sessionIndex <= 0) return
        sessionIndex--
        publishSessionState()
    }

    fun nextRoll() {
        if (sessionIndex < 0 || sessionIndex >= sessionRolls.lastIndex) return
        sessionIndex++
        publishSessionState()
    }

    fun clear() {
        sessionRolls.clear()
        sessionIndex = -1
        publishSessionState()
    }

    fun saveCurrent() {
        val current = _output.value ?: return
        if (current.isBatch || current.isSaved || isSaving) return
        isSaving = true
        viewModelScope.launch {
            try {
                val id = history.save(kind = current.kind.name, text = current.text)
                val updated = current.copy(savedId = id)
                val idx = sessionRolls.indexOf(current)
                if (idx >= 0) {
                    sessionRolls[idx] = updated
                }
                if (_output.value == current) {
                    _output.value = updated
                    persistCurrentOutput(updated)
                }
            } finally {
                isSaving = false
            }
        }
    }

    fun saveBatchItem(index: Int) {
        saveBatchItems(listOf(index))
    }

    /**
     * Saves all unsaved batch items at [indices] in ascending order.
     * Returns the number of newly-queued items.
     */
    fun saveBatchItems(indices: Collection<Int>): Int {
        val current = _output.value ?: return 0
        if (!current.isBatch) return 0
        val rollIdx = sessionIndex
        val validIndices = indices
            .distinct()
            .sorted()
            .filter { idx ->
                val item = current.batchItems.getOrNull(idx)
                item != null && !item.isSaved && savingBatchKeys.add(rollIdx to idx)
            }
        if (validIndices.isEmpty()) return 0

        viewModelScope.launch {
            try {
                for (idx in validIndices) {
                    val item = current.batchItems[idx]
                    val id = history.save(kind = item.kind.name, text = item.text)
                    if (rollIdx in sessionRolls.indices) {
                        val roll = sessionRolls[rollIdx]
                        if (idx in roll.batchItems.indices && roll.batchItems[idx].text == item.text) {
                            val updatedBatch = roll.batchItems.toMutableList().apply {
                                this[idx] = this[idx].copy(savedId = id)
                            }
                            val updatedRoll = roll.copy(batchItems = updatedBatch)
                            sessionRolls[rollIdx] = updatedRoll
                            if (sessionIndex == rollIdx) {
                                _output.value = updatedRoll
                                persistCurrentOutput(updatedRoll)
                            }
                        }
                    }
                }
            } finally {
                validIndices.forEach { idx -> savingBatchKeys.remove(rollIdx to idx) }
            }
        }
        return validIndices.size
    }

    fun deleteHistoryEntry(id: Long) {
        deleteHistoryEntries(listOf(id))
    }

    fun deleteHistoryEntries(ids: Collection<Long>) {
        val idSet = ids.toSet()
        if (idSet.isEmpty()) return
        viewModelScope.launch {
            for (id in idSet) {
                history.delete(id)
            }
            updateAllRolls { roll ->
                val clearedSingle = if (roll.savedId in idSet) roll.copy(savedId = null) else roll
                if (clearedSingle.batchItems.any { it.savedId in idSet }) {
                    clearedSingle.copy(
                        batchItems = clearedSingle.batchItems.map { item ->
                            if (item.savedId in idSet) item.copy(savedId = null) else item
                        },
                    )
                } else {
                    clearedSingle
                }
            }
        }
    }

    fun updateHistoryNote(id: Long, note: String) {
        viewModelScope.launch {
            history.updateNote(id, note.trim())
        }
    }

    fun restoreHistoryEntry(entry: HistoryEntity) {
        restoreHistoryEntries(listOf(entry))
    }

    fun restoreHistoryEntries(entries: List<HistoryEntity>) {
        if (entries.isEmpty()) return
        viewModelScope.launch {
            for (entry in entries) {
                val newId = history.save(
                    kind = entry.kind,
                    text = entry.text,
                    generatedAt = entry.generatedAt,
                    note = entry.note,
                )
                updateAllRolls { roll ->
                    val updatedSingle = if (!roll.isBatch && !roll.isSaved &&
                        roll.kind.name == entry.kind && roll.text == entry.text
                    ) {
                        roll.copy(savedId = newId)
                    } else {
                        roll
                    }
                    if (updatedSingle.batchItems.any { !it.isSaved && it.kind.name == entry.kind && it.text == entry.text }) {
                        updatedSingle.copy(
                            batchItems = updatedSingle.batchItems.map { item ->
                                if (!item.isSaved && item.kind.name == entry.kind && item.text == entry.text) {
                                    item.copy(savedId = newId)
                                } else {
                                    item
                                }
                            },
                        )
                    } else {
                        updatedSingle
                    }
                }
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            history.clearAll()
            updateAllRolls { roll ->
                roll.copy(
                    savedId = null,
                    batchItems = roll.batchItems.map { it.copy(savedId = null) },
                )
            }
        }
    }

    private fun rollText(
        lore: Lore,
        kind: GeneratorKind,
        cleanBase: String,
        materialChoice: Int,
    ): String = when (kind) {
        GeneratorKind.ITEM -> createItem(rng, lore, cleanBase, materialChoice = materialChoice)
        GeneratorKind.LOCATION -> createLocation(rng, lore, cleanBase)
        GeneratorKind.SITE -> createSite(rng, lore, cleanBase).final
        GeneratorKind.CREATURE -> createCreature(rng, lore, cleanBase)
        GeneratorKind.ADVENTURE -> createAdventureDraft(rng, lore).render()
    }

    private fun pushRoll(entry: GeneratorOutput) {
        if (sessionIndex < sessionRolls.lastIndex) {
            sessionRolls.subList(sessionIndex + 1, sessionRolls.size).clear()
        }
        sessionRolls.add(entry)
        if (sessionRolls.size > MAX_SESSION_ROLLS) {
            sessionRolls.removeAt(0)
        }
        sessionIndex = sessionRolls.lastIndex
        publishSessionState()
    }

    private fun updateAllRolls(transform: (GeneratorOutput) -> GeneratorOutput) {
        for (i in sessionRolls.indices) {
            sessionRolls[i] = transform(sessionRolls[i])
        }
        if (sessionIndex in sessionRolls.indices) {
            val current = sessionRolls[sessionIndex]
            _output.value = current
            persistCurrentOutput(current)
        }
    }

    private fun publishSessionState() {
        val current = sessionRolls.getOrNull(sessionIndex)
        _output.value = current
        _canGoBack.value = sessionIndex > 0
        _canGoForward.value = sessionIndex in 0 until sessionRolls.lastIndex
        persistCurrentOutput(current)
    }

    private fun persistCurrentOutput(output: GeneratorOutput?) {
        if (output == null) {
            savedStateHandle.remove<String>(KEY_KIND)
            savedStateHandle.remove<String>(KEY_TEXT)
            savedStateHandle.remove<Long>(KEY_SAVED_ID)
            savedStateHandle.remove<String>(KEY_BASE_WORD)
            savedStateHandle.remove<Int>(KEY_MATERIAL)
            savedStateHandle.remove<ArrayList<String>>(KEY_BATCH_TEXTS)
            savedStateHandle.remove<LongArray>(KEY_BATCH_SAVED_IDS)
            savedStateHandle.remove<ArrayList<String>>(KEY_DRAFT_FIELDS)
            savedStateHandle.remove<ArrayList<String>>(KEY_DRAFT_LOCKS)
            return
        }
        savedStateHandle[KEY_KIND] = output.kind.name
        savedStateHandle[KEY_TEXT] = output.text
        savedStateHandle[KEY_SAVED_ID] = output.savedId ?: NO_SAVED_ID
        savedStateHandle[KEY_BASE_WORD] = output.baseWord
        savedStateHandle[KEY_MATERIAL] = output.materialChoice
        if (output.isBatch) {
            savedStateHandle[KEY_BATCH_TEXTS] = ArrayList(output.batchItems.map { it.text })
            savedStateHandle[KEY_BATCH_SAVED_IDS] =
                output.batchItems.map { it.savedId ?: NO_SAVED_ID }.toLongArray()
        } else {
            savedStateHandle.remove<ArrayList<String>>(KEY_BATCH_TEXTS)
            savedStateHandle.remove<LongArray>(KEY_BATCH_SAVED_IDS)
        }
        val draft = output.adventureDraft
        if (draft != null) {
            savedStateHandle[KEY_DRAFT_FIELDS] = arrayListOf(
                draft.person,
                draft.setup,
                draft.location,
                draft.sitePlacement,
                draft.site.final,
                draft.site.inClause,
                draft.itemBelief,
                draft.itemPlacementVerb,
                draft.item,
                draft.warning,
                draft.creatureBelief,
                draft.creature,
                draft.dwelling,
            )
            savedStateHandle[KEY_DRAFT_LOCKS] = ArrayList(draft.locked.map { it.name })
        } else {
            savedStateHandle.remove<ArrayList<String>>(KEY_DRAFT_FIELDS)
            savedStateHandle.remove<ArrayList<String>>(KEY_DRAFT_LOCKS)
        }
    }

    private fun restoreFromSavedState(): GeneratorOutput? {
        val kindName = savedStateHandle.get<String>(KEY_KIND) ?: return null
        val kind = GeneratorKind.fromNameOrNull(kindName) ?: return null
        val text = savedStateHandle.get<String>(KEY_TEXT) ?: return null
        val rawSavedId = savedStateHandle.get<Long>(KEY_SAVED_ID) ?: NO_SAVED_ID
        val savedId = rawSavedId.takeIf { it != NO_SAVED_ID }
        val baseWord = savedStateHandle.get<String>(KEY_BASE_WORD).orEmpty()
        val materialChoice = savedStateHandle.get<Int>(KEY_MATERIAL) ?: 0

        val batchTexts = savedStateHandle.get<List<String>>(KEY_BATCH_TEXTS).orEmpty()
        val batchSavedIds = savedStateHandle.get<LongArray>(KEY_BATCH_SAVED_IDS)
        val batchItems = batchTexts.mapIndexed { idx, itemText ->
            val rawId = batchSavedIds?.getOrNull(idx) ?: NO_SAVED_ID
            BatchRollItem(
                kind = kind,
                text = itemText,
                savedId = rawId.takeIf { it != NO_SAVED_ID },
            )
        }

        val draftFields = savedStateHandle.get<List<String>>(KEY_DRAFT_FIELDS)
        val draft = if (draftFields != null && draftFields.size == 13) {
            val locks = savedStateHandle.get<List<String>>(KEY_DRAFT_LOCKS)
                .orEmpty()
                .mapNotNull { runCatching { AdventureSlot.valueOf(it) }.getOrNull() }
                .toSet()
            AdventureDraft(
                person = draftFields[0],
                setup = draftFields[1],
                location = draftFields[2],
                sitePlacement = draftFields[3],
                site = SiteOutput(final = draftFields[4], inClause = draftFields[5]),
                itemBelief = draftFields[6],
                itemPlacementVerb = draftFields[7],
                item = draftFields[8],
                warning = draftFields[9],
                creatureBelief = draftFields[10],
                creature = draftFields[11],
                dwelling = draftFields[12],
                locked = locks,
            )
        } else {
            null
        }

        return GeneratorOutput(
            kind = kind,
            text = text,
            savedId = savedId,
            baseWord = baseWord,
            materialChoice = materialChoice,
            adventureDraft = draft,
            batchItems = batchItems,
        )
    }

    private fun Lore.toStats(): LoreStats = LoreStats(
        categories = size,
        entries = values.sumOf { it.size },
    )

    companion object {
        private const val MAX_SESSION_ROLLS = 50
        private const val NO_SAVED_ID = -1L
        private const val KEY_KIND = "output_kind"
        private const val KEY_TEXT = "output_text"
        private const val KEY_SAVED_ID = "output_saved_id"
        private const val KEY_BASE_WORD = "output_base_word"
        private const val KEY_MATERIAL = "output_material"
        private const val KEY_BATCH_TEXTS = "output_batch_texts"
        private const val KEY_BATCH_SAVED_IDS = "output_batch_saved_ids"
        private const val KEY_DRAFT_FIELDS = "output_draft_fields"
        private const val KEY_DRAFT_LOCKS = "output_draft_locks"
        const val BATCH_SIZE = 5

        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return viewModelFactory {
                initializer {
                    val loreRepo = LoreRepository(appContext)
                    val historyRepo = HistoryRepository(AppDatabase.get(appContext).historyDao())
                    AdventureViewModel(
                        loreLoader = { loreRepo.loadAsync() },
                        history = historyRepo,
                        savedStateHandle = createSavedStateHandle(),
                    )
                }
            }
        }
    }
}
