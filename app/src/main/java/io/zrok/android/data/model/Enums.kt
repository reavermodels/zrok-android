package io.zrok.android.data.model

/** Mirrors zrok's ShareMode: how a share is exposed on the zrok network. */
enum class ShareMode(val wire: String) {
    PUBLIC("public"),
    PRIVATE("private");

    companion object {
        fun fromWire(value: String?): ShareMode =
            entries.firstOrNull { it.wire == value } ?: PUBLIC
    }
}

/** Mirrors zrok's BackendMode: what runs behind the share. */
enum class BackendMode(
    val wire: String,
    val label: String,
    val requiresHostPort: Boolean,
) {
    PROXY("proxy", "Proxy a URL", false),
    WEB("web", "Serve a local path", false),
    TCP_TUNNEL("tcpTunnel", "TCP tunnel", true),
    UDP_TUNNEL("udpTunnel", "UDP tunnel", true),
    SOCKS("socks", "SOCKS5 proxy", false),
    DRIVE("drive", "WebDAV drive", false);

    companion object {
        fun fromWire(value: String?): BackendMode =
            entries.firstOrNull { it.wire == value } ?: PROXY
    }
}
