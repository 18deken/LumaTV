package com.atvluma.app.data.sources

data class M3uEntry(
    val name: String,
    val streamUrl: String,
    val tvgId: String? = null,
    val logoUrl: String? = null,
    val groupTitle: String? = null,
    val isLive: Boolean = true
)

object M3uParser {
    private val attributeRegex = Regex("""([\\w-]+)\\s*=\\s*("([^"]*)"|'([^']*)'|([^,\\s]+))""")

    fun parse(content: String): List<M3uEntry> {
        val lines = content.lineSequence().map { it.trim().removePrefix("\uFEFF") }
        val result = mutableListOf<M3uEntry>()
        var pending: Map<String, String> = emptyMap()
        var pendingName: String? = null

        for (line in lines) {
            if (line.isBlank()) continue
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val comma = line.indexOf(',')
                val header = if (comma >= 0) line.substring(0, comma) else line
                pendingName = if (comma >= 0) line.substring(comma + 1).trim().ifBlank { null } else null
                pending = attributeRegex.findAll(header).associate { match ->
                    val value = match.groups[3]?.value ?: match.groups[4]?.value ?: match.groups[5]?.value.orEmpty()
                    match.groupValues[1].lowercase() to value
                }
                if (pendingName == null) pendingName = pending["tvg-name"]
            } else if (!line.startsWith("#")) {
                val uri = runCatching { java.net.URI(line) }.getOrNull()
                if (uri != null && uri.scheme in setOf("http", "https", "rtsp", "rtmp", "udp")) {
                    result += M3uEntry(
                        name = pendingName ?: pending["tvg-name"] ?: line.substringAfterLast('/').ifBlank { "Canal" },
                        streamUrl = line,
                        tvgId = pending["tvg-id"],
                        logoUrl = pending["tvg-logo"],
                        groupTitle = pending["group-title"],
                        isLive = true
                    )
                }
                pending = emptyMap()
                pendingName = null
            }
        }
        return result
    }
}
