package com.jrl755.skullsword.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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

enum class GeneratorKind(val label: String) {
    ITEM("Magic Item"),
    LOCATION("Geographic Location"),
    SITE("Adventure Site"),
    CREATURE("Monstrous Creature"),
    ADVENTURE("Full Adventure");

    companion object {
        fun displayLabel(name: String): String =
            runCatching { valueOf(name).label }.getOrDefault(name)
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

    private val _loreState = MutableStateFlow<LoreLoadState>(
        if (initialLore != null) LoreLoadState.Ready else LoreLoadState.Loading,
    )
    val loreState: StateFlow<LoreLoadState> = _loreState.asStateFlow()

    private val _output = MutableStateFlow<GeneratorOutput?>(null)
    val output: StateFlow<GeneratorOutput?> = _output.asStateFlow()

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
        val text = when (kind) {
            GeneratorKind.ITEM -> createItem(rng, lore, base, materialChoice = materialChoice)
            GeneratorKind.LOCATION -> createLocation(rng, lore, base)
            GeneratorKind.SITE -> createSite(rng, lore, base).final
            GeneratorKind.CREATURE -> createCreature(rng, lore, base)
            GeneratorKind.ADVENTURE -> createAdventure(rng, lore)
        }
        _output.value = GeneratorOutput(kind, text)
    }

    fun clear() {
        _output.value = null
    }

    fun saveCurrent() {
        val current = _output.value ?: return
        if (current.isSaved || isSaving) return
        isSaving = true
        viewModelScope.launch {
            try {
                val id = history.save(kind = current.kind.name, text = current.text)
                if (_output.value == current) {
                    _output.value = current.copy(savedId = id)
                }
            } finally {
                isSaving = false
            }
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            history.delete(id)
            val current = _output.value
            if (current != null && current.savedId == id) {
                _output.value = current.copy(savedId = null)
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            history.clearAll()
            val current = _output.value
            if (current != null && current.savedId != null) {
                _output.value = current.copy(savedId = null)
            }
        }
    }

    companion object {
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
