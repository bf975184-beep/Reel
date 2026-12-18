package app.reel.data

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbService {
    @GET("trending/all/week")
    suspend fun trending(@Query("page") page: Int = 1): TmdbPage

    @GET("movie/popular")
    suspend fun popularMovies(@Query("page") page: Int = 1): TmdbPage

    @GET("tv/popular")
    suspend fun popularShows(@Query("page") page: Int = 1): TmdbPage

    @GET("movie/now_playing")
    suspend fun nowPlayingMovies(@Query("page") page: Int = 1): TmdbPage

    @GET("tv/on_the_air")
    suspend fun showsOnAir(@Query("page") page: Int = 1): TmdbPage

    @GET("genre/movie/list")
    suspend fun movieGenres(): TmdbGenrePage

    @GET("genre/tv/list")
    suspend fun showGenres(): TmdbGenrePage

    @GET("discover/movie")
    suspend fun moviesByGenre(@Query("with_genres") genreId: Int): TmdbPage

    @GET("discover/tv")
    suspend fun showsByGenre(@Query("with_genres") genreId: Int): TmdbPage

    @GET("search/multi")
    suspend fun search(@Query("query") query: String, @Query("page") page: Int = 1): TmdbPage

    @GET("movie/{id}")
    suspend fun movieDetails(
        @Path("id") id: Int,
        @Query("append_to_response") append: String = "videos,recommendations"
    ): TmdbItem

    @GET("tv/{id}")
    suspend fun showDetails(
        @Path("id") id: Int,
        @Query("append_to_response") append: String = "videos,recommendations"
    ): TmdbItem

    @GET("tv/{id}/season/{season}")
    suspend fun seasonEpisodes(@Path("id") id: Int, @Path("season") season: Int): TmdbSeason
}
