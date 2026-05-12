package com.jrl755.skullsword.data

import android.content.Context
import com.jrl755.skullsword.domain.Lore

/**
 * Stub loader for v0. Reads lore.csv from app assets and produces a
 * Map<String, List<String>> mirroring the Python `_load_lore` output.
 *
 * v0 caveat: uses naive String.split(",") which is not RFC-4180
 * correct (mishandles quoted fields containing commas). Port plan
 * Phase 1 swaps in a real CSV reader and adds a test asserting parity
 * with Python counts (31 columns, 4023 values).
 */
class LoreRepository(private val context: Context) {
    fun load(): Lore {
        val lore = mutableMapOf<String, MutableList<String>>()
        context.assets.open("lore.csv").bufferedReader(Charsets.UTF_8).use { reader ->
            val header = reader.readLine()?.split(",") ?: return emptyMap()
            header.forEach { lore[it] = mutableListOf() }
            reader.lineSequence().forEach { line ->
                val values = line.split(",")
                header.forEachIndexed { index, key ->
                    val value = values.getOrNull(index).orEmpty()
                    if (value.isNotEmpty()) lore.getValue(key).add(value)
                }
            }
        }
        return lore
    }
}
