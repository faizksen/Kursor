package dev.faizksen.kursor

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.ui.KursorApp
import dev.faizksen.kursor.ui.MainViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModel()

    private var openPairId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        openPairId = intent.pairId()
        viewModel.scheduleSync()
        viewModel.refreshCatalogue()
        setContent {
            KursorTheme {
                KursorApp(
                    openPairId = openPairId,
                    onPairOpened = { openPairId = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        openPairId = intent.pairId()
    }
}

private fun Intent.pairId(): Long? {
    if (action != Intent.ACTION_VIEW) return null

    return data?.lastPathSegment?.toLongOrNull()
}
