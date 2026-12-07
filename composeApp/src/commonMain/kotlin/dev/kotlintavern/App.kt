package dev.kotlintavern

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Phase 0 placeholder UI. Phase 3 replaces this with the real chat
 * screen, character list, lorebook editor and settings — driven by
 * the shared domain models in `:shared`.
 */
@Composable
fun App() {
    MaterialTheme {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("KotlinTavern", style = MaterialTheme.typography.headlineMedium)
            Text(
                "SillyTavern, reimplemented in Kotlin + Compose Multiplatform.\n" +
                    "Phase 0: scaffold + CI. Chat UI lands in Phase 3 — " +
                    "see docs/ROADMAP.md.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
