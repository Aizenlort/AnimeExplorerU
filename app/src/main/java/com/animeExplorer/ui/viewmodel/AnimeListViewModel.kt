package com.animeExplorer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.animeExplorer.data.local.AnimeEntity
import com.animeExplorer.data.repository.AnimeRepository
import com.animeExplorer.ui.actions.animeList.ErrorType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.ConnectException
import java.net.UnknownHostException

/**
 * State class representing the UI state for the anime list screen.
 * @author Udit
 */
data class AnimeListState(
    val animeList: List<AnimeEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val errorType: ErrorType? = null,
    val isRefreshing: Boolean = false
)

/**
 * ViewModel for managing anime list screen state and business logic.
 * @param repository Repository for anime data operations.
 * @param mainDispatcher Dispatcher for UI operations.
 * @author Udit
 */
class AnimeListViewModel(
    private val repository: AnimeRepository,
    private val mainDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _state = MutableStateFlow(AnimeListState())
    val state: StateFlow<AnimeListState> = _state.asStateFlow()

    init {
        loadAnimeList()
    }

    /**
     * Loads the anime list from the repository.
     * @param forceRefresh If true, ignores cached data and fetches from API.
     * @author Udit
     */
    fun loadAnimeList(forceRefresh: Boolean = false) {
        viewModelScope.launch(mainDispatcher) {
            _state.value = _state.value.copy(
                isLoading = !forceRefresh,
                isRefreshing = forceRefresh,
                error = null,
                errorType = null
            )

            repository.getTopAnime(forceRefresh)
                .onSuccess { animeList ->
                    _state.value = _state.value.copy(
                        animeList = animeList,
                        isLoading = false,
                        isRefreshing = false,
                        error = null,
                        errorType = null
                    )
                }
                .onFailure { exception ->
                    val type = if (isNoNetworkError(exception)) {
                        ErrorType.NO_NETWORK
                    } else {
                        ErrorType.GENERIC
                    }

                    _state.value = _state.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = exception.message ?: "Unknown error occurred",
                        errorType = type
                    )
                }
        }
    }

    /**
     * Refreshes the anime list by forcing a fresh API call.
     * @author Udit
     */
    fun refresh() {
        loadAnimeList(forceRefresh = true)
    }

    /**
     * Определяет, является ли ошибка отсутствием сети.
     */
    private fun isNoNetworkError(exception: Throwable): Boolean {
        return exception is UnknownHostException || exception is ConnectException
    }
}
