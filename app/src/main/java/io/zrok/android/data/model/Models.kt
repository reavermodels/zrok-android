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
