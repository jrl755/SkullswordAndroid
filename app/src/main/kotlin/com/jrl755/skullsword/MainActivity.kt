package com.jrl755.skullsword

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jrl755.skullsword.data.LoreRepository
import com.jrl755.skullsword.domain.weightedChoice
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lore = LoreRepository(this).load()
        setContent {
            MaterialTheme {
                HelloDiceScreen(
                    categoryCount = lore.size,
                    entryCount = lore.values.sumOf { it.size },
                )
            }
        }
    }
}

@Composable
fun HelloDiceScreen(categoryCount: Int, entryCount: Int) {
    val rng = remember { Random(System.currentTimeMillis()) }
    var sample by remember { mutableStateOf<String?>(null) }
    val demoBands = listOf(5 to "rare", 35 to "common", 30 to "uncommon", 30 to "epic")

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Skullsword's Adventure Creator")
            Text("Loaded $categoryCount categories, $entryCount entries")
            Button(onClick = { sample = rng.weightedChoice(demoBands) }) {
                Text("Roll weightedChoice")
            }
            sample?.let { Text("Got: $it") }
        }
    }
}
