package io.zrok.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import io.zrok.android.data.model.EnvironmentState
import io.zrok.android.ui.components.KeyValueRow
import io.zrok.android.ui.components.StatusDot
import io.zrok.android.util.ServiceLocator

/** Drives the Environment screen: `zrok enable` / `zrok disable`. */
class EnvironmentViewModel : ViewModel() {

    private val repository get() = ServiceLocator.repository

    val state: StateFlow<EnvironmentState> = repository.environment

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun enable(accountToken: String, description: String) {
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            repository.enable(
                accountToken.trim(),
                description.trim().ifBlank { "zrok on Android" },
            ).onFailure { _error.value = it.message ?: it.javaClass.simpleName }
            _busy.value = false
        }
    }

    fun disable() {
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            repository.disable()
                .onFailure { _error.value = it.message ?: it.javaClass.simpleName }
            _busy.value = false
        }
    }
}

@Composable
fun HomeScreen(viewModel: EnvironmentViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Environment", style = MaterialTheme.typography.headlineSmall)
        if (state.enabled) {
            EnabledCard(state, busy, onDisable = viewModel::disable)
        } else {
            EnableForm(busy, error, onEnable = viewModel::enable)
        }
        HelpCard()
    }
}

@Composable
private fun EnabledCard(state: EnvironmentState, busy: Boolean, onDisable: () -> Unit) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusDot(active = true)
                Text("Environment enabled", style = MaterialTheme.typography.titleMedium)
            }
            KeyValueRow("Description", state.description)
            state.zitiIdentityId?.let { KeyValueRow("Ziti identity", it.take(16) + "...", mono = true) }
            KeyValueRow("API endpoint", state.apiEndpoint)
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDisable,
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(if (busy) "Disabling..." else "Disable environment")
            }
        }
    }
}

@Composable
private fun EnableForm(busy: Boolean, error: String?, onEnable: (String, String) -> Unit) {
    var token by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Enable your zrok environment", style = MaterialTheme.typography.titleMedium)
            Text(
                "Paste the account token from your zrok dashboard to register this device " +
                    "on the OpenZiti overlay.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("Account token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = { onEnable(token, description) },
                enabled = !busy && token.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (busy) "Enabling..." else "Enable environment")
            }
        }
    }
}

@Composable
private fun HelpCard() {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("How it works", style = MaterialTheme.typography.titleMedium)
            Text(
                "zrok gives anything running on this device a shareable URL or a private " +
                    "tunnel, secured end-to-end by an OpenZiti zero-trust overlay. Enable " +
                    "the environment once, then create shares and keep them running in " +
                    "the background.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
