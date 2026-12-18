package rocks.ndot.widgets.instruments.folio

import java.net.URI
import java.net.URLDecoder

object OnlineCoverUrlExtractor {
    fun extractDirectImageUrl(rawUrl: String?, basePageUrl: String? = null): String? {
        if (rawUrl.isNullOrBlank()) return null
        val raw = rawUrl.trim()
        if (raw.startsWith("data:image/", ignoreCase = true)) return raw.takeIf { it.contains(";base64,", true) }
        val absolute = when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("/") && !basePageUrl.isNullOrBlank() -> runCatching { URI(basePageUrl).resolve(raw).toString() }.getOrDefault(raw)
            else -> raw
        }
        val uri = runCatching { URI(absolute) }.getOrNull() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path.orEmpty().lowercase()
        val params = uri.rawQuery.orEmpty().split('&').mapNotNull { part ->
            val key = part.substringBefore('=', "")
            val value = part.substringAfter('=', "")
            runCatching { URLDecoder.decode(key, Charsets.UTF_8.name()) to URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrNull()
        }.toMap()
        val queryUrl = sequenceOf("imgurl", "mediaurl", "mediaUrl", "murl").mapNotNull(params::get).firstOrNull { isHttp(it) }
        if (queryUrl != null) return normalize(queryUrl)
        if (host.contains("bing.") && !params["murl"].isNullOrBlank()) {
            runCatching { URLDecoder.decode(params["murl"]!!, Charsets.UTF_8.name()) }.getOrNull()?.let { return normalize(it) }
        }
        if (!isHttp(absolute)) return null
        if (path.contains("favicon")) return null
        return normalize(absolute)
    }

    private fun isHttp(value: String) = value.startsWith("https://", true) || value.startsWith("http://", true)
    private fun normalize(value: String) = value.trim().replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
}
