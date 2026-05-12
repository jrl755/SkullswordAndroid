package com.jrl755.skullsword

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.jrl755.skullsword.data.LoreRepository
import com.jrl755.skullsword.ui.AdventureViewModel
import com.jrl755.skullsword.ui.GeneratorScreen

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: AdventureViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lore = LoreRepository(this).load()
        viewModel = AdventureViewModel(lore)
        setContent {
            MaterialTheme {
                GeneratorScreen(viewModel = viewModel)
            }
        }
    }
}
