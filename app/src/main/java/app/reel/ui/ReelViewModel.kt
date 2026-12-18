package app.reel.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.reel.data.Episode
import app.reel.data.MediaItem
import app.reel.data.MediaType
import app.reel.data.PlaybackSettings
import app.reel.data.ReelRepository
import app.reel.data.SettingsRepository
import app.reel.data.TmdbGenre
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeState(
    val trending: List<MediaItem> = emptyList(),
    val movies: List<MediaItem> = emptyList(),
    val shows: List<MediaItem> = emptyList(),
    val recentMovies: List<MediaItem> = emptyList(),
    val airingShows: List<MediaItem> = emptyList(),
    val searchResults: List<MediaItem> = emptyList(),
    val genres: List<TmdbGenre> = emptyList(),
    val genreResults: List<MediaItem> = emptyList(),
    val selectedGenre: TmdbGenre? = null,
    val loading: Boolean = true,
    val error: String? = null
)

data class FocusedMedia(val section: String, val id: Int, val type: MediaType)

class ReelViewModel(
    private val repository: ReelRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _home = MutableStateFlow(HomeState())
    val home: StateFlow<HomeState> = _home.asStateFlow()
    private val _details = MutableStateFlow<MediaItem?>(null)
    val details: StateFlow<MediaItem?> = _details.asStateFlow()
    private val _episodes = MutableStateFlow<List<Episode>>(emptyList())
    val episodes: StateFlow<List<Episode>> = _episodes.asStateFlow()
    private val _playbackSettings = MutableStateFlow(PlaybackSettings())
    val playbackSettings: StateFlow<PlaybackSettings> = _playbackSettings.asStateFlow()
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()
    private var searchJob: Job? = null
    private var genreJob: Job? = null
    private val _lastFocusedMedia = MutableStateFlow<FocusedMedia?>(null)
    val lastFocusedMedia: StateFlow<FocusedMedia?> = _lastFocusedMedia.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.playbackSettings.collect { _playbackSettings.value = it }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _home.update { it.copy(loading = true, error = null) }
            try {
                if (settingsRepository.getTmdbToken().isBlank()) {
                    _home.update {
                        it.copy(
                            loading = false,
                            error = "Add a TMDB bearer token in Settings to load discovery."
                        )
                    }
                    return@launch
                }
                val loadedHome = coroutineScope {
                    val trending = async { repository.trending() }
                    val movies = async { repository.popularMovies() }
                    val shows = async { repository.popularShows() }
                    val recentMovies = async { repository.recentlyReleasedMovies() }
                    val airingShows = async { repository.showsOnAir() }
                    val genres = async { repository.genres() }
                    HomeState(
                        trending = trending.await(),
                        movies = movies.await(),
                        shows = shows.await(),
                        recentMovies = recentMovies.await(),
                        airingShows = airingShows.await(),
                        genres = genres.await(),
                        loading = false
                    )
                }
                _home.value = loadedHome
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _home.update { it.copy(loading = false, error = error.localizedMessage ?: "Unable to load TMDB data.") }
            }
        }
    }

    fun search(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _home.update { it.copy(searchResults = emptyList(), error = null) }
            return
        }

        searchJob = viewModelScope.launch {
            delay(300)
            try {
                _home.update { it.copy(searchResults = repository.search(query), error = null) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _home.update { it.copy(error = error.localizedMessage ?: "Search failed.") }
            }
        }
    }

    fun selectGenre(genre: TmdbGenre?) {
        if (genre == null) {
            _home.update { it.copy(selectedGenre = null, genreResults = emptyList()) }
            return
        }
        genreJob?.cancel()
        genreJob = viewModelScope.launch {
            _home.update { it.copy(selectedGenre = genre, genreResults = emptyList(), error = null) }
            try {
                val results = repository.browseGenre(genre.id)
                _home.update { current ->
                    if (current.selectedGenre == genre) current.copy(genreResults = results) else current
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _home.update { it.copy(error = error.localizedMessage ?: "Could not load this category.") }
            }
        }
    }

    fun loadDetails(item: MediaItem) {
        _details.value = item
        viewModelScope.launch {
            try {
                _details.value = repository.details(item)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _notice.value = error.localizedMessage ?: "Could not load details."
            }
        }
    }

    fun loadEpisodes(showId: Int, season: Int) {
        viewModelScope.launch {
            try {
                _episodes.value = repository.episodes(showId, season)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _notice.value = error.localizedMessage ?: "Could not load episodes."
                _episodes.value = emptyList()
            }
        }
    }

    fun saveSettings(movieTemplate: String, episodeTemplate: String, token: String) {
        viewModelScope.launch {
            try {
                settingsRepository.setTmdbToken(token)
                settingsRepository.savePlaybackSettings(movieTemplate, episodeTemplate)
                _notice.value = "Settings saved."
                refresh()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _notice.value = error.localizedMessage ?: "Could not save settings."
            }
        }
    }

    fun consumeNotice() {
        _notice.value = null
    }

    fun showNotice(message: String) {
        _notice.value = message
    }

    fun rememberFocusedItem(item: MediaItem, section: String) {
        _lastFocusedMedia.value = FocusedMedia(section, item.id, item.type)
    }

    fun currentToken(): String = settingsRepository.getTmdbToken()
}
