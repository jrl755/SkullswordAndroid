package com.jrl755.skullsword.domain

import com.jrl755.skullsword.sampleLore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/**
 * Distribution trip-wires + smoke tests for the generator port.
 *
 * Mirrors `tests/test_generators.py` in the Python reference. The
 * two formerly-buggy bands in the Python source (createLocation
 * tail off-by-one at die_roll==5, createSite tail at die_roll==10)
 * have their proportions pinned here so any future band-weight
 * regression trips.
 */
class GeneratorsTest {

    private fun classifyLocationTail(result: String): String = when {
        "of the Descriptor Geoofthe" in result -> "of_the_descriptor"
        "of the Geoofthe" in result -> "of_the"
        "of Ofval" in result -> "of"
        else -> "none"
    }

    private fun classifySiteTail(result: String): String = when {
        "of the Descriptor Oftheval" in result -> "of_the_descriptor"
        "of the Persondesc2 Oftheval" in result -> "of_the_person_desc"
        "of the Oftheval" in result -> "of_the"
        "of Ofval" in result -> "of"
        else -> "none"
    }

    private fun assertBandProportions(
        counts: Map<String, Int>,
        expected: Map<String, Double>,
        tolerance: Double = 0.02,
    ) {
        val total = counts.values.sum()
        expected.forEach { (label, expectedProportion) ->
            val observed = (counts[label] ?: 0).toDouble() / total
            assertTrue(
                "band $label: observed=$observed expected=$expectedProportion",
                abs(observed - expectedProportion) < tolerance,
            )
        }
    }

    @Test
    fun `createLocation tail band distribution`() {
        val rng = Random(42)
        val counts = mutableMapOf(
            "none" to 0, "of" to 0, "of_the" to 0, "of_the_descriptor" to 0
        )
        val samples = 5000
        repeat(samples) {
            counts.merge(classifyLocationTail(createLocation(rng, sampleLore)), 1, Int::plus)
        }
        assertBandProportions(
            counts,
            mapOf("none" to 0.05, "of" to 0.35, "of_the" to 0.30, "of_the_descriptor" to 0.30),
        )
    }

    @Test
    fun `createSite tail band distribution`() {
        val rng = Random(42)
        val counts = mutableMapOf(
            "none" to 0, "of" to 0, "of_the" to 0,
            "of_the_person_desc" to 0, "of_the_descriptor" to 0,
        )
        val samples = 5000
        repeat(samples) {
            counts.merge(classifySiteTail(createSite(rng, sampleLore).final), 1, Int::plus)
        }
        assertBandProportions(
            counts,
            mapOf(
                "none" to 0.10, "of" to 0.20, "of_the" to 0.30,
                "of_the_person_desc" to 0.10, "of_the_descriptor" to 0.30,
            ),
        )
    }

    @Test
    fun `createCreature uses base word when supplied`() {
        val rng = Random(0)
        val result = createCreature(rng, sampleLore, base = "Dragon")
        assertTrue("missing base word in: $result", "Dragon" in result)
    }

    @Test
    fun `createSite returns in clause matching plurality`() {
        val rng = Random(0)
        assertEquals("in that Castle", createSite(rng, sampleLore, base = "Castle").inClause)
        assertEquals("in those Caves", createSite(rng, sampleLore, base = "Caves").inClause)
        // Singular nouns ending in -ss / -is / -us should not trigger plural "those"
        assertEquals("in that Acropolis", createSite(rng, sampleLore, base = "Acropolis").inClause)
        assertEquals("in that Fortress", createSite(rng, sampleLore, base = "Fortress").inClause)
        assertEquals("in that Abyss", createSite(rng, sampleLore, base = "Abyss").inClause)
        assertEquals("in those Ruins", createSite(rng, sampleLore, base = "Ruins").inClause)
    }

    @Test
    fun `generators trim base word and ignore blank base`() {
        val rng = Random(42)
        val trimmedCreature = createCreature(rng, sampleLore, base = "  dragon  ")
        assertEquals("The Cdescr Dragon of Ctail", trimmedCreature)

        val blankCreature = createCreature(rng, sampleLore, base = "   ")
        assertEquals("The Cdescr Ctype of Ctail", blankCreature)

        val blankLocation = createLocation(rng, sampleLore, base = "   ")
        assertTrue("expected lore fallback in: $blankLocation", "Geography" in blankLocation)
    }

    @Test
    fun `createLocation and createSite have no leading or trailing whitespace`() {
        val rng = Random(42)
        repeat(500) {
            val loc = createLocation(rng, sampleLore)
            assertEquals("unexpected edge whitespace in: '$loc'", loc.trim(), loc)
            val site = createSite(rng, sampleLore)
            assertEquals("unexpected edge whitespace in: '${site.final}'", site.final.trim(), site.final)
        }
    }

    @Test
    fun `createItem with user-specified hard material includes Hardmat`() {
        val rng = Random(0)
        val results = (1..100).map { createItem(rng, sampleLore, base = "Sword", materialChoice = 1) }
        results.forEach {
            assertTrue("missing base word in: $it", "Sword" in it)
            assertFalse("unexpected soft material in: $it", "Softmat" in it)
        }
        assertTrue(
            "expected >=1 result with 'Hardmat'; got ${results.count { "Hardmat" in it }}/100",
            results.any { "Hardmat" in it },
        )
    }

    @Test
    fun `createItem with user-specified soft material includes Softmat`() {
        val rng = Random(0)
        val results = (1..100).map { createItem(rng, sampleLore, base = "Cloak", materialChoice = 2) }
        results.forEach {
            assertTrue("missing base word in: $it", "Cloak" in it)
            assertFalse("unexpected hard material in: $it", "Hardmat" in it)
        }
        assertTrue(
            "expected >=1 result with 'Softmat'; got ${results.count { "Softmat" in it }}/100",
            results.any { "Softmat" in it },
        )
    }

    @Test
    fun `createItem with default materialChoice and base word samples both hard and soft`() {
        val rng = Random(42)
        val results = (1..200).map { createItem(rng, sampleLore, base = "Relic", materialChoice = 0) }
        assertTrue("expected Hardmat among random materials", results.any { "Hardmat" in it })
        assertTrue("expected Softmat among random materials", results.any { "Softmat" in it })
    }

    @Test
    fun `smoke each generator returns non-empty`() {
        val rng = Random(42)
        assertTrue(createCreature(rng, sampleLore).isNotEmpty())
        assertTrue(createLocation(rng, sampleLore).isNotEmpty())
        val site = createSite(rng, sampleLore)
        assertTrue(site.final.isNotEmpty() && site.inClause.isNotEmpty())
        assertTrue(createItem(rng, sampleLore).isNotEmpty())
        assertTrue(createSetup(rng, sampleLore, "person").isNotEmpty())
        assertTrue(createAdventure(rng, sampleLore).isNotEmpty())
    }

    @Test
    fun `createAdventure capitalizes belief sentence avoids double spaces and avoids repeated belief`() {
        val multiBeliefLore = sampleLore + mapOf(
            "belief_list" to listOf("it is said", "rumors say"),
        )
        val rng = Random(42)
        repeat(50) {
            val adventure = createAdventure(rng, multiBeliefLore)
            assertFalse("unexpected double space in: $adventure", "  " in adventure)
            assertTrue(
                "expected capitalized belief sentence in: $adventure",
                ". It is said that " in adventure || ". Rumors say that " in adventure,
            )
            // When two beliefs exist, item belief and creature belief should not repeat.
            if (". It is said that " in adventure) {
                assertTrue("expected distinct creature belief in: $adventure", "that rumors say that " in adventure)
            } else {
                assertTrue("expected distinct creature belief in: $adventure", "that it is said that " in adventure)
            }
        }
    }

    @Test
    fun `rerollAdventureDraft preserves locked slots and rerolls unlocked slots`() {
        val richLore = sampleLore + mapOf(
            "geography_list" to listOf("Peaks", "Marshes", "Tundra", "Desert", "Canyon"),
            "location_list" to listOf("Citadel", "Catacombs", "Sanctum", "Vault", "Spire"),
            "hard_item_list" to listOf("Sword", "Crown", "Chalice", "Scepter", "Shield"),
            "creature_type_list" to listOf("Dragon", "Lich", "Hydra", "Wraith", "Kraken"),
        )
        val rng = Random(42)
        val initial = createAdventureDraft(rng, richLore)
        val withLocks = initial.copy(locked = setOf(AdventureSlot.SITE, AdventureSlot.ITEM))

        val rerolled = rerollAdventureDraft(rng, richLore, withLocks, targetSlot = null)
        assertEquals(initial.site, rerolled.site)
        assertEquals(initial.item, rerolled.item)
        assertEquals(withLocks.locked, rerolled.locked)
        assertTrue(rerolled.render().isNotEmpty())
    }

    @Test
    fun `rerollAdventureDraft with targetSlot changes only that slot`() {
        val richLore = sampleLore + mapOf(
            "creature_type_list" to (1..30).map { "Monster$it" },
            "geography_list" to (1..30).map { "Region$it" },
        )
        val rng = Random(7)
        val initial = createAdventureDraft(rng, richLore)
        val updated = rerollAdventureDraft(rng, richLore, initial, targetSlot = AdventureSlot.CREATURE)

        assertEquals(initial.person, updated.person)
        assertEquals(initial.setup, updated.setup)
        assertEquals(initial.location, updated.location)
        assertEquals(initial.site, updated.site)
        assertEquals(initial.item, updated.item)
        assertTrue("expected creature to reroll", initial.creature != updated.creature)
    }

    @Test
    fun `fixIndefiniteArticle fixes a overcast while keeping consonant-sound exceptions`() {
        assertEquals("an overcast", "a overcast".fixIndefiniteArticle())
        assertEquals("An eerie", "A eerie".fixIndefiniteArticle())
        assertEquals("a one-eyed", "a one-eyed".fixIndefiniteArticle())
        assertEquals("a warm", "a warm".fixIndefiniteArticle())

        val overcastLore = sampleLore + mapOf("day_desc_list" to listOf("a overcast"))
        val setup = createSetup(Random(0), overcastLore, "bard")
        assertTrue("expected 'On an overcast' in: $setup", setup.startsWith("On an overcast "))
    }
}
