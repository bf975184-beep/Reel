package app.reel.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import coil.compose.AsyncImage
import app.reel.data.Episode
import app.reel.data.MediaItem
import app.reel.data.MediaType
import app.reel.data.MediaUrlTemplate
import android.content.res.Configuration

private sealed interface Destination {
    data object Home : Destination
    data object Settings : Destination
    data class Details(val item: MediaItem) : Destination
    data class Playback(val url: String, val item: MediaItem) : Destination
}

@Composable
fun ReelApp(viewModel: ReelViewModel) {
    val home by viewModel.home.collectAsState()
    val selectedDetails by viewModel.details.collectAsState()
    val episodes by viewModel.episodes.collectAsState()
    val settings by viewModel.playbackSettings.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val restoreFocus by viewModel.lastFocusedMedia.collectAsState()
    var destination by remember { mutableStateOf<Destination>(Destination.Home) }
    val snackbars = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(notice) {
        notice?.let {
            snackbars.showSnackbar(it)
            viewModel.consumeNotice()
        }
    }

    BackHandler(enabled = destination !is Destination.Home) {
        destination = when (destination) {
            is Destination.Playback -> selectedDetails?.let(Destination::Details) ?: Destination.Home
            else -> Destination.Home
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            when (val current = destination) {
                Destination.Home -> HomeScreen(
                    state = home,
                    onSearch = viewModel::search,
                    onRefresh = viewModel::refresh,
                    onGenre = viewModel::selectGenre,
                    restoreFocus = restoreFocus,
                    onFocused = viewModel::rememberFocusedItem,
                    onSelect = { viewModel.loadDetails(it); destination = Destination.Details(it) },
                    onSettings = { destination = Destination.Settings }
                )
                Destination.Settings -> SettingsScreen(
                    initial = settings,
                    onBack = { destination = Destination.Home },
                    onSave = viewModel::saveSettings,
                    currentToken = viewModel.currentToken()
                )
                is Destination.Details -> {
                    val item = selectedDetails ?: current.item
                    DetailsScreen(
                        item = item,
                        episodes = episodes,
                        onBack = { destination = Destination.Home },
                        onSeason = { season -> viewModel.loadEpisodes(item.id, season) },
                        onWatch = { season, episode ->
                            val template = if (item.type == MediaType.MOVIE) settings.movieTemplate else settings.episodeTemplate
                            val url = MediaUrlTemplate.resolve(template, item.id, season, episode)
                            if (url == null) {
                                viewModel.showNotice("Configure a valid playback URL template in Settings.")
                            } else {
                                destination = Destination.Playback(url, item)
                            }
                        },
                        onRelated = { related ->
                            viewModel.loadDetails(related)
                            destination = Destination.Details(related)
                        },
                        onTrailer = item.trailerKey?.let { key -> {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$key")))
                        } }
                    )
                }
                is Destination.Playback -> PlayerScreen(current.url, current.item.title, onBack = {
                    destination = selectedDetails?.let(Destination::Details) ?: Destination.Home
                })
            }
            SnackbarHost(hostState = snackbars, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun HomeScreen(
    state: HomeState,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onGenre: (app.reel.data.TmdbGenre?) -> Unit,
    restoreFocus: FocusedMedia?,
    onFocused: (MediaItem, String) -> Unit,
    onSelect: (MediaItem) -> Unit,
    onSettings: () -> Unit
) {
    val isTv = LocalContext.current.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_TELEVISION
    var query by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = if (isTv) 44.dp else 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("REEL", fontSize = 25.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(20.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; onSearch(it) },
                modifier = Modifier.weight(1f).focusRequester(searchFocus),
                singleLine = true,
                label = { Text("Search movies and shows") }
            )
            Spacer(Modifier.width(12.dp))
            OutlinedButton(onClick = onSettings) { Text("Settings") }
        }
        if (state.genres.isNotEmpty() && query.isBlank()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (isTv) 44.dp else 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    if (state.selectedGenre == null) Button(onClick = { onGenre(null) }) { Text("All") }
                    else OutlinedButton(onClick = { onGenre(null) }) { Text("All") }
                }
                items(state.genres, key = { "${it.id}-${it.name}" }) { genre ->
                    if (state.selectedGenre == genre) Button(onClick = { onGenre(genre) }) { Text(genre.name) }
                    else OutlinedButton(onClick = { onGenre(genre) }) { Text(genre.name) }
                }
            }
        }
        when {
            state.loading && state.trending.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.error != null && state.trending.isEmpty() -> ErrorPanel(state.error, onRefresh)
            else -> {
                val sections = if (query.isNotBlank()) {
                    listOf("Search results" to state.searchResults)
                } else if (state.selectedGenre != null) {
                    listOf(state.selectedGenre.name to state.genreResults)
                } else {
                    listOf(
                        "Trending this week" to state.trending,
                        "Recently released" to state.recentMovies,
                        "Popular movies" to state.movies,
                        "On the air" to state.airingShows,
                        "Popular series" to state.shows
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (query.isBlank()) {
                        if (state.selectedGenre == null) item {
                            state.trending.firstOrNull()?.let { item ->
                                Featured(
                                    item = item,
                                    onSelect = onSelect,
                                    isTv = isTv,
                                    restoreFocus = restoreFocus?.section == "Featured",
                                    onFocused = { onFocused(item, "Featured") }
                                )
                            }
                        }
                    }
                    sections.forEach { (title, items) ->
                        if (items.isNotEmpty()) item {
                            MediaRow(title, items, onSelect, isTv, restoreFocus, onFocused)
                        }
                    }
                    if (query.isNotBlank() && state.searchResults.isEmpty() && state.error == null) {
                        item { Text("No results yet.", Modifier.padding(24.dp), color = Color.LightGray) }
                    }
                    state.error?.let { message -> item { ErrorPanel(message, onRefresh) } }
                }
            }
        }
    }
}

@Composable
private fun Featured(
    item: MediaItem,
    onSelect: (MediaItem) -> Unit,
    isTv: Boolean,
    restoreFocus: Boolean,
    onFocused: () -> Unit
) {
    val requester = remember(item.id) { FocusRequester() }
    LaunchedEffect(restoreFocus) {
        if (restoreFocus) requester.requestFocus()
    }
    Box(
        Modifier.fillMaxWidth().height(if (isTv) 340.dp else 245.dp)
            .padding(horizontal = if (isTv) 44.dp else 20.dp)
    ) {
        AsyncImage(
            model = item.backdropUrl ?: item.posterUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEE090B10), Color.Transparent))))
        Column(Modifier.align(Alignment.CenterStart).padding(24.dp).fillMaxWidth(0.7f)) {
            Text("FEATURED", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(item.title, fontSize = if (isTv) 35.sp else 25.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            Text(item.overview, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.LightGray)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onSelect(item) },
                modifier = Modifier.focusRequester(requester).onFocusChanged {
                    if (it.isFocused) onFocused()
                }
            ) { Text("Explore") }
        }
    }
}

@Composable
private fun MediaRow(
    title: String,
    items: List<MediaItem>,
    onSelect: (MediaItem) -> Unit,
    isTv: Boolean,
    restoreFocus: FocusedMedia?,
    onFocused: (MediaItem, String) -> Unit
) {
    Column {
        Text(title, Modifier.padding(start = if (isTv) 44.dp else 20.dp, bottom = 8.dp), fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        val listState = rememberLazyListState()
        LaunchedEffect(restoreFocus) {
            val index = items.indexOfFirst {
                restoreFocus?.let { focused ->
                    focused.section == title && focused.id == it.id && focused.type == it.type
                } == true
            }
            if (index >= 0) listState.scrollToItem(index)
        }
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = if (isTv) 44.dp else 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${it.type}-${it.id}" }) { item ->
                PosterCard(
                    item = item,
                    onClick = { onSelect(item) },
                    isTv = isTv,
                    restoreFocus = restoreFocus?.let {
                        it.section == title && it.id == item.id && it.type == item.type
                    } == true,
                    onFocused = { onFocused(item, title) }
                )
            }
        }
    }
}

@Composable
private fun PosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    isTv: Boolean,
    restoreFocus: Boolean,
    onFocused: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val requester = remember(item.id) { FocusRequester() }
    LaunchedEffect(restoreFocus) {
        if (restoreFocus) requester.requestFocus()
    }
    Column(
        Modifier.width(if (isTv) 148.dp else 112.dp)
            .focusRequester(requester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .background(if (focused) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .focusable()
            .padding(4.dp)
    ) {
        AsyncImage(
            model = item.posterUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
        )
        Text(item.title, Modifier.padding(top = 6.dp, start = 3.dp, end = 3.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
    }
}

@Composable
private fun DetailsScreen(
    item: MediaItem,
    episodes: List<Episode>,
    onBack: () -> Unit,
    onSeason: (Int) -> Unit,
    onWatch: (Int?, Int?) -> Unit,
    onRelated: (MediaItem) -> Unit,
    onTrailer: (() -> Unit)?
) {
    val isTv = LocalContext.current.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_TELEVISION
    val scroll = rememberScrollState()
    var season by remember(item.id) { mutableIntStateOf(1) }
    val watchFocus = remember { FocusRequester() }
    val seasonFocus = remember { FocusRequester() }
    LaunchedEffect(item.id, item.type) {
        if (item.type == MediaType.TV) onSeason(1)
        if (item.type == MediaType.MOVIE) watchFocus.requestFocus()
        else seasonFocus.requestFocus()
    }
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        Box(Modifier.fillMaxWidth().height(if (isTv) 370.dp else 260.dp)) {
            AsyncImage(item.backdropUrl ?: item.posterUrl, item.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) { Text("← Back") }
        }
        Column(Modifier.padding(horizontal = if (isTv) 54.dp else 22.dp).padding(bottom = 36.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                AsyncImage(item.posterUrl, item.title, Modifier.width(if (isTv) 168.dp else 112.dp).aspectRatio(2f / 3f), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f)) {
                    Text(item.title, fontSize = if (isTv) 32.sp else 24.sp, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(item.releaseDate?.take(4), item.rating?.let { "★ ${"%.1f".format(it)}" }, if (item.type == MediaType.TV) "TV" else "Movie")
                            .joinToString("  •  "),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(item.overview.ifBlank { "No description is available." }, color = Color.LightGray)
                    if (item.genres.isNotEmpty()) Text(item.genres.joinToString("  •  "), Modifier.padding(top = 10.dp), color = Color.Gray)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (item.type == MediaType.MOVIE) {
                    Button(onClick = { onWatch(null, null) }, modifier = Modifier.focusRequester(watchFocus)) {
                        Text("▶  Watch")
                    }
                } else {
                    Text("Choose a season and episode to watch.", Modifier.padding(vertical = 12.dp), color = Color.LightGray)
                }
                if (onTrailer != null) OutlinedButton(onClick = onTrailer) { Text("Trailer") }
            }
            if (item.type == MediaType.TV) {
                Spacer(Modifier.height(24.dp))
                Text("Season", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items((1..item.seasonCount.coerceAtLeast(1)).toList()) { number ->
                        if (number == season) Button(
                            onClick = { onSeason(number) },
                            modifier = Modifier.focusRequester(seasonFocus)
                        ) { Text("$number") }
                        else OutlinedButton(
                            onClick = { season = number; onSeason(number) },
                            modifier = if (number == 1) Modifier.focusRequester(seasonFocus) else Modifier
                        ) { Text("$number") }
                    }
                }
                Text("Episodes", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                episodes.forEach { episode ->
                    OutlinedButton(
                        onClick = { onWatch(episode.seasonNumber, episode.episodeNumber) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Text("S${episode.seasonNumber} · E${episode.episodeNumber}  ${episode.name}")
                            if (episode.overview.isNotBlank()) Text(episode.overview, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.LightGray)
                        }
                    }
                }
            }
            if (item.related.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                MediaRow("More like this", item.related, onRelated, isTv, null, { _, _ -> })
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    initial: app.reel.data.PlaybackSettings,
    currentToken: String,
    onBack: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var movieTemplate by remember(initial) { mutableStateOf(initial.movieTemplate) }
    var episodeTemplate by remember(initial) { mutableStateOf(initial.episodeTemplate) }
    var apiToken by remember(currentToken) { mutableStateOf(currentToken) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Back") }
        Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("This product uses the TMDB API but is not endorsed or certified by TMDB.", color = Color.LightGray)
        Text("TMDB API read access token", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = apiToken,
            onValueChange = { apiToken = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            label = { Text("Bearer token") },
            supportingText = { Text("Stored encrypted on this device. Get a read access token from your TMDB account.") }
        )
        Text("Playback sources", fontWeight = FontWeight.SemiBold)
        Text("Use only URLs you are authorized to access. Templates accept {tmdb_id}; TV episodes also accept {season} and {episode}.")
        OutlinedTextField(
            value = movieTemplate,
            onValueChange = { movieTemplate = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Movie URL template") },
            placeholder = { Text("https://your-server.example/movie/{tmdb_id}.mp4") }
        )
        OutlinedTextField(
            value = episodeTemplate,
            onValueChange = { episodeTemplate = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("TV episode URL template") },
            placeholder = { Text("https://your-server.example/show/{tmdb_id}/s{season}e{episode}.m3u8") }
        )
        Button(onClick = { onSave(movieTemplate, episodeTemplate, apiToken) }) { Text("Save settings") }
    }
}

@Composable
private fun PlayerScreen(url: String, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var error by remember(url) { mutableStateOf<String?>(null) }
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(PlayerMediaItem.fromUri(url))
            prepare()
            playWhenReady = true
            addListener(object : Player.Listener {
                override fun onPlayerError(playbackException: PlaybackException) {
                    error = playbackException.localizedMessage ?: "Playback failed."
                }
            })
        }
    }
    androidx.compose.runtime.DisposableEffect(player) {
        onDispose { player.release() }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = {
                PlayerView(it).apply {
                    this.player = player
                    useController = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) { Text("← Back", color = Color.White) }
        Text(title, Modifier.align(Alignment.TopEnd).padding(18.dp), color = Color.White, maxLines = 1)
        error?.let {
            AlertDialog(
                onDismissRequest = onBack,
                title = { Text("Can't play this video") },
                text = { Text(it) },
                confirmButton = { TextButton(onClick = onBack) { Text("Back") } }
            )
        }
    }
}

@Composable
private fun ErrorPanel(message: String, retry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Something went wrong", fontWeight = FontWeight.Bold)
        Text(message, Modifier.padding(vertical = 8.dp), color = Color.LightGray)
        OutlinedButton(onClick = retry) { Text("Retry") }
    }
}
