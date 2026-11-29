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

    fun shares(): List<ShareRecord> {
        val raw = prefs.getString(KEY_SHARES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ShareRecord(
                    token = o.getString("token"),
                    shareMode = ShareMode.fromWire(o.optString("shareMode")),
                    backendMode = BackendMode.fromWire(o.optString("backendMode")),
                    target = o.optString("target"),
                    frontendEndpoints = o.optJSONArray("endpoints")?.let { e ->
                        (0 until e.length()).map { j -> e.getString(j) }
                    } ?: emptyList(),
                    createdAt = o.optLong("createdAt"),
                    hosting = o.optBoolean("hosting"),
                    socksUsername = o.optString("socksUser").takeIf { it.isNotBlank() },
                    socksPassword = o.optString("socksPass").takeIf { it.isNotBlank() },
                    socksUsername = o.optString("socksUser").takeIf { it.isNotBlank() },
                    socksPassword = o.optString("socksPass").takeIf { it.isNotBlank() },
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveShare(record: ShareRecord) {
        writeShares(shares().filterNot { it.token == record.token } + record)
    }

    fun deleteShare(token: String) {
        writeShares(shares().filterNot { it.token == token })
    }

    fun setHosting(token: String, hosting: Boolean) {
        writeShares(shares().map { if (it.token == token) it.copy(hosting = hosting) else it })
    }

    private fun writeShares(list: List<ShareRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("token", r.token)
                    .put("shareMode", r.shareMode.wire)
                    .put("backendMode", r.backendMode.wire)
                    .put("target", r.target)
                    .put("endpoints", JSONArray(r.frontendEndpoints))
                    .put("createdAt", r.createdAt)
                    .put("hosting", r.hosting)
                    .put("socksUser", r.socksUsername ?: "")
                    .put("socksPass", r.socksPassword ?: ""),
            )
        }
        prefs.edit().putString(KEY_SHARES, arr.toString()).apply()
    }

    companion object {
        private const val KEY_ENV = "environment"
        private const val KEY_SHARES = "shares"
    }
}
