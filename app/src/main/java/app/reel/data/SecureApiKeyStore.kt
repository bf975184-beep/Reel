package app.reel.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureConfigurationStore(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "reel_api_credentials",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun get(): String = preferences.getString(KEY_API_KEY, "").orEmpty()

    fun set(value: String) {
        preferences.edit().putString(KEY_API_KEY, value.trim()).apply()
    }

    fun getPlaybackSettings(): PlaybackSettings = PlaybackSettings(
        movieTemplate = preferences.getString(KEY_MOVIE_TEMPLATE, "").orEmpty(),
        episodeTemplate = preferences.getString(KEY_EPISODE_TEMPLATE, "").orEmpty()
    )

    fun setPlaybackSettings(movie: String, episode: String) {
        preferences.edit()
            .putString(KEY_MOVIE_TEMPLATE, movie.trim())
            .putString(KEY_EPISODE_TEMPLATE, episode.trim())
            .apply()
    }

    private companion object {
        const val KEY_API_KEY = "tmdb_bearer_token"
        const val KEY_MOVIE_TEMPLATE = "movie_url_template"
        const val KEY_EPISODE_TEMPLATE = "episode_url_template"
    }
}
