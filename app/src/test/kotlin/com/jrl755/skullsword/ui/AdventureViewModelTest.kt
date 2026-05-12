package com.jrl755.skullsword.ui

import com.jrl755.skullsword.domain.Lore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AdventureViewModelTest {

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

    private fun newViewModel() = AdventureViewModel(sampleLore, rng = Random(42))

    @Test
    fun `initial output is null`() {
        val vm = newViewModel()
        assertNull(vm.output.value)
    }

    @Test
    fun `generate location produces non-empty output of correct kind`() {
        val vm = newViewModel()
        vm.generate(GeneratorKind.LOCATION)
        val out = vm.output.value
        assertNotNull(out)
        assertEquals(GeneratorKind.LOCATION, out?.kind)
        assertTrue("expected non-empty text", out?.text?.isNotEmpty() == true)
    }

    @Test
    fun `generate adventure produces text containing setup + creature components`() {
        val vm = newViewModel()
        vm.generate(GeneratorKind.ADVENTURE)
        val text = vm.output.value?.text
        assertNotNull(text)
        // Adventure threads several lore lists; check for distinctive markers from sampleLore
        assertTrue("missing PERSON in: $text", text!!.lowercase().contains("person"))
        assertTrue("missing CTAIL/Ctail in: $text", text.contains("Ctail"))
    }

    @Test
    fun `clear resets output to null`() {
        val vm = newViewModel()
        vm.generate(GeneratorKind.CREATURE)
        assertNotNull(vm.output.value)
        vm.clear()
        assertNull(vm.output.value)
    }

    @Test
    fun `successive generate calls update output`() {
        val vm = newViewModel()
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
        val vm = newViewModel()
        vm.generate(GeneratorKind.CREATURE, base = "Dragon")
        val text = vm.output.value?.text
        assertNotNull(text)
        assertTrue("base word missing: $text", text!!.contains("Dragon"))
    }
}
