package io.zrok.android.service

import android.content.Context
import io.zrok.android.data.model.BackendMode
import io.zrok.android.data.model.ShareRecord
import io.zrok.android.util.Net
import io.zrok.android.util.ServiceLocator
import io.github.aldan9610.zrok.android.tunnel.ZrokTunnelService

/**
 * Drives the SDK foreground service that hosts data-plane tunnels.
 *
 * This is the app's equivalent of the zrok agent: it keeps one active
 * hosted tunnel (or private share access) alive in the background. The
 * heavy lifting - foreground notification, network-loss reconnection and
 * endpoint bookkeeping - is provided by [ZrokTunnelService] from the
 * zrok-android library; this controller maps app share records onto its
 * static starters and keeps the repository in sync.
 */
object TunnelController {

    /** Starts hosting the given share in the background. */
    fun host(context: Context, record: ShareRecord) {
        when (record.backendMode) {
            BackendMode.TCP_TUNNEL ->
                ZrokTunnelService.startHostTunnel(
                    context, record.token,
                    Net.hostOf(record.target), Net.portOf(record.target),
                )
            BackendMode.UDP_TUNNEL ->
                ZrokTunnelService.startUdpHostTunnel(
                    context, record.token,
                    Net.hostOf(record.target), Net.portOf(record.target),
                )
            BackendMode.SOCKS ->
                ZrokTunnelService.startSocksTunnel(
                    context, record.token, record.socksUsername, record.socksPassword,
                )
            BackendMode.DRIVE ->
                ZrokTunnelService.startDriveTunnel(context, record.token, record.target)
            BackendMode.PROXY ->
                // proxy shares need the data plane too: the public frontend
                // terminates TLS and forwards over ziti; this device serves
                // the bytes by reverse-proxying the target URL.
                ZrokTunnelService.startProxyTunnel(context, record.token, record.target)
            BackendMode.WEB ->
                ZrokTunnelService.startWebTunnel(context, record.token, record.target)
        }
        with(ServiceLocator.repository) {
            clearHostingFlags()
            markHosting(record.token, true)
        }
    }

    /** Stops the hosted tunnel (the SDK service runs one tunnel at a time). */
    fun stopHosting(context: Context, token: String) {
        ZrokTunnelService.stop(context)
        ServiceLocator.repository.markHosting(token, false)
    }

    /** Dials a private share and binds it to a local port. */
    fun accessPrivate(context: Context, shareToken: String, bindAddress: String) {
        val port = Net.portOf(bindAddress).takeIf { it in 1..65535 } ?: 0
        ZrokTunnelService.startLocalAccess(context, shareToken, port)
        with(ServiceLocator.repository) {
            clearAccessFlags()
            markAccessActive(shareToken, true)
        }
    }

    /** Stops the active private access. */
    fun stopAccess(context: Context, shareToken: String) {
        ZrokTunnelService.stop(context)
        ServiceLocator.repository.markAccessActive(shareToken, false)
    }

    /** Tears down whatever the SDK service is running. */
    fun stopAll(context: Context) {
        ZrokTunnelService.stop(context)
        with(ServiceLocator.repository) {
            clearHostingFlags()
            clearAccessFlags()
        }
    }
}
