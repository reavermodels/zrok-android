package io.zrok.android.data

/**
 * Tolerant readers for SDK model objects.
 *
 * zrok-kotlin-sdk returns model classes generated from the zrok OpenAPI spec.
 * Field names differ between spec versions, so instead of hard-coding getters
 * we probe a small set of well-known candidates. This keeps the app compiling
 * across SDK point releases.
 */
internal object SdkShapes {

    fun tokenOf(result: Any?): String? = when (result) {
        null -> null
        is String -> result.takeIf { it.isNotBlank() }
        else -> stringField(result, "token", "shareToken", "shrToken")
    }

    fun endpointsOf(result: Any?): List<String> = when (result) {
        null -> emptyList()
        else -> stringListField(
            result,
            "frontendEndpoints",
            "frontendProxyEndpoints",
            "urls",
            "endpoints",
        )
    }

    fun identityOf(result: Any?): String? =
        result?.let { stringField(it, "zitiIdentityId", "zId", "identity", "zitiId") }

    fun asCloseable(result: Any?): AutoCloseable? = result as? AutoCloseable

    private fun stringField(o: Any, vararg names: String): String? =
        names.firstNotNullOfOrNull { name -> read(o, name) as? String }
            ?.takeIf { it.isNotBlank() }

    private fun stringListField(o: Any, vararg names: String): List<String> =
        names.firstNotNullOfOrNull { name ->
            (read(o, name) as? List<*>)?.filterIsInstance<String>()
        }.orEmpty()

    private fun read(o: Any, name: String): Any? = runCatching {
        o.javaClass.getMethod("get" + name.replaceFirstChar { it.uppercase() }).invoke(o)
    }.getOrElse {
        runCatching {
            o.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(o)
        }.getOrNull()
    }
}
