package com.cadena.pataspacasa.presentation.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadena.pataspacasa.core.error.AppErrorMapper
import com.cadena.pataspacasa.domain.repository.AuthRepository
import com.cadena.pataspacasa.domain.usecase.auth.SignOutUseCase
import com.cadena.pataspacasa.domain.usecase.emailverification.GetEmailVerificationStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val signOutUseCase: SignOutUseCase,
    private val getEmailVerificationStatusUseCase: GetEmailVerificationStatusUseCase
) : ViewModel() {

    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName.asStateFlow()
    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    private val _isEmailVerified = MutableStateFlow<Boolean?>(null)
    val isEmailVerified: StateFlow<Boolean?> = _isEmailVerified.asStateFlow()

    init {
        loadUserData()
        loadEmailVerificationStatus()
    }

    private fun loadUserData() {
        val user = authRepository.currentUser()
        _userName.value = user?.name ?: ""
        _email.value = user?.email ?: ""
    }

    private fun loadEmailVerificationStatus() {
        viewModelScope.launch {
            try {
                val status = getEmailVerificationStatusUseCase.execute()
                _isEmailVerified.value = status.verified
            } catch (e: Exception) {
                // Non-critical – silently ignore; the option stays hidden
            }
        }
    }

    fun signOut(onSuccess: () -> Unit) {
        _isProcessing.value = true
        viewModelScope.launch {
            try {
                signOutUseCase.execute()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = AppErrorMapper.from(e).userMessage
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun clearError() { _errorMessage.value = null }
}
