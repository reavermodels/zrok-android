package io.zrok.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import io.zrok.android.data.model.AccessRecord
import io.zrok.android.service.TunnelController
import io.zrok.android.ui.components.EmptyState
import io.zrok.android.ui.components.KeyValueRow
import io.zrok.android.ui.components.StatusDot
import io.zrok.android.util.ServiceLocator

@Composable
fun AccessScreen() {
    val repository = ServiceLocator.repository
    val environment by repository.environment.collectAsState()
    val accesses by repository.accesses.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var shareToken by remember { mutableStateOf("") }
    var bindAddress by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Access private share", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = shareToken,
                onValueChange = { shareToken = it },
                label = { Text("Share token") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = bindAddress,
                onValueChange = { bindAddress = it },
                label = { Text("Local bind address (optional, e.g. 0.0.0.0:9191)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    busy = true
                    val token = shareToken.trim()
                    val bind = bindAddress.trim()
                    scope.launch {
                        repository.createAccess(token, bind)
                            .onSuccess { record ->
                                TunnelController.accessPrivate(context, record.shareToken, bind)
                                shareToken = ""
                            }
                            .onFailure { snackbar.showSnackbar("Failed: ${it.message}") }
                        busy = false
                    }
                },
                enabled = !busy && environment.enabled && shareToken.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (busy) "Connecting..." else "Access share")
            }

            if (accesses.isEmpty()) {
                EmptyState(
                    "No active accesses",
                    "Enter a share token from another zrok user to connect.",
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(accesses, key = { it.shareToken + it.createdAt }) { access ->
                        AccessCard(
                            access = access,
                            onDisconnect = {
                                TunnelController.stopAccess(context, access.shareToken)
                                scope.launch {
                                    repository.deleteAccess(access)
                                        .onFailure {
                                            snackbar.showSnackbar("Failed: ${it.message}")
                                        }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessCard(access: AccessRecord, onDisconnect: () -> Unit) {
    Card {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusDot(active = access.active)
                Text(access.shareToken, style = MaterialTheme.typography.titleSmall)
            }
            KeyValueRow("Bind", access.bindAddress)
            OutlinedButton(onClick = onDisconnect) { Text("Disconnect") }
        }
    }
}
