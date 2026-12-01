package com.cadena.pataspacasa.presentation.emailverification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadena.pataspacasa.core.error.AppError
import com.cadena.pataspacasa.core.error.AppErrorMapper
import com.cadena.pataspacasa.domain.usecase.emailverification.ConfirmEmailVerificationUseCase
import com.cadena.pataspacasa.domain.usecase.emailverification.GetEmailVerificationStatusUseCase
import com.cadena.pataspacasa.domain.usecase.emailverification.SendVerificationEmailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EmailVerificationUiState(
    val userEmail: String = "",
    val codeDigits: List<String> = List(6) { "" },
    val isCheckingStatus: Boolean = false,
    val isSending: Boolean = false,
    val isResending: Boolean = false,
    val resendCooldown: Int = 0,
    val showLinkedPetsAlert: Boolean = false,
    val linkedPetsCount: Int = 0,
    val error: AppError? = null,
    // Set to true once after a successful verification; consumed by the Screen to navigate.
    val navigateVerified: Boolean = false
) {
    val code: String get() = codeDigits.joinToString("")
    val isCodeComplete: Boolean get() = codeDigits.all { it.length == 1 }
    val canResend: Boolean get() = resendCooldown == 0 && !isLoading && !navigateVerified
    val isLoading: Boolean get() = isSending || isResending || isCheckingStatus
}

@HiltViewModel
class EmailVerificationViewModel @Inject constructor(
    private val getStatusUseCase: GetEmailVerificationStatusUseCase,
    private val sendUseCase: SendVerificationEmailUseCase,
    private val confirmUseCase: ConfirmEmailVerificationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmailVerificationUiState())
    val uiState: StateFlow<EmailVerificationUiState> = _uiState.asStateFlow()

    private var cooldownJob: Job? = null
    private var didSendInitial = false

    // Called once when the screen appears. Guarded by didSendInitial to survive recomposition.
    fun onAppear(initialUnverifiedEmail: String? = null) {
        if (didSendInitial) return
        didSendInitial = true
        viewModelScope.launch {
            if (initialUnverifiedEmail == null) {
                loadStatusAndSendIfNeeded()
            } else {
                _uiState.value = _uiState.value.copy(userEmail = initialUnverifiedEmail, isSending = true)
                sendCode()
            }
        }
    }

    fun retryStatusCheck() {
        val state = _uiState.value
        if (state.isLoading || state.userEmail.isNotEmpty() || state.error == null) return
        viewModelScope.launch { loadStatusAndSendIfNeeded() }
    }

    fun updateDigit(digit: String, index: Int) {
        if (index >= 6) return
        val filtered = digit.filter { it.isDigit() }
        val newDigit = if (filtered.isEmpty()) "" else filtered.last().toString()
        _uiState.value = _uiState.value.copy(
            codeDigits = _uiState.value.codeDigits.toMutableList().also { it[index] = newDigit },
            error = null
        )
    }

    fun handlePaste(text: String) {
        val digits = text.filter { it.isDigit() }
        if (digits.length < 6) return
        _uiState.value = _uiState.value.copy(
            codeDigits = digits.take(6).map { it.toString() },
            error = null
        )
    }

    fun confirm() {
        val state = _uiState.value
        if (!state.isCodeComplete || state.isLoading || state.navigateVerified) return
        viewModelScope.launch { doConfirm() }
    }

    fun resendCode() {
        if (!_uiState.value.canResend) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isResending = true,
                error = null,
                codeDigits = List(6) { "" }
            )
            sendCode()
            _uiState.value = _uiState.value.copy(isResending = false)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun confirmedLinkedPets() {
        _uiState.value = _uiState.value.copy(showLinkedPetsAlert = false)
        emitVerified()
    }

    fun consumeNavigateVerified() {
        _uiState.value = _uiState.value.copy(navigateVerified = false)
    }

    // MARK: - Private

    private fun emitVerified() {
        _uiState.value = _uiState.value.copy(navigateVerified = true)
    }

    private suspend fun loadStatusAndSendIfNeeded() {
        _uiState.value = _uiState.value.copy(isCheckingStatus = true, error = null)
        try {
            val status = getStatusUseCase.execute()
            _uiState.value = _uiState.value.copy(userEmail = status.email, isCheckingStatus = false)

            if (status.verified) {
                emitVerified()
                return
            }

            _uiState.value = _uiState.value.copy(isSending = true)
            sendCode()
        } catch (e: AppError) {
            _uiState.value = _uiState.value.copy(isCheckingStatus = false, isSending = false, error = e)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isCheckingStatus = false,
                isSending = false,
                error = AppErrorMapper.from(e)
            )
        }
    }

    private suspend fun sendCode() {
        try {
            val result = sendUseCase.execute()
            _uiState.value = _uiState.value.copy(isSending = false)
            startCooldown(result.resendAfter)
        } catch (e: AppError) {
            _uiState.value = _uiState.value.copy(isSending = false)
            if (e is AppError.TooManyRequests) {
                startCooldown(e.retryAfter ?: 60)
            } else {
                _uiState.value = _uiState.value.copy(error = e)
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(isSending = false, error = AppErrorMapper.from(e))
        }
    }

    private suspend fun doConfirm() {
        _uiState.value = _uiState.value.copy(isSending = true, error = null)
        try {
            val result = confirmUseCase.execute(_uiState.value.code)
            _uiState.value = _uiState.value.copy(isSending = false)

            if (result.verified) {
                _uiState.value = _uiState.value.copy(linkedPetsCount = result.linkedPetsCount)
                if (result.linkedPetsCount > 0) {
                    _uiState.value = _uiState.value.copy(showLinkedPetsAlert = true)
                } else {
                    emitVerified()
                }
            } else {
                _uiState.value = _uiState.value.copy(error = AppError.InvalidServerResponse)
            }
        } catch (e: AppError) {
            _uiState.value = _uiState.value.copy(isSending = false)
            when (e) {
                AppError.EmailAlreadyVerified -> emitVerified()
                AppError.InvalidVerificationCode,
                AppError.VerificationCodeExpired,
                AppError.VerificationCodeUsed -> _uiState.value = _uiState.value.copy(
                    error = e,
                    codeDigits = List(6) { "" }
                )
                else -> _uiState.value = _uiState.value.copy(error = e)
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(isSending = false, error = AppErrorMapper.from(e))
        }
    }

    private fun startCooldown(seconds: Int) {
        if (seconds <= 0) return
        _uiState.value = _uiState.value.copy(resendCooldown = seconds)
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1_000)
                remaining -= 1
                _uiState.value = _uiState.value.copy(resendCooldown = remaining)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cooldownJob?.cancel()
    }
}
