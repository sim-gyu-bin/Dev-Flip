package app.devflip

import android.Manifest
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model by viewModels<MainViewModel>()
    private var canPinWidget by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Each resumed collection starts with a fresh read, including returns from Settings.
            val state by model.state.collectAsStateWithLifecycle(
                initialValue = null,
                minActiveState = Lifecycle.State.RESUMED,
            )
            DevFlipTheme {
                DevFlipScreen(
                    state = state,
                    model = model,
                    onRecheck = { refresh(reportMissing = true) },
                    onAddTile = ::addTile,
                    onPinWidget = if (canPinWidget) ::pinWidget else null,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        canPinWidget = AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        refresh()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val granted = checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
                PackageManager.PERMISSION_GRANTED
            if (granted != devFlip.state.value.granted) refresh()
        }
    }

    private fun refresh(reportMissing: Boolean = false) {
        lifecycleScope.launch {
            if (!model.checkPermission() && reportMissing) notifyUser(R.string.ui_missing)
        }
    }

    private fun addTile() {
        if (Build.VERSION.SDK_INT < 33) {
            notifyUser(R.string.ui_tile_manual)
            return
        }
        val statusBar = getSystemService(StatusBarManager::class.java)
            ?: return notifyUser(R.string.ui_tile_manual)
        statusBar.requestAddTileService(
            ComponentName(this, DevFlipTileService::class.java),
            getString(R.string.app_name),
            Icon.createWithResource(this, R.drawable.ic_devflip),
            mainExecutor,
        ) { result ->
            when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> notifyUser(R.string.ui_tile_added)
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> notifyUser(R.string.ui_tile_exists)
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> Unit
                else -> notifyUser(R.string.ui_tile_manual)
            }
        }
    }

    private fun pinWidget() {
        val requested = try {
            AppWidgetManager.getInstance(this).requestPinAppWidget(
                ComponentName(this, DevFlipWidgetReceiver::class.java), null, null,
            )
        } catch (_: IllegalStateException) {
            // The launcher requires an unlocked user and a foreground activity.
            false
        }
        if (!requested) notifyUser(R.string.ui_widget_manual)
    }

    private fun notifyUser(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
