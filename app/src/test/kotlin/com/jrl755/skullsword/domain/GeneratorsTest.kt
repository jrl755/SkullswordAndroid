package com.jrl755.skullsword.domain

import org.junit.Assert.assertEquals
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

    // Distinctive single-element lists make output classification
    // unambiguous: every lore string occurs in exactly one list, so
    // we can pattern-match the band that produced an output.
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
        val singular = createSite(rng, sampleLore, base = "Castle")
        assertEquals("in that Castle", singular.inClause)

        val plural = createSite(rng, sampleLore, base = "Caves")
        assertEquals("in those Caves", plural.inClause)
    }

    @Test
    fun `createItem with user-specified hard material includes Hardmat`() {
        // Force materialChoice=1 (hard) and head_kind != descriptor_only by retrying.
        // Easier: run 100 times and assert >0 results contain "Hardmat" when material=1.
        val rng = Random(0)
        val results = (1..100).map { createItem(rng, sampleLore, base = "Sword", materialChoice = 1) }
        results.forEach { assertTrue("missing base word in: $it", "Sword" in it) }
        assertTrue(
            "expected >=1 result with 'Hardmat'; got ${results.count { "Hardmat" in it }}/100",
            results.any { "Hardmat" in it },
        )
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
}
