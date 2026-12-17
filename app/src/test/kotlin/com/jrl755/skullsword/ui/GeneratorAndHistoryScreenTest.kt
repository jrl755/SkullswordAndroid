package com.jrl755.skullsword.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ApplicationProvider
import com.jrl755.skullsword.FakeHistoryDao
import com.jrl755.skullsword.SkullswordApp
import com.jrl755.skullsword.data.HistoryRepository
import com.jrl755.skullsword.data.ThemeMode
import com.jrl755.skullsword.data.ThemePreferences
import com.jrl755.skullsword.sampleLore
import com.jrl755.skullsword.ui.theme.SkullswordTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class GeneratorAndHistoryScreenTest {

    // Ensure ComponentActivity is registered under release unit tests too
    // (compose-ui-test-manifest is only merged into debug builds).
    @get:Rule(order = 0)
    val registerTestActivity = object : ExternalResource() {
        override fun before() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val activityInfo = ActivityInfo().apply {
                name = ComponentActivity::class.java.name
                packageName = context.packageName
            }
            Shadows.shadowOf(context.packageManager).addOrUpdateActivity(activityInfo)
            Shadows.shadowOf(context.packageManager).addActivityIfNotPresent(
                ComponentName(context.packageName, ComponentActivity::class.java.name),
            )
        }
    }

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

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
    fun `tapping Geographic Location renders output card above the fold starting with The`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                GeneratorScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithTag("empty_output_card").assertIsDisplayed()
        composeRule.onNodeWithText("Geographic Location").performClick()

        // Output card should be visible without scrolling thanks to compact 2x2 grid.
        composeRule.onNodeWithTag("output_card").assertIsDisplayed()
        composeRule.onNodeWithTag("output_text").assertTextContains("The ", substring = true)
    }

    @Test
    fun `entering and clearing base word works and Monstrous Creature uses base word`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                GeneratorScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithTag("base_word_input").performTextInput("Dragon")
        composeRule.onNodeWithText("Monstrous Creature").performClick()
        composeRule.onNodeWithTag("output_text").assertTextContains("Dragon", substring = true)

        composeRule.onNodeWithContentDescription("Clear base word").performClick()
        composeRule.onNode(hasText("Monstrous Creature") and hasClickAction()).performClick()
        composeRule.onNodeWithTag("output_text").assertTextContains("Ctype", substring = true)
    }

    @Test
    fun `previous and next roll controls navigate session rolls`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                GeneratorScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithText("Item of Mystery").performClick()
        composeRule.onNodeWithText("Adventure Site").performClick()

        composeRule.onNodeWithContentDescription("Previous roll").performClick()
        assertEquals(GeneratorKind.ITEM, vm.output.value?.kind)

        composeRule.onNodeWithContentDescription("Next roll").performClick()
        assertEquals(GeneratorKind.SITE, vm.output.value?.kind)
    }

    @Test
    fun `saving from Generator tab appears on History tab and delete supports Undo`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                SkullswordApp(viewModel = vm)
            }
        }

        // Sword banner replaces the text title on the Generator tab.
        composeRule.onNodeWithTag("skullsword_banner").assertIsDisplayed()

        // Generate and save once (plus verify second tap does not duplicate).
        composeRule.onNodeWithText("Item of Mystery").performClick()
        val savedText = vm.output.value!!.text
        composeRule.onNodeWithContentDescription("Save to history").performClick()
        composeRule.onNodeWithContentDescription("Saved to history").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Saved to history").performClick()

        // Navigate to History tab and verify saved entry.
        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("Saved Adventures (1)").assertIsDisplayed()
        composeRule.onNodeWithText(savedText).assertIsDisplayed()
        assertEquals(1, vm.savedHistory.value.size)

        // Delete the entry, verify empty state, then tap Undo to restore.
        composeRule.onNodeWithContentDescription("Delete").performClick()
        composeRule.onNodeWithText("No saved adventures yet.").assertIsDisplayed()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.onNodeWithText("Saved Adventures (1)").assertIsDisplayed()
        assertEquals(1, vm.savedHistory.value.size)
    }

    @Test
    fun `clear all confirmation dialog removes all saved history entries`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.ITEM)
        vm.saveCurrent()
        vm.generate(GeneratorKind.SITE)
        vm.saveCurrent()

        composeRule.setContent {
            SkullswordTheme {
                HistoryScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithText("Saved Adventures (2)").assertIsDisplayed()
        composeRule.onNodeWithText("Clear all").performClick()
        composeRule.onNodeWithText("Clear history?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_clear_all").performClick()
        composeRule.onNodeWithText("No saved adventures yet.").assertIsDisplayed()
    }

    @Test
    fun `typing base word reveals material picker and Soft material avoids Hardmat`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                GeneratorScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithTag("base_word_input").performTextInput("Cloak")
        composeRule.onNodeWithTag("material_picker_row").assertIsDisplayed()
        composeRule.onNodeWithText("Soft").performClick()
        composeRule.onNode(hasText("Item of Mystery") and hasClickAction()).performClick()

        val text = vm.output.value?.text ?: ""
        assertEquals(true, "Cloak" in text)
        assertEquals(false, "Hardmat" in text)
    }

    @Test
    fun `Roll 5 batch mode supports multi-select and main toolbar Save`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                GeneratorScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithText("Roll 5").performClick()
        composeRule.onNode(hasText("Item of Mystery") and hasClickAction()).performClick()

        composeRule.onNodeWithTag("batch_output_card").assertIsDisplayed()
        composeRule.onNodeWithTag("output_action_toolbar").assertIsDisplayed()
        composeRule.onNodeWithText("Tap items to select").assertIsDisplayed()

        // Tap two items to multi-select, then save via the main toolbar Save button.
        composeRule.onNodeWithTag("batch_item_0").performClick()
        composeRule.onNodeWithTag("batch_item_2").performScrollTo().performClick()
        composeRule.onNodeWithText("2 selected").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Save to history").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Saved to history").assertIsDisplayed()
        composeRule.onNodeWithTag("batch_item_saved_0", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("batch_item_saved_2", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Clear selection and test Select all.
        composeRule.onNodeWithText("Clear").performScrollTo().performClick()
        composeRule.onNodeWithText("Tap items to select").assertIsDisplayed()
        composeRule.onNodeWithText("Select all").performClick()
        composeRule.onNodeWithText("5 selected").assertIsDisplayed()
    }

    @Test
    fun `Full Adventure customize parts allows locking and rerolling individual slot`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                GeneratorScreen(viewModel = vm)
            }
        }

        composeRule.onNode(hasText("Full Adventure") and hasClickAction()).performClick()
        composeRule.onNodeWithTag("customize_parts_toggle").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Lock Adventure Site").performScrollTo().performClick()
        composeRule.onNodeWithText("Customize parts (1 locked)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Reroll Monstrous Guardian").performScrollTo().performClick()
        assertEquals(true, vm.canGoBack.value)
    }

    @Test
    fun `History search category filter and clear filters work`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.ITEM, base = "Chalice")
        vm.saveCurrent()
        vm.generate(GeneratorKind.CREATURE, base = "Wyvern")
        vm.saveCurrent()

        composeRule.setContent {
            SkullswordTheme {
                HistoryScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithText("Saved Adventures (2)").assertIsDisplayed()

        // Filter by category chip.
        composeRule.onNode(hasText("Item of Mystery") and isSelectable()).performClick()
        composeRule.onNodeWithText("Showing 1 of 2").assertIsDisplayed()

        // Search for non-matching term shows empty filter state and Clear filters resets.
        composeRule.onNodeWithTag("history_search_input").performTextInput("zzzzz")
        composeRule.onNodeWithText("No matching adventures.").assertIsDisplayed()
        composeRule.onNodeWithText("Clear filters").performClick()
        composeRule.onNodeWithText("Saved Adventures (2)").assertIsDisplayed()
    }

    @Test
    fun `History edit note dialog saves and renders campaign note`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.SITE)
        vm.saveCurrent()

        composeRule.setContent {
            SkullswordTheme {
                HistoryScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithContentDescription("Edit note").performClick()
        composeRule.onNodeWithTag("note_dialog_input")
            .performSemanticsAction(SemanticsActions.SetText) {
                it(AnnotatedString("Session 4 dungeon"))
            }
        composeRule.onNodeWithTag("note_dialog_save").performClick()
        composeRule.onNodeWithText("Note: Session 4 dungeon").assertIsDisplayed()
    }

    @Test
    fun `History multi-select exports only selected items via Email and Text message`() {
        val (vm, _) = newViewModel()
        vm.generate(GeneratorKind.ITEM, base = "Chalice")
        vm.saveCurrent()
        vm.generate(GeneratorKind.CREATURE, base = "Wyvern")
        vm.saveCurrent()

        composeRule.setContent {
            SkullswordTheme {
                HistoryScreen(viewModel = vm)
            }
        }

        val chaliceEntry = vm.savedHistory.value.first { "Chalice" in it.text }
        composeRule.onNodeWithText("Tap items to select").assertIsDisplayed()

        // Select only the Chalice entry and export via Email.
        composeRule.onNodeWithTag("history_item_${chaliceEntry.id}").performClick()
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()

        composeRule.onNodeWithTag("history_export_button").performClick()
        composeRule.onNodeWithTag("export_option_email").performClick()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val emailIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull("expected email intent to be launched", emailIntent)
        assertEquals(Intent.ACTION_SENDTO, emailIntent.action)
        assertEquals(Uri.parse("mailto:"), emailIntent.data)
        val emailBody = emailIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue("expected selected Chalice in email body: $emailBody", "Chalice" in emailBody)
        assertFalse("did not expect unselected Wyvern in email body: $emailBody", "Wyvern" in emailBody)

        // Export the same selection via Text message (SMS).
        composeRule.onNodeWithTag("history_export_button").performClick()
        composeRule.onNodeWithTag("export_option_sms").performClick()

        val smsIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull("expected SMS intent to be launched", smsIntent)
        assertEquals(Intent.ACTION_SENDTO, smsIntent.action)
        assertEquals(Uri.parse("smsto:"), smsIntent.data)
        val smsBody = smsIntent.getStringExtra("sms_body").orEmpty()
        assertTrue("expected selected Chalice in SMS body: $smsBody", "Chalice" in smsBody)
        assertFalse("did not expect unselected Wyvern in SMS body: $smsBody", "Wyvern" in smsBody)
        assertFalse("SMS should use plain text without Markdown headers: $smsBody", "#" in smsBody)

        // Delete only the selected item and verify the unselected one remains.
        composeRule.onNodeWithTag("history_delete_selected_button").performClick()
        composeRule.onNodeWithText("Saved Adventures (1)").assertIsDisplayed()
        assertEquals(1, vm.savedHistory.value.size)
        assertTrue("Wyvern" in vm.savedHistory.value.single().text)

        // Verify Select all and Clear controls on remaining item.
        composeRule.onNodeWithText("Select all").performClick()
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        composeRule.onNodeWithText("Clear").performClick()
        composeRule.onNodeWithText("Tap items to select").assertIsDisplayed()
    }

    @Test
    fun `Generator Share menu exposes Text message Email and Save to Drive`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                GeneratorScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithText("Item of Mystery").performClick()
        val expectedText = vm.output.value!!.text

        // Open Share bottom sheet and verify all four options, then launch Save to Drive / Files.
        composeRule.onNodeWithContentDescription("Share").performClick()
        composeRule.onNodeWithTag("export_option_sms").assertIsDisplayed()
        composeRule.onNodeWithTag("export_option_email").assertIsDisplayed()
        composeRule.onNodeWithTag("export_option_drive").assertIsDisplayed()
        composeRule.onNodeWithTag("export_option_quick_share").assertIsDisplayed()
        composeRule.onNodeWithTag("export_option_drive").performClick()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val createDocIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull("expected CreateDocument intent", createDocIntent)
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, createDocIntent.action)
        assertEquals("text/plain", createDocIntent.type)
        assertEquals("skullsword-item.txt", createDocIntent.getStringExtra(Intent.EXTRA_TITLE))

        // Test Quick Share option launches share intent.
        composeRule.onNodeWithContentDescription("Share").performClick()
        composeRule.onNodeWithTag("export_option_quick_share").performClick()
        val quickShareIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull("expected Quick Share intent", quickShareIntent)
        assertTrue(
            "expected ACTION_SEND or ACTION_CHOOSER, got ${quickShareIntent.action}",
            quickShareIntent.action == Intent.ACTION_SEND || quickShareIntent.action == Intent.ACTION_CHOOSER,
        )

        // Also test Text message from Generator.
        composeRule.onNodeWithContentDescription("Share").performClick()
        composeRule.onNodeWithTag("export_option_sms").performClick()
        val smsIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull("expected SMS intent", smsIntent)
        assertEquals(Intent.ACTION_SENDTO, smsIntent.action)
        assertEquals(Uri.parse("smsto:"), smsIntent.data)
        assertEquals(expectedText, smsIntent.getStringExtra("sms_body"))
    }

    @Test
    fun `Settings sheet switches theme mode and ThemePreferences persists choice`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ThemePreferences(context)
        prefs.save(ThemeMode.SYSTEM)
        assertEquals(ThemeMode.SYSTEM, prefs.load())

        val (vm, _) = newViewModel()
        var selectedTheme = ThemeMode.SYSTEM
        composeRule.setContent {
            SkullswordTheme {
                SkullswordApp(
                    viewModel = vm,
                    themeMode = selectedTheme,
                    onSelectTheme = { mode ->
                        selectedTheme = mode
                        prefs.save(mode)
                    },
                )
            }
        }

        composeRule.onNodeWithText("Forge").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithText("Settings & About").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_mode_DARK").performClick()

        assertEquals(ThemeMode.DARK, selectedTheme)
        assertEquals(ThemeMode.DARK, prefs.load())
    }

    @Test
    @Config(sdk = [34], qualifiers = "w840dp-h520dp")
    fun `GeneratorScreen uses two-pane layout on wide landscape and tablet screens`() {
        val (vm, _) = newViewModel()
        composeRule.setContent {
            SkullswordTheme {
                Box(modifier = Modifier.size(width = 840.dp, height = 520.dp)) {
                    GeneratorScreen(viewModel = vm)
                }
            }
        }

        composeRule.onNodeWithTag("two_pane_layout").assertIsDisplayed()
        composeRule.onNodeWithText("Geographic Location").performClick()
        composeRule.onNodeWithTag("output_card").assertIsDisplayed()
        composeRule.onNodeWithTag("output_text").assertTextContains("The ", substring = true)
    }
}
