package com.jrl755.skullsword.data

import android.content.Context
import com.jrl755.skullsword.domain.Lore
import org.apache.commons.csv.CSVFormat
import java.io.Reader

/**
 * Loads the lore inventory from `assets/lore.csv` and exposes it as
 * a Map<String, List<String>> (one entry per non-empty cell). Uses
 * Apache Commons CSV, which is RFC-4180 correct — quoted fields
 * containing commas, newlines, or embedded quotes round-trip
 * intact.
 *
 * The Android entry point is [load]. Tests construct a Reader
 * directly via [fromReader] to avoid an Android Context dependency.
 */
class LoreRepository(private val context: Context) {

    fun load(): Lore =
        context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use(::fromReader)

    companion object {
        const val ASSET_NAME = "lore.csv"

        /** Parse a CSV stream and return its column-keyed Lore map. */
        fun fromReader(reader: Reader): Lore {
            val format = CSVFormat.RFC4180.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build()
            val parser = format.parse(reader)
            val headers = parser.headerMap.keys.toList()
            val lore = headers.associateWith { mutableListOf<String>() }
            for (record in parser) {
                for (header in headers) {
                    val value = record.get(header)
                    if (value.isNotEmpty()) lore.getValue(header).add(value)
                }
            }
            return lore
        }
    }
}
