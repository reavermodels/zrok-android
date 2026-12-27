package io.zrok.android.data

import io.github.aldan9610.zrok.core.ZrokEnvironment
import io.github.aldan9610.zrok.core.ZrokManager
import io.github.aldan9610.zrok.core.tunnel.ZrokTunnel

/**
 * Single funnel for every zrok-kotlin-sdk call.
 * Bodies match the signatures discovered from the SDK source
 * (see scripts/sdk_api_dump.txt in the build workspace).
 */
internal object SdkBridge {

    fun manager(environment: ZrokEnvironment): ZrokManager = ZrokManager(environment)

    fun tunnel(environment: ZrokEnvironment): ZrokTunnel = ZrokTunnel(environment)

    /** `deleteAccess` is reflected because its parameter type is SDK-specific. */
    fun deleteAccess(m: ZrokManager, access: Any): Any? =
        m.javaClass.methods
            .firstOrNull { it.name == "deleteAccess" && it.parameterCount == 1 }
            ?.invoke(m, access)

    /**
     * Enables the environment. The controller base URL comes from
     * `ZrokConfig` (see `ZrokRepository.environmentInstance`); `host` stays
     * null so the controller records the device address, like the official
     * CLI records `os.Hostname()`.
     */
    suspend fun enable(
        env: ZrokEnvironment,
        accountToken: String,
        description: String,
    ): Any? = env.enable(accountToken, description, host = null)

    suspend fun disable(env: ZrokEnvironment): Any? = env.disable()

    suspend fun createProxyShare(m: ZrokManager, url: String, isPrivate: Boolean): Any? =
        m.createProxyShare(url, isPrivate)

    suspend fun createWebShare(m: ZrokManager, path: String, isPrivate: Boolean): Any? =
        m.createWebShare(path, isPrivate)

    suspend fun createTcpTunnelShare(m: ZrokManager, host: String, port: Int, isPrivate: Boolean): Any? =
        m.createTcpTunnelShare(host, port, isPrivate)

    suspend fun createUdpTunnelShare(m: ZrokManager, host: String, port: Int, isPrivate: Boolean): Any? =
        m.createUdpTunnelShare(host, port, isPrivate)

    /**
     * SOCKS shares are private-only in the SDK (the public zrok frontend
     * speaks HTTP, not SOCKS5), so there is no `isPrivate` switch anymore.
     */
    suspend fun createSocksShare(m: ZrokManager): Any? =
        m.createSocksShare()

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

    /** Opens a local listener for a private share; port 0 = ephemeral. */
    suspend fun dialShare(t: ZrokTunnel, shareToken: String, bindAddress: String): Any? =
        t.startLocalAccess(
            shareToken,
            bindAddress.substringAfterLast(':').filter { it.isDigit() }.toIntOrNull() ?: 0,
        )
}
