package io.zrok.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import io.zrok.android.data.model.BackendMode
import io.zrok.android.data.model.EnvironmentState
import io.zrok.android.data.model.ShareMode
import io.zrok.android.data.model.ShareRecord

/**
 * Local persistence for the zrok environment and created shares.
 *
 * The SDK keeps the OpenZiti identity in its own encrypted state store; this
 * registry only tracks the metadata the app needs to render state after a
 * process restart.
 */
internal class ShareRegistry(context: Context) {

    private val prefs = context.getSharedPreferences("zrok_registry", Context.MODE_PRIVATE)

    fun environment(): EnvironmentState {
        val raw = prefs.getString(KEY_ENV, null) ?: return EnvironmentState()
        return runCatching {
            val o = JSONObject(raw)
            EnvironmentState(
                enabled = o.optBoolean("enabled"),
                zitiIdentityId = o.optString("zitiIdentityId").takeIf { it.isNotBlank() },
                description = o.optString("description"),
                apiEndpoint = o.optString("apiEndpoint")
                    .ifBlank { EnvironmentState.DEFAULT_API_ENDPOINT },
            )
        }.getOrDefault(EnvironmentState())
    }

    fun saveEnvironment(state: EnvironmentState) {
        val o = JSONObject()
            .put("enabled", state.enabled)
            .put("zitiIdentityId", state.zitiIdentityId ?: "")
            .put("description", state.description)
            .put("apiEndpoint", state.apiEndpoint)
        prefs.edit().putString(KEY_ENV, o.toString()).apply()
    }


    companion object {
        private const val KEY_ENV = "environment"
        private const val KEY_SHARES = "shares"
    }
}
