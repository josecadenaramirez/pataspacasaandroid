package com.cadena.pataspacasa.presentation.pet.lostmode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadena.pataspacasa.core.error.AppErrorMapper
import com.cadena.pataspacasa.domain.entity.LostPetScanEvent
import com.cadena.pataspacasa.domain.repository.LostPetScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LostPetScanDetailUiState {
    object Loading : LostPetScanDetailUiState()
    data class Success(val scan: LostPetScanEvent) : LostPetScanDetailUiState()
    data class Error(val message: String) : LostPetScanDetailUiState()
}

@HiltViewModel
class LostPetScanDetailViewModel @Inject constructor(
    private val lostPetScanRepository: LostPetScanRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LostPetScanDetailUiState>(LostPetScanDetailUiState.Loading)
    val uiState: StateFlow<LostPetScanDetailUiState> = _uiState.asStateFlow()

    private var loadedRoute: Pair<String, String>? = null
    private var loadJob: kotlinx.coroutines.Job? = null

    fun setRoute(eventId: String, petId: String) {
        val route = eventId to petId
        if (loadedRoute == route) return
        loadedRoute = route
        load(eventId, petId)
    }

    fun load(eventId: String, petId: String) {
        if (loadJob?.isActive == true) return
        _uiState.value = LostPetScanDetailUiState.Loading
        loadJob = viewModelScope.launch {
            try {
                val scan = lostPetScanRepository.getScan(eventId, petId)
                _uiState.value = LostPetScanDetailUiState.Success(scan)
            } catch (e: Exception) {
                _uiState.value = LostPetScanDetailUiState.Error(AppErrorMapper.from(e).userMessage)
            }
        }
    }
}
