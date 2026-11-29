package io.zrok.android.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import io.zrok.android.data.model.BackendMode
import io.zrok.android.data.model.EnvironmentState
import io.zrok.android.data.model.ShareMode
import io.zrok.android.data.model.ShareParams
import io.zrok.android.data.model.ShareRecord
import io.zrok.android.util.Net
import io.github.aldan9610.zrok.android.EncryptedZrokStateStore
import io.github.aldan9610.zrok.core.ZrokEnvironment
import io.github.aldan9610.zrok.core.ZrokManager
import io.github.aldan9610.zrok.core.ZrokTunnel

/**
 * Single source of truth for zrok state in the app.
 *
 * Mirrors the responsibilities of the zrok CLI:
 *  - `zrok enable` -> [enable] / [disable]
 *  - `zrok share`  -> [createShare] / [deleteShare]
 *  - `zrok access` -> [createAccess] / [deleteAccess]
 *
 * All SDK calls run on Dispatchers.IO and are funnelled through [SdkBridge],
 * so SDK signature drift is contained in exactly one file.
 */
class ZrokRepository(context: Context) {

    private val registry = ShareRegistry(context)
    private val appContext = context.applicationContext

    private val _environment = MutableStateFlow(registry.environment())
    val environment: StateFlow<EnvironmentState> = _environment.asStateFlow()

    private var environmentInstance: ZrokEnvironment? = null

    /** Rehydrates (or creates) the SDK environment backed by encrypted storage. */
    fun environmentInstance(): ZrokEnvironment =
        environmentInstance
            ?: ZrokEnvironment(stateStore = EncryptedZrokStateStore(appContext))
                .also {
                    runCatching { it.load() }
                    environmentInstance = it
                }

    /** Data-plane handle used by the tunnel host service. */
    fun buildTunnel(): ZrokTunnel = ZrokTunnel(environmentInstance())

    suspend fun enable(accountToken: String, description: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = SdkBridge.enable(
                    environmentInstance(),
                    accountToken,
                    description,
                    _environment.value.apiEndpoint,
                )
                val state = _environment.value.copy(
                    enabled = true,
                    zitiIdentityId = SdkShapes.identityOf(raw)
                        ?: _environment.value.zitiIdentityId,
                    description = description,
                )
                registry.saveEnvironment(state)
                _environment.value = state
            }
        }

    suspend fun disable(): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Best effort: even if the controller rejects the call, reset local state.
                runCatching { SdkBridge.disable(environmentInstance()) }
                environmentInstance = null
                registry.saveEnvironment(EnvironmentState())
                _environment.value = EnvironmentState()
            }
        }

    fun saveApiEndpoint(endpoint: String) {
        val next = _environment.value.copy(
            apiEndpoint = endpoint.ifBlank { EnvironmentState.DEFAULT_API_ENDPOINT },
        )
        registry.saveEnvironment(next)
        _environment.value = next
    }




}
