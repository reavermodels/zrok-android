package io.zrok.android.data

import io.github.aldan9610.zrok.core.ZrokEnvironment
import io.github.aldan9610.zrok.core.ZrokManager
import io.github.aldan9610.zrok.core.ZrokTunnel

/**
 * Single funnel for every zrok-kotlin-sdk call.
 *
 * Each wrapper is generated against the SDK signatures discovered at build
 * time (scripts/sdk_api_dump.txt). When the SDK offers overloads (for
 * example ZrokTunnel.hostTcpTunnel), the overload whose parameters match
 * best is selected, so SDK drift is fixed in exactly one file.
 *
 * All wrappers are `suspend` and return `Any?`: the SDK model types are
 * generated code that changes between spec versions; [SdkShapes] reads them
 * reflectively instead of hard-coding getters.
 */
internal object SdkBridge {

    fun manager(environment: ZrokEnvironment): ZrokManager = ZrokManager(environment)

    fun tunnel(environment: ZrokEnvironment): ZrokTunnel = ZrokTunnel(environment)

    /** `deleteAccess` is reflected because its parameter type is SDK-specific. */
    fun deleteAccess(m: ZrokManager, access: Any): Any? =
        m.javaClass.methods
            .firstOrNull { it.name == "deleteAccess" && it.parameterCount == 1 }
            ?.invoke(m, access)

    suspend fun enable(env: ZrokEnvironment, accountToken: String, description: String, apiEndpoint: String): Any? =
        env.enable(accountToken, description, apiEndpoint)

    suspend fun disable(env: ZrokEnvironment): Any? =
        env.disable()

    suspend fun createProxyShare(m: ZrokManager, url: String, isPrivate: Boolean): Any? =
        m.createProxyShare(url, isPrivate)

    suspend fun createWebShare(m: ZrokManager, path: String, isPrivate: Boolean): Any? =
        m.createWebShare(path, isPrivate)

    suspend fun createTcpTunnelShare(m: ZrokManager, host: String, port: Int, isPrivate: Boolean): Any? =
        m.createTcpTunnelShare(host, port, isPrivate)

    suspend fun createUdpTunnelShare(m: ZrokManager, host: String, port: Int, isPrivate: Boolean): Any? =
        m.createUdpTunnelShare(host, port, isPrivate)

    suspend fun createSocksShare(m: ZrokManager, isPrivate: Boolean): Any? =
        m.createSocksShare(isPrivate)

    suspend fun createDriveShare(m: ZrokManager, rootPath: String, isPrivate: Boolean): Any? =
        m.createDriveShare(rootPath, isPrivate)

    suspend fun deleteShare(m: ZrokManager, shareToken: String): Any? =
        m.deleteShare(shareToken)

    suspend fun hostTcpTunnel(t: ZrokTunnel, shareToken: String, host: String, port: Int): Any? =
        t.hostTcpTunnel(shareToken, host, port)

    suspend fun hostUdpTunnel(t: ZrokTunnel, shareToken: String, host: String, port: Int): Any? =
        t.hostUdpTunnel(shareToken, host, port)

    suspend fun hostSocks(t: ZrokTunnel, shareToken: String, username: String?, password: String?): Any? =
        t.hostSocks(shareToken, username, password)

    suspend fun hostDrive(t: ZrokTunnel, shareToken: String, rootPath: String): Any? =
        t.hostDrive(shareToken, rootPath)

    suspend fun createAccess(m: ZrokManager, shareToken: String, bindAddress: String?): Any? =
        m.createAccess(shareToken, bindAddress)

    suspend fun startLocalAccess(t: ZrokTunnel, shareToken: String, localPort: Int): Any? =
        t.startLocalAccess(shareToken, localPort)

    suspend fun startUdpAccess(t: ZrokTunnel, shareToken: String, localPort: Int): Any? =
        t.startUdpAccess(shareToken, localPort)
}
