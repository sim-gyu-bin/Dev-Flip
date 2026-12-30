package app.devflip

import android.app.AlertDialog
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DevFlipTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var listener: Job? = null
    private var action: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        listener?.cancel()
        listener = scope.launch {
            devFlip.refresh()
            devFlip.observe().collect { render(it) }
        }
    }

    override fun onStopListening() {
        listener?.cancel()
        listener = null
        super.onStopListening()
    }

    private fun render(snapshot: DevModeState) {
        val tile = qsTile ?: return
        tile.state = when {
            !snapshot.granted || snapshot.busy -> Tile.STATE_UNAVAILABLE
            snapshot.active == true -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.subtitle = getString(when {
            !snapshot.granted -> R.string.tile_permission
            snapshot.busy -> R.string.tile_busy
            snapshot.active == true -> R.string.tile_on
            snapshot.active == false -> R.string.tile_off
            else -> R.string.tile_choose
        })
        tile.stateDescription = tile.subtitle
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { chooseMode() } else chooseMode()
    }

    private fun chooseMode() {
        if (action?.isActive == true || devFlip.state.value.busy) return
        action = scope.launch {
            val snapshot = devFlip.refresh()
            val active = snapshot.active
            when {
                !snapshot.granted -> render(snapshot)
                active != null -> switch(!active)
                else -> showDialog(AlertDialog.Builder(this@DevFlipTileService, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(R.string.app_name)
                    .setMessage(R.string.tile_prompt)
                    .setPositiveButton(R.string.tile_enable) { _, _ -> request(true) }
                    .setNegativeButton(R.string.tile_disable) { _, _ -> request(false) }
                    .create())
            }
        }
    }

    private fun request(enabled: Boolean) {
        action = scope.launch { switch(enabled) }
    }

    private suspend fun switch(enabled: Boolean) {
        val result = devFlip.setEnabled(enabled)
        if (listener != null) render(result)
        val message = result.result.messageId()
        if (message != 0 && result.result != Outcome.APPLIED) {
            Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
