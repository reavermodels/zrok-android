package io.zrok.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.zrok.android.ui.components.KeyValueRow
import io.zrok.android.util.ServiceLocator

@Composable
fun SettingsScreen() {
    val repository = ServiceLocator.repository
    val state by repository.environment.collectAsState()
    var endpoint by remember(state.apiEndpoint) { mutableStateOf(state.apiEndpoint) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("zrok API endpoint", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("API endpoint") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "For self-hosted zrok instances; the public service is https://api.zrok.io. " +
                        "Changing it requires the environment to be re-enabled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { repository.saveApiEndpoint(endpoint.trim()) }) {
                    Text("Save")
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("About", style = MaterialTheme.typography.titleMedium)
                KeyValueRow("App", "zrok for Android 0.1.0")
                KeyValueRow("SDK", "zrok-kotlin-sdk v0.2.0")
                KeyValueRow("Built on", "OpenZiti zero-trust overlay")
                Text(
                    "Clean-room Android client inspired by zrok (Apache-2.0, (c) NetFoundry). " +
                        "Powered by zrok-kotlin-sdk (Apache-2.0, (c) aldan9610).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
