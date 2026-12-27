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
import io.zrok.android.data.model.AccessRecord
import io.zrok.android.data.model.ShareMode
import io.zrok.android.data.model.ShareParams
import io.zrok.android.data.model.ShareRecord
import io.zrok.android.util.Net
import io.github.aldan9610.zrok.android.EncryptedZrokStateStore
import io.github.aldan9610.zrok.core.ZrokConfig
import io.github.aldan9610.zrok.core.ZrokEnvironment
import io.github.aldan9610.zrok.core.ZrokManager
import io.github.aldan9610.zrok.core.tunnel.ZrokTunnel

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
            ?: ZrokEnvironment(
                // The saved endpoint is the real controller base URL; it goes
                // into ZrokConfig (what the SDK actually dials). The `host`
                // parameter of enable() is only a descriptive label.
                config = ZrokConfig(apiEndpoint = _environment.value.apiEndpoint),
                stateStore = EncryptedZrokStateStore(appContext),
            )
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
        // The cached SDK environment points at the old controller; rebuild it
        // on the next use so the new endpoint actually takes effect.
        environmentInstance = null
    }

    private val _shares = MutableStateFlow(registry.shares())
    val shares: StateFlow<List<ShareRecord>> = _shares.asStateFlow()

    fun share(token: String): ShareRecord? = _shares.value.firstOrNull { it.token == token }

    suspend fun createShare(params: ShareParams): Result<ShareRecord> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(params.target.isNotBlank()) { "target must not be blank" }
                if (params.backendMode.requiresHostPort) {
                    require(Net.isValidHostPort(params.target)) {
                        "target must look like host:port"
                    }
                }
                val isPrivate = params.shareMode == ShareMode.PRIVATE
                if (!isPrivate) {
                    // The public zrok frontend speaks HTTP(S): only proxy,
                    // web and drive make sense publicly, like `zrok2 share
                    // public` (socks/tcpTunnel/udpTunnel are private-only).
                    require(
                        params.backendMode == BackendMode.PROXY ||
                            params.backendMode == BackendMode.WEB ||
                            params.backendMode == BackendMode.DRIVE,
                    ) { "backend ${params.backendMode.wire} is private-only; switch the share to private" }
                }
                val manager = ZrokManager(environmentInstance())
                val raw: Any? = when (params.backendMode) {
                    BackendMode.PROXY -> SdkBridge.createProxyShare(manager, params.target, isPrivate)
                    BackendMode.WEB -> SdkBridge.createWebShare(manager, params.target, isPrivate)
                    BackendMode.TCP_TUNNEL ->
                        SdkBridge.createTcpTunnelShare(manager, Net.hostOf(params.target), Net.portOf(params.target), isPrivate)
                    BackendMode.UDP_TUNNEL ->
                        SdkBridge.createUdpTunnelShare(manager, Net.hostOf(params.target), Net.portOf(params.target), isPrivate)
                    BackendMode.SOCKS -> SdkBridge.createSocksShare(manager)
                    BackendMode.DRIVE -> SdkBridge.createDriveShare(manager, params.target, isPrivate)
                }
                val token = SdkShapes.tokenOf(raw)
                    ?: error("SDK response did not expose a share token")
                val endpoints = SdkShapes.endpointsOf(raw).ifEmpty {
                    if (params.shareMode == ShareMode.PUBLIC) {
                        listOf("https://" + token + ".share.zrok.io")
                    } else {
                        emptyList()
                    }
                }
                val record = ShareRecord(
                    token = token,
                    shareMode = params.shareMode,
                    backendMode = params.backendMode,
                    target = params.target,
                    frontendEndpoints = endpoints,
                    socksUsername = params.socksUsername,
                    socksPassword = params.socksPassword,
                )
                registry.saveShare(record)
                _shares.update { list -> list.filterNot { it.token == token } + record }
                record
            }
        }

    suspend fun deleteShare(token: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val manager = ZrokManager(environmentInstance())
                SdkBridge.deleteShare(manager, token)
                registry.deleteShare(token)
                _shares.update { list -> list.filterNot { it.token == token } }
            }
        }

    /** Called by the tunnel host service when a backend starts or stops. */
    fun markHosting(token: String, hosting: Boolean) {
        registry.setHosting(token, hosting)
        _shares.update { list ->
            list.map { if (it.token == token) it.copy(hosting = hosting) else it }
        }
    }

    /** The SDK foreground service hosts one tunnel at a time. */
    fun clearHostingFlags() {
        _shares.value.filter { it.hosting }.forEach { registry.setHosting(it.token, false) }
        _shares.update { list -> list.map { it.copy(hosting = false) } }
    }

    private val _accesses = MutableStateFlow<List<AccessRecord>>(emptyList())
    val accesses: StateFlow<List<AccessRecord>> = _accesses.asStateFlow()

    /** Access objects are runtime-only: the SDK model is not serializable. */
    private val accessObjects = mutableMapOf<String, Any>()

    suspend fun createAccess(shareToken: String, bindAddress: String): Result<AccessRecord> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(shareToken.isNotBlank()) { "share token must not be blank" }
                val manager = ZrokManager(environmentInstance())
                val raw = SdkBridge.createAccess(manager, shareToken, bindAddress.trim().ifBlank { null })
                raw?.let { accessObjects[shareToken] = it }
                val record = AccessRecord(
                    shareToken = shareToken,
                    bindAddress = bindAddress.ifBlank { "auto" },
                    active = false,
                )
                _accesses.update { list ->
                    list.filterNot { it.shareToken == shareToken } + record
                }
                record
            }
        }

    suspend fun deleteAccess(record: AccessRecord): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                accessObjects.remove(record.shareToken)?.let { access ->
                    val manager = ZrokManager(environmentInstance())
                    SdkBridge.deleteAccess(manager, access)
                }
                _accesses.update { list ->
                    list.filterNot { it.shareToken == record.shareToken }
                }
            }
        }

    /** Called by the tunnel host service when a dial starts or stops. */
    fun markAccessActive(shareToken: String, active: Boolean) {
        _accesses.update { list ->
            list.map { if (it.shareToken == shareToken) it.copy(active = active) else it }
        }
    }

    fun clearAccessFlags() {
        _accesses.update { list -> list.map { it.copy(active = false) } }
    }
}
