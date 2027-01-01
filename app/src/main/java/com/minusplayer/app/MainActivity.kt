package com.minusplayer.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.session.MediaController
import com.minusplayer.app.library.LibraryRepository
import com.minusplayer.app.library.LibraryItem
import com.minusplayer.app.permissions.PermissionManager
import com.minusplayer.app.playback.PlaybackController
import com.minusplayer.app.playback.PlaybackHistoryStore
import com.minusplayer.app.ui.MinusPlayerApp
import com.minusplayer.app.ui.theme.MinusPlayerTheme

class MainActivity : ComponentActivity() {

    private lateinit var playbackController: PlaybackController
    private lateinit var libraryRepository: LibraryRepository
    private lateinit var historyStore: PlaybackHistoryStore
    private var mediaController by mutableStateOf<MediaController?>(null)
    private var fullscreen = false
    private var pendingExternalMediaUri: Uri? = null

    private val openMediaLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri ?: return@registerForActivityResult
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            mediaController?.let { controller ->
                playbackController.setMediaItem(controller, uri)
                controller.play()
            }
        }

    private val openSubtitleLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri ?: return@registerForActivityResult
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            mediaController?.let { controller ->
                playbackController.addExternalSubtitle(controller, uri, "en", "English")
            }
        }

    private val selectFolderLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            uri ?: return@registerForActivityResult
            libraryRepository.addFolder(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, true)

        historyStore = PlaybackHistoryStore(this)
        playbackController = PlaybackController(this, historyStore)
        libraryRepository = LibraryRepository(this)

        playbackController.controllerFuture.addListener(
            {
                val controller = playbackController.controllerFuture.get()
                mediaController = controller
                pendingExternalMediaUri?.let { uri ->
                    pendingExternalMediaUri = null
                    openIncomingMedia(controller, uri)
                }
            },
            ContextCompat.getMainExecutor(this)
        )

        queueIncomingMedia(intent)

        setContent {
            MinusPlayerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MinusPlayerApp(
                        onOpenMedia = ::openMediaWithPermission,
                        player = mediaController,
                        onToggleFullscreen = ::toggleFullscreen,
                        onExitFullscreen = ::exitFullscreen,
                        libraryRepository = libraryRepository,
                        historyStore = historyStore,
                        onRefreshLibrary = ::scanLibraryWithPermission,
                        onSelectFolder = ::selectFolder,
                        onOpenLibraryItem = ::openLibraryItem,
                        onOpenHistoryItem = ::openHistoryItem,
                        onOpenSubtitleFile = ::openSubtitleFile
                    )
                }
            }
        }
    }

    private val requestMediaPermissionsForOpen =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            if (grants.values.all { it }) openMediaPicker()
        }

    private val requestMediaPermissionsForLibrary =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            if (grants.values.all { it }) libraryRepository.scanAll()
        }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        queueIncomingMedia(intent)
    }

    private fun queueIncomingMedia(sourceIntent: Intent?) {
        if (sourceIntent?.action != Intent.ACTION_VIEW) return
        val uri = sourceIntent.data ?: return

        if ((sourceIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }

        val controller = mediaController
        if (controller == null) {
            pendingExternalMediaUri = uri
        } else {
            openIncomingMedia(controller, uri)
        }
    }

    private fun openIncomingMedia(controller: MediaController, uri: Uri) {
        playbackController.setMediaItem(controller, uri)
        controller.play()
    }

    private fun openMediaWithPermission() {
        val permissions = PermissionManager.mediaPermissions()
        if (permissions.isEmpty() || permissions.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
            openMediaPicker()
        } else {
            requestMediaPermissionsForOpen.launch(permissions)
        }
    }

    private fun scanLibraryWithPermission() {
        val permissions = PermissionManager.mediaPermissions()
        if (permissions.isEmpty() || permissions.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
            libraryRepository.scanAll()
        } else {
            requestMediaPermissionsForLibrary.launch(permissions)
        }
    }

    private fun openMediaPicker() {
        openMediaLauncher.launch(arrayOf("video/*", "audio/*"))
    }

    private fun openSubtitleFile() {
        openSubtitleLauncher.launch(arrayOf("*/*"))
    }

    private fun selectFolder() {
        selectFolderLauncher.launch(null)
    }

    private fun openLibraryItem(item: LibraryItem) {
        mediaController?.let { controller ->
            playbackController.setMediaItem(controller, item.uri, item.name)
            controller.play()
        }
    }

    private fun openHistoryItem(item: com.minusplayer.app.playback.PlaybackHistoryItem) {
        mediaController?.let { controller ->
            playbackController.setMediaItem(controller, item.uri, item.title)
            controller.play()
        }
    }

    private fun toggleFullscreen() {
        setFullscreen(!fullscreen)
    }

    private fun exitFullscreen() {
        if (fullscreen) setFullscreen(false)
    }

    private fun setFullscreen(enabled: Boolean) {
        fullscreen = enabled
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (fullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onDestroy() {
        mediaController = null
        playbackController.release()
        libraryRepository.shutdown()
        super.onDestroy()
    }
}
