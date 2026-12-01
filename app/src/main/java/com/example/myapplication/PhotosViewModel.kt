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
    val canRestore: Boolean = false,
    val isLoading: Boolean = false,
    val isError: Boolean = false,
    val isEnd: Boolean = false
)

// ViewModel переживает поворот экрана, поэтому список и стек скрытых не теряются
class PhotosViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = PhotosRepository(app)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    // Стек скрытых карточек (LIFO): последняя скрытая возвращается первой
    private val hidden = ArrayDeque<Photo>()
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

    fun hide(index: Int) {
        val items = _state.value.items
        if (index !in items.indices) return
        val photo = items[index]
        hidden.addLast(photo)
        _state.update {
            it.copy(
                items = items.toMutableList().also { list -> list.removeAt(index) },
                canRestore = true
            )
        }
    }

    fun restore() {
        val photo = hidden.removeLastOrNull() ?: return
        _state.update {
            it.copy(
                items = it.items + photo,
                canRestore = hidden.isNotEmpty()
            )
        }
    }
}
