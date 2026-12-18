package app.reel.data

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ReelRepository(private val settings: SettingsRepository) {
    private val api: TmdbService by lazy {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .apply {
                        settings.getTmdbToken().takeIf(String::isNotBlank)?.let {
                            header("Authorization", "Bearer $it")
                        }
                    }
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()
        Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/3/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TmdbService::class.java)
    }

    suspend fun trending(): List<MediaItem> =
        api.trending().results
            .filter { it.mediaType == "movie" || it.mediaType == "tv" }
            .map { it.toMediaItem() }

    suspend fun popularMovies(): List<MediaItem> =
        api.popularMovies().results.map { it.toMediaItem(MediaType.MOVIE) }

    suspend fun popularShows(): List<MediaItem> =
        api.popularShows().results.map { it.toMediaItem(MediaType.TV) }

    suspend fun recentlyReleasedMovies(): List<MediaItem> =
        api.nowPlayingMovies().results.map { it.toMediaItem(MediaType.MOVIE) }

    suspend fun showsOnAir(): List<MediaItem> =
        api.showsOnAir().results.map { it.toMediaItem(MediaType.TV) }

    suspend fun genres(): List<TmdbGenre> =
        (api.movieGenres().genres + api.showGenres().genres).distinctBy { it.id to it.name }

    suspend fun browseGenre(id: Int): List<MediaItem> =
        api.moviesByGenre(id).results.map { it.toMediaItem(MediaType.MOVIE) } +
            api.showsByGenre(id).results.map { it.toMediaItem(MediaType.TV) }

    suspend fun search(query: String): List<MediaItem> =
        api.search(query).results
            .filter { it.mediaType == "movie" || it.mediaType == "tv" }
            .map { it.toMediaItem() }

    suspend fun details(item: MediaItem): MediaItem =
        if (item.type == MediaType.MOVIE) {
            api.movieDetails(item.id).toMediaItem(MediaType.MOVIE)
        } else {
            api.showDetails(item.id).toMediaItem(MediaType.TV)
        }

    suspend fun episodes(showId: Int, season: Int): List<Episode> =
        api.seasonEpisodes(showId, season).episodes.map {
            Episode(
                id = it.id,
                seasonNumber = it.seasonNumber,
                episodeNumber = it.episodeNumber,
                name = it.name ?: "Episode ${it.episodeNumber}",
                overview = it.overview.orEmpty()
            )
        }
}
