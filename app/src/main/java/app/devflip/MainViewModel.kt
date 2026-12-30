package app.devflip

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.devFlip

    val state = repository.observe()
    val preferences = repository.preferences

    suspend fun checkPermission(): Boolean = repository.refresh().granted

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(enabled) }
    }

    fun update(option: Option, enabled: Boolean) {
        viewModelScope.launch { repository.update(option, enabled) }
    }
}
