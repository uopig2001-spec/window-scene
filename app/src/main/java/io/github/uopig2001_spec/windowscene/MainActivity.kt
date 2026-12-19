package io.github.uopig2001_spec.windowscene

import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import android.content.SharedPreferences

class MainActivity : AppCompatActivity() {

    private lateinit var player: ExoPlayer
    private lateinit var playerView: PlayerView
    private lateinit var blackOverlay: View
    private lateinit var menuOverlay: FrameLayout
    private lateinit var sceneNameText: TextView
    private lateinit var prefs: SharedPreferences

    private val scenes = listOf(
        Scene("城堡拱窗", "castle.mp4"),
        Scene("雪景书房", "snowy.mp4"),
        Scene("水族馆", "aquarium.mp4"),
        Scene("日落海边", "beach.mp4"),
        Scene("银河", "galaxy.mp4")
    )

    private var currentIndex = 0
    private var isMenuVisible = false
    private var volume = 0.7f

    data class Scene(val name: String, val videoFile: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("window_scene", MODE_PRIVATE)
        currentIndex = prefs.getInt("scene_index", 0)
        volume = prefs.getFloat("volume", 0.7f)

        playerView = findViewById(R.id.player_view)
        blackOverlay = findViewById(R.id.black_overlay)
        menuOverlay = findViewById(R.id.menu_overlay)
        sceneNameText = findViewById(R.id.scene_name)

        setupFullscreen()
        setupPlayer()
        loadScene(currentIndex, animate = false)
    }

    private fun setupFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun setupPlayer() {
        player = ExoPlayer.Builder(this).build().also { exoPlayer ->
            playerView.useController = false
            playerView.controllerAutoShow = false
            playerView.isFocusable = false
            playerView.hideController()
            playerView.player = exoPlayer
            exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
            exoPlayer.volume = volume
            exoPlayer.playWhenReady = true
        }
    }

    private fun loadScene(index: Int, animate: Boolean = true) {
        if (index < 0 || index >= scenes.size) return
        currentIndex = index

        val scene = scenes[index]
        sceneNameText.text = scene.name

        val mediaItem = MediaItem.fromUri("asset:///${scene.videoFile}")
        
        if (animate) {
            // 400ms black fade
            blackOverlay.animate().alpha(1f).setDuration(200).withEndAction {
                player.setMediaItem(mediaItem)
                player.prepare()
                player.play()
                blackOverlay.animate().alpha(0f).setDuration(200).start()
            }.start()
        } else {
            player.setMediaItem(mediaItem)
            player.prepare()
            player.play()
            blackOverlay.alpha = 0f
        }

        saveState()
    }

    private fun saveState() {
        prefs.edit()
            .putInt("scene_index", currentIndex)
            .putFloat("volume", volume)
            .apply()
    }

    private fun toggleMenu() {
        isMenuVisible = !isMenuVisible
        menuOverlay.visibility = if (isMenuVisible) View.VISIBLE else View.GONE
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                val next = if (currentIndex > 0) currentIndex - 1 else scenes.size - 1
                loadScene(next)
                return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val next = (currentIndex + 1) % scenes.size
                loadScene(next)
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                volume = (volume + 0.1f).coerceAtMost(1f)
                player.volume = volume
                saveState()
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                volume = (volume - 0.1f).coerceAtLeast(0f)
                player.volume = volume
                saveState()
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                toggleMenu()
                return true
            }
            KeyEvent.KEYCODE_BACK -> {
                finish()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onStop() {
        super.onStop()
        player.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        player.release()
    }
}
