package io.zrok.android.data.model

/** Local snapshot of the zrok environment state (mirrors `zrok enable`). */
data class EnvironmentState(
    val enabled: Boolean = false,
    val zitiIdentityId: String? = null,
    val description: String = "",
    val apiEndpoint: String = DEFAULT_API_ENDPOINT,
) {
    companion object {
        const val DEFAULT_API_ENDPOINT = "https://api.zrok.io"
    }
}

/** Parameters used to create a share (mirrors `zrok share`). */
data class ShareParams(
    val shareMode: ShareMode,
    val backendMode: BackendMode,
    val target: String,
    val socksUsername: String? = null,
    val socksPassword: String? = null,
)

/** A share created on the zrok controller, persisted locally. */
data class ShareRecord(
    val token: String,
    val shareMode: ShareMode,
    val backendMode: BackendMode,
    val target: String,
    val frontendEndpoints: List<String> = emptyList(),
    val socksUsername: String? = null,
    val socksPassword: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val hosting: Boolean = false,
)

/** A private share access (mirrors `zrok access private`). Ephemeral by design:
 *  the data-plane dial lives only as long as the process that started it. */
data class AccessRecord(
    val shareToken: String,
    val bindAddress: String,
    val createdAt: Long = System.currentTimeMillis(),
    val active: Boolean = false,
)
