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
}
