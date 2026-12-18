package app.reel.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackSettings(
    val movieTemplate: String = "",
    val episodeTemplate: String = ""
)

class SettingsRepository(private val context: Context) {
    private val secureStore = SecureConfigurationStore(context)
    private val _playbackSettings = MutableStateFlow(secureStore.getPlaybackSettings())

    val playbackSettings = _playbackSettings.asStateFlow()

    fun getTmdbToken(): String = secureStore.get()

    fun setTmdbToken(token: String) = secureStore.set(token)

    fun savePlaybackSettings(movie: String, episode: String) {
        secureStore.setPlaybackSettings(movie, episode)
        _playbackSettings.value = secureStore.getPlaybackSettings()
    }
}
