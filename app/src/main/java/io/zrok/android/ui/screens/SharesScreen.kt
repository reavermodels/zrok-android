package io.zrok.android.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import io.zrok.android.data.model.BackendMode
import io.zrok.android.data.model.ShareRecord
import io.zrok.android.service.TunnelController
import io.zrok.android.ui.components.EmptyState
import io.zrok.android.ui.components.ShareModeBadge
import io.zrok.android.util.ServiceLocator

private val HOSTED_MODES = setOf(
    BackendMode.TCP_TUNNEL,
    BackendMode.UDP_TUNNEL,
    BackendMode.SOCKS,
    BackendMode.DRIVE,
)

@Composable
fun SharesScreen(onCreateShare: () -> Unit) {
    val repository = ServiceLocator.repository
    val shares by repository.shares.collectAsState()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<ShareRecord?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateShare,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("New share") },
            )
        },
    ) { padding ->
        if (shares.isEmpty()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
            ) {
                EmptyState("No shares yet", "Create one to expose a local service through zrok.")
            }
        } else {
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(shares, key = { it.token }) { share ->
                    ShareCard(
                        share = share,
                        onHostToggle = {
                            if (share.hosting) {
                                TunnelController.stopHosting(context, share.token)
                            } else {
                                TunnelController.host(context, share)
                            }
                        },
                        onCopy = { endpoint ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("zrok share", endpoint))
                            scope.launch { snackbar.showSnackbar("Copied to clipboard") }
                        },
                        onDelete = { pendingDelete = share },
                    )
                }
            }
        }
    }

    pendingDelete?.let { share ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete share?") },
            text = {
                Text(
                    "The share ${share.token} will be removed from the zrok controller. " +
                        "Clients will lose access immediately.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        if (share.hosting) TunnelController.stopHosting(context, share.token)
                        scope.launch {
                            repository.deleteShare(share.token)
                                .onFailure { snackbar.showSnackbar("Delete failed: ${it.message}") }
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ShareCard(
    share: ShareRecord,
    onHostToggle: () -> Unit,
    onCopy: (String) -> Unit,
    onDelete: () -> Unit,
) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareModeBadge(share.shareMode)
                AssistChip(onClick = {}, label = { Text(share.backendMode.wire) })
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete")
                }
            }
            Text(share.target, style = MaterialTheme.typography.bodyMedium)
            share.frontendEndpoints.firstOrNull()?.let { endpoint ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        endpoint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    IconButton(
                        onClick = { onCopy(endpoint) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = "Copy URL",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            if (share.backendMode in HOSTED_MODES) {
                Button(onClick = onHostToggle) {
                    Icon(
                        if (share.hosting) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (share.hosting) "Stop hosting" else "Host in background")
                }
            }
        }
    }
}
