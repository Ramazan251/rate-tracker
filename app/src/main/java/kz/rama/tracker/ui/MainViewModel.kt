package kz.rama.tracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.rama.tracker.data.AppDatabase
import kz.rama.tracker.data.FavoritePair
import kz.rama.tracker.data.RateRepository
import kz.rama.tracker.work.RateCheckWorker

data class UiState(
    val prices: Map<String, Double> = emptyMap(),
    val previous: Map<String, Double> = emptyMap(),
    val loading: Boolean = false,
    val error: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RateRepository(AppDatabase.get(application).pairDao())

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    val favorites = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refresh()
    }

    fun refresh() {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val rates = repository.fetchRates()
            repository.saveRates(rates.prices)
            _state.update {
                UiState(
                    // Дереккөз уақытша істемесе, бұрынғы бағамдар сақталады.
                    prices = it.prices + rates.prices,
                    previous = it.previous + rates.previous,
                    error = rates.errors.takeIf { e -> e.isNotEmpty() }
                        ?.let { e -> "Жүктелмеді: ${e.joinToString()}. Интернетті тексеріңіз." },
                )
            }
        }
    }

    fun add(base: String, quote: String) = viewModelScope.launch {
        repository.add(base, quote, _state.value.prices)
    }

    fun remove(pair: FavoritePair) = viewModelScope.launch { repository.remove(pair) }

    fun setThreshold(pair: FavoritePair, value: Double) = viewModelScope.launch {
        repository.setThreshold(pair, value)
    }

    fun checkNow() = RateCheckWorker.runNow(getApplication())
}
