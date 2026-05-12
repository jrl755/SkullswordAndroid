package com.jrl755.skullsword.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.StringReader

/**
 * Parity-based regression tests for the CSV loader.
 *
 * The 31/4023 invariant ties this Android port to the Python
 * reference. CRITICAL_FIXES_PLAN.md v6 (Phase 4) recorded those
 * counts after exporting the Google Sheet to lore.csv; if either
 * the data file or the parser regresses, this test fails before
 * any generator sees a malformed Lore.
 */
class LoreRepositoryTest {

    @Test
    fun `parity_with_python_loader 31 keys 4023 values`() {
        val csvPath = File("src/main/assets/lore.csv")
        assertTrue("lore.csv not found at expected unit-test path: $csvPath", csvPath.exists())
        val lore = csvPath.reader(Charsets.UTF_8).use(LoreRepository.Companion::fromReader)
        assertEquals(31, lore.size)
        assertEquals(4023, lore.values.sumOf { it.size })
    }

    @Test
    fun `handles_embedded_comma in quoted field`() {
        val csv = """
            colA,colB
            "Smith, the Bold",plain
            ,trailing
        """.trimIndent()
        val lore = LoreRepository.fromReader(StringReader(csv))
        assertEquals(listOf("Smith, the Bold"), lore["colA"])
        assertEquals(listOf("plain", "trailing"), lore["colB"])
    }

    @Test
    fun `skips empty cells`() {
        val csv = """
            a,b
            1,
            ,2
            3,4
        """.trimIndent()
        val lore = LoreRepository.fromReader(StringReader(csv))
        assertEquals(listOf("1", "3"), lore["a"])
        assertEquals(listOf("2", "4"), lore["b"])
    }
}
