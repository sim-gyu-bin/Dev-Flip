package app.devflip

import android.app.Application
import android.content.Context
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.glance.appwidget.updateAll
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DevFlipApp : Application() {
    val repository by lazy { DevModeRepository(this) }
}

val Context.devFlip: DevModeRepository
    get() = (applicationContext as DevFlipApp).repository

fun Outcome.messageId(): Int = when (this) {
    Outcome.IDLE -> 0
    Outcome.APPLIED -> R.string.outcome_applied
    Outcome.PARTIAL -> R.string.outcome_partial
    Outcome.UNVERIFIED -> R.string.outcome_unverified
    Outcome.LOCKED -> R.string.outcome_locked
    Outcome.DENIED -> R.string.outcome_denied
}

class DevModeRepository(private val app: Application) {
    private val store = PreferencesRepository(app)
    private val controller = DevModeController(app, store)
    private val current = MutableStateFlow(DevModeState())
    private val options = MutableStateFlow(Preferences())
    val state = current.asStateFlow()
    val preferences = options.asStateFlow()
    private val access = Mutex()
    private val switching = Mutex()

    private suspend fun readState(): DevModeState {
        val loaded = store.load()
        options.value = loaded
        val snapshot = controller.snapshot(loaded)
        val previous = current.value
        return if (previous.copy(result = Outcome.IDLE) == snapshot) previous else snapshot
    }

    suspend fun refresh(): DevModeState = withContext(Dispatchers.IO) {
        access.withLock {
            val updated = try {
                readState()
            } catch (_: IOException) {
                controller.snapshot(options.value).copy(active = null, result = Outcome.PARTIAL)
            }
            current.value = updated
            updated
        }
    }

    // Only a visible activity or listening tile needs a ContentObserver. Widgets read on demand.
    fun observe(): Flow<DevModeState> = flow {
        coroutineScope {
            launch {
                controller.changes.collect {
                    val old = current.value
                    if (refresh() != old && !old.busy) DevFlipWidget().updateAll(app)
                }
            }
            emitAll(state)
        }
    }

    suspend fun update(option: Option, enabled: Boolean) = withContext(Dispatchers.IO) {
        access.withLock {
            current.value = try {
                store.update(option, enabled)
                readState()
            } catch (_: IOException) {
                current.value.copy(result = Outcome.PARTIAL)
            }
        }
        DevFlipWidget().updateAll(app)
    }

    suspend fun setEnabled(enabled: Boolean): DevModeState {
        // Drop, rather than queue, a second tap from any surface.
        if (!switching.tryLock()) return state.value
        try {
            return withContext(Dispatchers.IO + NonCancellable) {
                val result = access.withLock {
                    val previous = current.value
                    current.value = previous.copy(busy = true, result = Outcome.IDLE)
                    try {
                        val loaded = store.load()
                        options.value = loaded
                        current.value = controller.apply(enabled, loaded)
                    } catch (_: IOException) {
                        // Do not enable debugging with guessed defaults when options are unreadable.
                        current.value = previous.copy(result = Outcome.PARTIAL)
                    } finally {
                        if (current.value.busy) current.value = previous
                    }
                    current.value
                }
                if (options.value.haptics && result.result == Outcome.APPLIED) {
                    app.getSystemService(VibratorManager::class.java).defaultVibrator
                        .vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                }
                DevFlipWidget().updateAll(app)
                result
            }
        } finally {
            switching.unlock()
        }
    }
}
