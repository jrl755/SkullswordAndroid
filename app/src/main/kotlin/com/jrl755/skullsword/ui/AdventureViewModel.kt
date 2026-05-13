package com.jrl755.skullsword.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jrl755.skullsword.data.HistoryEntity
import com.jrl755.skullsword.data.HistoryRepository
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

enum class GeneratorKind { ITEM, LOCATION, SITE, CREATURE, ADVENTURE }

data class GeneratorOutput(val kind: GeneratorKind, val text: String)

class AdventureViewModel(
    private val lore: Lore,
    private val history: HistoryRepository,
    private val rng: Random = Random(System.currentTimeMillis()),
) : ViewModel() {

    private val _output = MutableStateFlow<GeneratorOutput?>(null)
    val output: StateFlow<GeneratorOutput?> = _output.asStateFlow()

    val savedHistory: StateFlow<List<HistoryEntity>> = history.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = emptyList(),
        )

    fun generate(kind: GeneratorKind, base: String = "") {
        val text = when (kind) {
            GeneratorKind.ITEM -> createItem(rng, lore, base, materialChoice = 1)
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
        viewModelScope.launch {
            history.save(kind = current.kind.name, text = current.text)
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { history.delete(id) }
    }
}
