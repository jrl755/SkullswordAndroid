package com.jrl755.skullsword.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jrl755.skullsword.R
import com.jrl755.skullsword.data.AppDatabase
import com.jrl755.skullsword.data.HistoryEntity
import com.jrl755.skullsword.data.HistoryRepository
import com.jrl755.skullsword.data.LoreRepository
import com.jrl755.skullsword.domain.Lore
import com.jrl755.skullsword.domain.createAdventure
import com.jrl755.skullsword.domain.createCreature
import com.jrl755.skullsword.domain.createItem
import com.jrl755.skullsword.domain.createLocation
import com.jrl755.skullsword.domain.createSite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class GeneratorKind(
    val label: String,
    @DrawableRes val iconRes: Int,
) {
    ITEM("Magic Item", R.drawable.ic_category_item),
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

sealed interface LoreLoadState {
    data object Loading : LoreLoadState
    data object Ready : LoreLoadState
    data class Error(val message: String) : LoreLoadState
}

data class GeneratorOutput(
    val kind: GeneratorKind,
    val text: String,
    val savedId: Long? = null,
    val baseWord: String = "",
    val materialChoice: Int = 0,
) {
    val isSaved: Boolean get() = savedId != null
}

class AdventureViewModel(
    private val loreLoader: suspend () -> Lore,
    private val history: HistoryRepository,
    private val rng: Random = Random(System.currentTimeMillis()),
    initialLore: Lore? = null,
) : ViewModel() {

    constructor(
        lore: Lore,
        history: HistoryRepository,
        rng: Random = Random(System.currentTimeMillis()),
    ) : this(
        loreLoader = { lore },
        history = history,
        rng = rng,
        initialLore = lore,
    )

    private var loadedLore: Lore? = initialLore
    private var isSaving: Boolean = false
    private val sessionRolls = mutableListOf<GeneratorOutput>()
    private var sessionIndex: Int = -1

    private val _loreState = MutableStateFlow<LoreLoadState>(
        if (initialLore != null) LoreLoadState.Ready else LoreLoadState.Loading,
    )
    val loreState: StateFlow<LoreLoadState> = _loreState.asStateFlow()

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
                    _loreState.value = LoreLoadState.Ready
                }
                .onFailure { error ->
                    _loreState.value = LoreLoadState.Error(
                        error.message ?: "Failed to load lore inventory",
                    )
                }
        }
    }

    fun generate(kind: GeneratorKind, base: String = "", materialChoice: Int = 0) {
        val lore = loadedLore ?: return
        val cleanBase = if (kind == GeneratorKind.ADVENTURE) "" else base.trim()
        val text = when (kind) {
            GeneratorKind.ITEM -> createItem(rng, lore, cleanBase, materialChoice = materialChoice)
            GeneratorKind.LOCATION -> createLocation(rng, lore, cleanBase)
            GeneratorKind.SITE -> createSite(rng, lore, cleanBase).final
            GeneratorKind.CREATURE -> createCreature(rng, lore, cleanBase)
            GeneratorKind.ADVENTURE -> createAdventure(rng, lore)
        }
        val entry = GeneratorOutput(
            kind = kind,
            text = text,
            baseWord = cleanBase,
            materialChoice = materialChoice,
        )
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

    fun reroll() {
        val current = _output.value ?: return
        generate(current.kind, current.baseWord, current.materialChoice)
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
        if (current.isSaved || isSaving) return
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
                }
            } finally {
                isSaving = false
            }
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            history.delete(id)
            for (i in sessionRolls.indices) {
                if (sessionRolls[i].savedId == id) {
                    sessionRolls[i] = sessionRolls[i].copy(savedId = null)
                }
            }
            val current = _output.value
            if (current != null && current.savedId == id) {
                _output.value = current.copy(savedId = null)
            }
        }
    }

    fun restoreHistoryEntry(entry: HistoryEntity) {
        viewModelScope.launch {
            val newId = history.save(
                kind = entry.kind,
                text = entry.text,
                generatedAt = entry.generatedAt,
            )
            for (i in sessionRolls.indices) {
                val roll = sessionRolls[i]
                if (!roll.isSaved && roll.kind.name == entry.kind && roll.text == entry.text) {
                    sessionRolls[i] = roll.copy(savedId = newId)
                }
            }
            val current = _output.value
            if (current != null && !current.isSaved &&
                current.kind.name == entry.kind && current.text == entry.text
            ) {
                _output.value = current.copy(savedId = newId)
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            history.clearAll()
            for (i in sessionRolls.indices) {
                if (sessionRolls[i].savedId != null) {
                    sessionRolls[i] = sessionRolls[i].copy(savedId = null)
                }
            }
            val current = _output.value
            if (current != null && current.savedId != null) {
                _output.value = current.copy(savedId = null)
            }
        }
    }

    private fun publishSessionState() {
        _output.value = sessionRolls.getOrNull(sessionIndex)
        _canGoBack.value = sessionIndex > 0
        _canGoForward.value = sessionIndex in 0 until sessionRolls.lastIndex
    }

    companion object {
        private const val MAX_SESSION_ROLLS = 50

        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return viewModelFactory {
                initializer {
                    val loreRepo = LoreRepository(appContext)
                    val historyRepo = HistoryRepository(AppDatabase.get(appContext).historyDao())
                    AdventureViewModel(
                        loreLoader = { loreRepo.loadAsync() },
                        history = historyRepo,
                    )
                }
            }
        }
    }
}
