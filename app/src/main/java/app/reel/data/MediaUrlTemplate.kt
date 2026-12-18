package app.reel.data

import java.net.URI

object TmdbIdParser {
    private val idPattern = Regex(
        """^https?://(?:www\.)?themoviedb\.org/(?:movie|tv)/(\d+)(?:[-/?#]|$)""",
        RegexOption.IGNORE_CASE
    )
    private val numericIdPattern = Regex("""^\d+$""")

    fun extract(input: String): String? {
        val value = input.trim()
        if (numericIdPattern.matches(value)) return value
        return idPattern.find(value)?.groupValues?.getOrNull(1)
    }
}

object MediaUrlTemplate {
    fun resolve(
        template: String,
        tmdbId: Int,
        season: Int? = null,
        episode: Int? = null
    ): String? {
        if (template.isBlank()) return null
        if ("{season}" in template && season == null) return null
        if ("{episode}" in template && episode == null) return null
        val resolved = template
            .replace("{tmdb_id}", tmdbId.toString())
            .replace("{season}", season?.toString().orEmpty())
            .replace("{episode}", episode?.toString().orEmpty())
        val uri = runCatching { URI(resolved) }.getOrNull() ?: return null
        if (uri.scheme !in setOf("http", "https") || uri.host.isNullOrBlank()) return null
        return resolved
    }
}
