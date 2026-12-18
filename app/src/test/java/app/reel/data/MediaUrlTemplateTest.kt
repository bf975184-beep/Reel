package app.reel.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaUrlTemplateTest {
    @Test
    fun extractsIdFromTmdbSlugUrl() {
        assertEquals("1379537", TmdbIdParser.extract("https://www.themoviedb.org/movie/1379537-the-gallerist"))
    }

    @Test
    fun acceptsNumericIdAndRejectsUnrelatedUrl() {
        assertEquals("42", TmdbIdParser.extract("42"))
        assertNull(TmdbIdParser.extract("https://example.com/movie/42"))
        assertNull(TmdbIdParser.extract("https://www.themoviedb.org/person/42"))
    }

    @Test
    fun resolvesMovieAndEpisodeTemplatesOnlyForHttpUrls() {
        assertEquals(
            "https://media.example/movie/12/3/4.m3u8",
            MediaUrlTemplate.resolve("https://media.example/movie/{tmdb_id}/{season}/{episode}.m3u8", 12, 3, 4)
        )
        assertNull(MediaUrlTemplate.resolve("https://media.example/show/{tmdb_id}/{season}/{episode}", 12))
        assertNull(MediaUrlTemplate.resolve("javascript:alert(1)", 12))
    }
}
