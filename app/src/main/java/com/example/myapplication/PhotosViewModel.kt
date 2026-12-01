package com.example.myapplication

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val items: List<Photo> = emptyList(),
    val isLoading: Boolean = false,
    val isError: Boolean = false,
    val isEnd: Boolean = false
)

// ViewModel переживает поворот экрана, поэтому список не теряется
class PhotosViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = PhotosRepository(app)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    private var page = 1

    init {
        loadNext()
    }

    fun loadNext() {
        val current = _state.value
        if (current.isLoading || current.isEnd) return

        _state.update { it.copy(isLoading = true, isError = false) }
        viewModelScope.launch {
            try {
                val newItems = repository.getPage(page)
                page++
                _state.update {
                    it.copy(
                        items = it.items + newItems,
                        isLoading = false,
                        isEnd = newItems.isEmpty()
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, isError = true) }
            }
        }
    }
}
