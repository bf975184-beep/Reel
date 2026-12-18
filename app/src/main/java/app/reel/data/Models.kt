package app.reel.data

import com.google.gson.annotations.SerializedName

enum class MediaType(val tmdbPath: String) {
    MOVIE("movie"),
    TV("tv")
}

data class MediaItem(
    val id: Int,
    val type: MediaType,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val rating: Double?,
    val releaseDate: String?,
    val genres: List<String> = emptyList(),
    val seasonCount: Int = 0,
    val trailerKey: String? = null,
    val related: List<MediaItem> = emptyList()
) {
    val posterUrl: String?
        get() = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }

    val backdropUrl: String?
        get() = backdropPath?.let { "https://image.tmdb.org/t/p/w1280$it" }
}

data class Episode(
    val id: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val name: String,
    val overview: String
)

data class TmdbPage(val results: List<TmdbItem> = emptyList())
data class TmdbGenrePage(val genres: List<TmdbGenre> = emptyList())

data class TmdbItem(
    val id: Int,
    @SerializedName("media_type") val mediaType: String?,
    @SerializedName("title") val movieTitle: String?,
    @SerializedName("name") val tvTitle: String?,
    val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("release_date") val releaseDate: String?,
    @SerializedName("first_air_date") val firstAirDate: String?,
    @SerializedName("number_of_seasons") val numberOfSeasons: Int?,
    val genres: List<TmdbGenre>?,
    val videos: TmdbVideoResponse?,
    val recommendations: TmdbPage?
)

data class TmdbGenre(val id: Int, val name: String)

data class TmdbVideoResponse(val results: List<TmdbVideo> = emptyList())

data class TmdbVideo(
    val key: String,
    val site: String,
    val type: String,
    val official: Boolean?
)

data class TmdbSeason(
    @SerializedName("episodes") val episodes: List<TmdbEpisode> = emptyList()
)

data class TmdbEpisode(
    val id: Int,
    @SerializedName("season_number") val seasonNumber: Int,
    @SerializedName("episode_number") val episodeNumber: Int,
    val name: String?,
    val overview: String?
)

fun TmdbItem.toMediaItem(typeOverride: MediaType? = null): MediaItem {
    val type = typeOverride ?: if (mediaType == "tv" || tvTitle != null) MediaType.TV else MediaType.MOVIE
    val video = videos?.results?.firstOrNull {
        it.site.equals("YouTube", ignoreCase = true) && it.type.equals("Trailer", ignoreCase = true)
    }
    return MediaItem(
        id = id,
        type = type,
        title = movieTitle ?: tvTitle ?: "Untitled",
        overview = overview.orEmpty(),
        posterPath = posterPath,
        backdropPath = backdropPath,
        rating = voteAverage,
        releaseDate = releaseDate ?: firstAirDate,
        genres = genres.orEmpty().map(TmdbGenre::name),
        seasonCount = numberOfSeasons ?: 0,
        trailerKey = video?.key,
        related = recommendations?.results.orEmpty()
            .filter { typeOverride != null || it.mediaType == "movie" || it.mediaType == "tv" }
            .map { it.toMediaItem(typeOverride) }
    )
}
