package com.cadena.pataspacasa.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadena.pataspacasa.core.error.AppError
import com.cadena.pataspacasa.core.error.AppErrorMapper
import com.cadena.pataspacasa.domain.entity.Pet
import com.cadena.pataspacasa.domain.repository.AuthRepository
import com.cadena.pataspacasa.domain.usecase.pet.GetPetsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import javax.inject.Inject

sealed class HomeUiState {
    object Loading : HomeUiState()
    data class Success(val pets: List<Pet>) : HomeUiState()
    object Empty : HomeUiState()
    data class Error(val message: String) : HomeUiState()
    object Offline : HomeUiState()
    object Unauthorized : HomeUiState()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getPetsUseCase: GetPetsUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName.asStateFlow()
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    private val _refreshError = MutableStateFlow<String?>(null)
    val refreshError = _refreshError.asStateFlow()

    private var fetchJob: Job? = null

    val firstName: String
        get() = _userName.value.split(" ").firstOrNull() ?: _userName.value

    fun loadData() {
        resolveUserName()
        fetchPets()
    }

    fun refresh() = fetchPets()
    fun retry() = loadData()

    private fun resolveUserName() {
        _userName.value = authRepository.currentUser()?.name ?: ""
    }

    fun dismissRefreshError() {
        _refreshError.value = null
    }

    private fun fetchPets() {
        if (fetchJob?.isActive == true) return
        val userId = authRepository.currentUser()?.id
        val hasContent = _uiState.value is HomeUiState.Success || _uiState.value == HomeUiState.Empty
        _isRefreshing.value = hasContent
        _refreshError.value = null
        if (!hasContent) _uiState.value = HomeUiState.Loading

        fetchJob = viewModelScope.launch {
            try {
                val pets = getPetsUseCase.execute()
                if (userId != authRepository.currentUser()?.id) return@launch
                _uiState.value = if (pets.isEmpty()) HomeUiState.Empty else HomeUiState.Success(pets)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (userId != authRepository.currentUser()?.id) return@launch
                val appError = AppErrorMapper.from(error)
                when {
                    appError is AppError.NotAuthenticated || appError is AppError.SessionExpired ->
                        _uiState.value = HomeUiState.Unauthorized
                    hasContent -> _refreshError.value = appError.userMessage
                    appError is AppError.NetworkUnavailable -> _uiState.value = HomeUiState.Offline
                    else -> _uiState.value = HomeUiState.Error(appError.userMessage)
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}
