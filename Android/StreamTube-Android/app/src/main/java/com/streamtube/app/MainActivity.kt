package com.streamtube.app

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.view.OrientationEventListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.streamtube.app.player.PlaybackService
import com.streamtube.app.ui.ActivityHooks
import com.streamtube.app.ui.RotationExit
import com.streamtube.app.ui.StreamTubeRoot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

private object NoMotion : MotionDurationScale {
    override val scaleFactor = 0f
}

class MainActivity : ComponentActivity(), ActivityHooks {
    private val container get() = (application as StreamTubeApp).container
    private val links = MutableSharedFlow<String>(replay = 1, extraBufferCapacity = 4)
    private val openPlayer = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    private val openDownloads = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var orientationListener: OrientationEventListener? = null
    /** Watches for the device turned upright while a landscape video is fullscreen (#488). */
    private var exitListener: OrientationEventListener? = null
    private val exitFullscreenFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var exitPending = false
    // still upright a moment later: leave fullscreen, unless auto-rotate was switched off meanwhile
    private val exitIfUpright = Runnable {
        exitPending = false
        if (fullscreen && autoRotateOn()) {
            exitListener?.disable()
            exitFullscreenFlow.tryEmit(Unit)
        }
    }
    override val exitFullscreen get() = exitFullscreenFlow
    private var fullscreen = false

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        // No animations anywhere: transitions, placeholders and the player's moves jump to their end.
        // Scrolling keeps its fling, and loading spinners (Spinner.kt) keep turning.
        window.decorView.compositionContext = window.decorView.createLifecycleAwareWindowRecomposer(NoMotion, lifecycle)
        setContent {
            StreamTubeRoot(container, this, links, openPlayer, openDownloads)
        }
        container.player.player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = updateKeepScreenOn()
        })
        lifecycleScope.launch {
            container.player.state.collect { updateKeepScreenOn() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        val link = when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let { t -> Regex("https?://\\S+").find(t)?.value ?: t }
            Intent.ACTION_VIEW -> intent.dataString?.let { d ->
                if (d.startsWith("streamtube://")) android.net.Uri.parse(d).getQueryParameter("url") else d
            }
            else -> null
        }
        if (!link.isNullOrBlank()) lifecycleScope.launch { links.emit(link) }
        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) lifecycleScope.launch { openPlayer.emit(Unit) }
        if (intent.getBooleanExtra(EXTRA_OPEN_DOWNLOADS, false)) lifecycleScope.launch { openDownloads.emit(Unit) }
    }

    // ------------------------------------------------------------ media session

    override fun ensureMediaSession() {
        if (controllerFuture != null) return
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
    }

    // --------------------------------------------------------------- fullscreen

    override fun setFullscreen(on: Boolean, portraitVideo: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        orientationListener?.disable()
        exitListener?.disable()
        exitListener = null
        window.decorView.removeCallbacks(exitIfUpright)
        exitPending = false
        if (on) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            if (!portraitVideo) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                if (autoRotateOn()) {
                    val exit = RotationExit(naturalLandscape(), startArmed = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
                    exitListener = object : OrientationEventListener(this) {
                        override fun onOrientationChanged(o: Int) {
                            if (o == ORIENTATION_UNKNOWN) return
                            if (exit.onAngle(o)) {
                                if (!exitPending) {
                                    exitPending = true
                                    window.decorView.postDelayed(exitIfUpright, 400)
                                }
                            } else {
                                window.decorView.removeCallbacks(exitIfUpright)
                                exitPending = false
                            }
                        }
                    }.takeIf { it.canDetectOrientation() }?.also { it.enable() }
                }
            }
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            // A tablet's natural orientation is landscape; forcing portrait on exit
            // would leave it stuck there until the app restarts (#454). Foldables
            // switch between phone and tablet widths, so decide from this configuration.
            val tablet = resources.configuration.smallestScreenWidthDp >= 600
            if (tablet) {
                // Skip the portrait step unconditionally: the configuration may still
                // report landscape here, and waiting for an upright tablet never ends.
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } else if (fullscreen && resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                // Back to portrait now; follow the sensor again once the phone is held upright,
                // so it doesn't flip straight back into fullscreen.
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
                orientationListener = object : OrientationEventListener(this) {
                    override fun onOrientationChanged(o: Int) {
                        if (o != ORIENTATION_UNKNOWN && (o <= 25 || o >= 335)) {
                            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            disable()
                        }
                    }
                }.also { if (it.canDetectOrientation()) it.enable() else requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            } else {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        fullscreen = on
    }

    private fun updateKeepScreenOn() {
        val keepOn = container.player.player.isPlaying && !container.player.state.value.audioOnly
        if (keepOn) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // the rotation exit only listens while the app is on screen
    override fun onPause() {
        super.onPause()
        exitListener?.disable()
        window.decorView.removeCallbacks(exitIfUpright)
        exitPending = false
    }

    override fun onResume() {
        super.onResume()
        if (fullscreen) exitListener?.enable()
    }

    private fun autoRotateOn(): Boolean =
        runCatching { Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION) == 1 }.getOrDefault(false)

    /** Whether the device's 0° sensor angle is landscape (most tablets), from the display rotation. */
    private fun naturalLandscape(): Boolean {
        @Suppress("DEPRECATION")
        val rotation = windowManager.defaultDisplay.rotation
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val turned = rotation == android.view.Surface.ROTATION_90 || rotation == android.view.Surface.ROTATION_270
        return landscape != turned
    }

    override fun onDestroy() {
        orientationListener?.disable()
        exitListener?.disable()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OPEN_PLAYER = "open_player"
        const val EXTRA_OPEN_DOWNLOADS = "open_downloads"
    }
}
