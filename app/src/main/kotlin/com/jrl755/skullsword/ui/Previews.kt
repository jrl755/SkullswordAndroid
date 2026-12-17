package com.jrl755.skullsword.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.jrl755.skullsword.data.HistoryDao
import com.jrl755.skullsword.data.HistoryEntity
import com.jrl755.skullsword.data.HistoryRepository
import com.jrl755.skullsword.data.ThemeMode
import com.jrl755.skullsword.domain.Lore
import com.jrl755.skullsword.ui.theme.SkullswordTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.random.Random

private val previewLore: Lore = mapOf(
    "belief_list" to listOf("it is said", "legends hold"),
    "creature_descriptor_list" to listOf("Shadowed"),
    "creature_tail_list" to listOf("Ruin"),
    "creature_type_list" to listOf("Wyrm"),
    "day_desc_list" to listOf("a brisk"),
    "descriptor_list" to listOf("Cursed"),
    "direction_list" to listOf("north"),
    "dwelling_list" to listOf("guards that place"),
    "geo_descriptor_list" to listOf("Shattered"),
    "geo_of_the_list" to listOf("Peaks"),
    "geography_list" to listOf("Highlands"),
    "hard_item_list" to listOf("Blade"),
    "hard_material_list" to listOf("Adamantine"),
    "how_met_list" to listOf("are approached by"),
    "how_tell_list" to listOf("whispers to you"),
    "how_travel_list" to listOf("journey"),
    "location_list" to listOf("Citadel"),
    "meeting_list" to listOf("at a crossroads"),
    "of_item_list" to listOf("Shadows"),
    "of_list" to listOf("Ash"),
    "of_the_list" to listOf("Fallen"),
    "person_desc_list" to listOf("a hooded"),
    "person_desc_list2" to listOf("exiled"),
    "person_list" to listOf("Scholar"),
    "placement_list" to listOf("stands"),
    "placement_list2" to listOf("rests"),
    "proximity_list" to listOf("beyond"),
    "soft_item_list" to listOf("Cloak"),
    "soft_material_list" to listOf("Velvet"),
    "time_list" to listOf("evening"),
    "warning_list" to listOf("cautions"),
)

private class PreviewHistoryDao(initial: List<HistoryEntity> = emptyList()) : HistoryDao {
    private val flow = MutableStateFlow(initial)
    override suspend fun insert(entry: HistoryEntity): Long = entry.id
    override fun observeAll(): Flow<List<HistoryEntity>> = flow
    override suspend fun updateNote(id: Long, note: String) = Unit
    override suspend fun delete(id: Long) = Unit
    override suspend fun clearAll() = Unit
}

private fun previewViewModel(withOutput: Boolean = true): AdventureViewModel {
    val sampleEntries = listOf(
        HistoryEntity(
            id = 1,
            kind = GeneratorKind.ITEM.name,
            text = "The Cursed Adamantine Blade of Shadows",
            generatedAt = 1_778_600_000_000L,
            note = "Boss vault reward for Session 4",
        ),
        HistoryEntity(
            id = 2,
            kind = GeneratorKind.CREATURE.name,
            text = "The Shadowed Wyrm of Ruin",
            generatedAt = 1_778_500_000_000L,
        ),
    )
    return AdventureViewModel(
        lore = previewLore,
        history = HistoryRepository(PreviewHistoryDao(sampleEntries)),
        rng = Random(42),
    ).apply {
        if (withOutput) generate(GeneratorKind.ADVENTURE)
    }
}

@Preview(name = "Forge — Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Forge — Light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable
private fun GeneratorScreenPhonePreview() {
    SkullswordTheme {
        GeneratorScreen(viewModel = previewViewModel())
    }
}

@Preview(
    name = "Forge — Tablet Two-Pane",
    widthDp = 840,
    heightDp = 520,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
private fun GeneratorScreenTabletPreview() {
    SkullswordTheme(darkTheme = true) {
        GeneratorScreen(viewModel = previewViewModel())
    }
}

@Preview(name = "History — Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "History — Light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    SkullswordTheme {
        HistoryScreen(viewModel = previewViewModel(withOutput = false))
    }
}

@Preview(name = "Settings — Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun SettingsSheetPreview() {
    SkullswordTheme(darkTheme = true) {
        SettingsBottomSheet(
            themeMode = ThemeMode.DARK,
            versionName = "1.0.0",
            loreStats = LoreStats(categories = 31, entries = 4023),
            onSelectTheme = {},
            onDismissRequest = {},
        )
    }
}
