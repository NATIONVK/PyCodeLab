package com.nationvk.pythonmaster.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun DashboardScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("PYTHON MASTER", style = MaterialTheme.typography.headlineMedium)
        Text("LEARN. CODE. PRACTICE. BUILD.", color = MaterialTheme.colorScheme.secondary)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your learning journey starts here", style = MaterialTheme.typography.titleLarge)
                Text("Complete your first lesson to begin tracking real progress.")
            }
        }
        Text("No learning activity yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
