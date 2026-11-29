package io.zrok.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import io.zrok.android.data.model.BackendMode
import io.zrok.android.data.model.ShareMode
import io.zrok.android.data.model.ShareParams
import io.zrok.android.service.TunnelController
import io.zrok.android.util.ServiceLocator

private val HOSTED_MODES = setOf(
    BackendMode.TCP_TUNNEL,
    BackendMode.UDP_TUNNEL,
    BackendMode.SOCKS,
    BackendMode.DRIVE,
)

@Composable
fun CreateShareScreen(onCreated: () -> Unit) {
    val repository = ServiceLocator.repository
    val environment by repository.environment.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var shareMode by remember { mutableStateOf(ShareMode.PUBLIC) }
    var backendMode by remember { mutableStateOf(BackendMode.PROXY) }
    var target by remember { mutableStateOf("") }
    var socksUser by remember { mutableStateOf("") }
    var socksPass by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val targetLabel = when (backendMode) {
        BackendMode.PROXY -> "Target URL (https://example.com)"
        BackendMode.WEB -> "Directory to serve"
        BackendMode.TCP_TUNNEL, BackendMode.UDP_TUNNEL -> "Target host:port (127.0.0.1:8080)"
        BackendMode.SOCKS -> "No target required"
        BackendMode.DRIVE -> "Root directory to share"
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("New share", style = MaterialTheme.typography.headlineSmall)

            if (!environment.enabled) {
                Text(
                    "The environment is not enabled yet. Enable it first from the Environment tab.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Text("Share mode", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareMode.entries.forEach { mode ->
                    FilterChip(
                        selected = shareMode == mode,
                        onClick = { shareMode = mode },
                        label = { Text(mode.wire) },
                    )
                }
            }

            Text("Backend mode", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BackendMode.entries.forEach { mode ->
                    FilterChip(
                        selected = backendMode == mode,
                        onClick = { backendMode = mode },
                        label = { Text(mode.label) },
                    )
                }
            }

            if (backendMode != BackendMode.SOCKS) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text(targetLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OutlinedTextField(
                    value = socksUser,
                    onValueChange = { socksUser = it },
                    label = { Text("Username (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = socksPass,
                    onValueChange = { socksPass = it },
                    label = { Text("Password (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = {
                    busy = true
                    val params = ShareParams(
                        shareMode = shareMode,
                        backendMode = backendMode,
                        target = target.trim(),
                        socksUsername = socksUser.takeIf { it.isNotBlank() },
                        socksPassword = socksPass.takeIf { it.isNotBlank() },
                    )
                    scope.launch {
                        repository.createShare(params)
                            .onSuccess { record ->
                                if (record.backendMode in HOSTED_MODES) {
                                    TunnelController.host(context, record)
                                }
                                onCreated()
                            }
                            .onFailure { snackbar.showSnackbar("Failed: ${it.message}") }
                        busy = false
                    }
                },
                enabled = !busy &&
                    environment.enabled &&
                    (backendMode == BackendMode.SOCKS || target.isNotBlank()),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (busy) "Creating..." else "Create share")
            }

            Text(
                "Public shares get a URL anyone can reach. Private shares are only " +
                    "accessible to zrok users you grant access to.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
