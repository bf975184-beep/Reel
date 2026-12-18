package app.reel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import app.reel.data.ReelRepository
import app.reel.data.SettingsRepository
import app.reel.ui.ReelApp
import app.reel.ui.ReelTheme
import app.reel.ui.ReelViewModel

class MainActivity : ComponentActivity() {
    private val settings by lazy { SettingsRepository(applicationContext) }
    private val repository by lazy { ReelRepository(settings) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ReelTheme {
                val vm: ReelViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return ReelViewModel(repository, settings) as T
                        }
                    }
                )
                ReelApp(vm)
            }
        }
    }
}
