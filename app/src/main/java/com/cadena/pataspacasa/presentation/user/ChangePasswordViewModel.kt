package com.cadena.pataspacasa.presentation.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadena.pataspacasa.core.error.AppError
import com.cadena.pataspacasa.domain.usecase.auth.ChangePasswordUseCase
import com.cadena.pataspacasa.domain.usecase.auth.SignOutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showSuccessDialog: Boolean = false
) {
    val isSubmitEnabled: Boolean
        get() = !isLoading && isFormLocallyValid

    private val isFormLocallyValid: Boolean
        get() = currentPassword.isNotEmpty() &&
                newPassword.isNotEmpty() &&
                confirmPassword.isNotEmpty() &&
                newPassword.length in 8..64 &&
                newPassword.toByteArray(Charsets.UTF_8).size <= 72 &&
                newPassword != currentPassword &&
                newPassword == confirmPassword
}

@HiltViewModel
class ChangePasswordViewModel @Inject constructor(
    private val changePasswordUseCase: ChangePasswordUseCase,
    private val signOutUseCase: SignOutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState.asStateFlow()

    fun onCurrentPasswordChange(value: String) {
        _uiState.value = _uiState.value.copy(currentPassword = value)
        validateOnChange()
    }

    fun onNewPasswordChange(value: String) {
        _uiState.value = _uiState.value.copy(newPassword = value)
        validateOnChange()
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.value = _uiState.value.copy(confirmPassword = value)
        validateOnChange()
    }

    fun validateOnChange() {
        validate()
    }

    fun changePassword() {
        val state = _uiState.value
        if (state.isLoading || state.showSuccessDialog) return
        if (!validate()) return
        viewModelScope.launch { doChangePassword() }
    }

    fun confirmSuccessAndSignOut() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                signOutUseCase.execute()
            } catch (_: Exception) {
                // Backend revokes tokens; local session will be cleared regardless by SignOutUseCase.
            } finally {
                clearSensitiveState()
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    // Returns true if the form is locally valid; sets per-field errors as a side effect.
    private fun validate(): Boolean {
        val s = _uiState.value
        var valid = true

        val currentErr = if (s.currentPassword.isEmpty()) {
            valid = false; "Ingresa tu contraseña actual."
        } else null

        val newPasswordBytes = s.newPassword.toByteArray(Charsets.UTF_8).size
        val newErr = when {
            s.newPassword.isEmpty() -> { valid = false; "Ingresa tu nueva contraseña." }
            s.newPassword.length !in 8..64 -> { valid = false; "La nueva contraseña debe tener entre 8 y 64 caracteres." }
            newPasswordBytes > 72 -> { valid = false; "La nueva contraseña excede el máximo permitido (72 bytes UTF-8)." }
            s.newPassword == s.currentPassword -> { valid = false; "La nueva contraseña debe ser diferente de la actual." }
            else -> null
        }

        val confirmErr = when {
            s.confirmPassword.isEmpty() -> { valid = false; "Confirma tu nueva contraseña." }
            s.confirmPassword != s.newPassword -> { valid = false; "Las contraseñas nuevas no coinciden." }
            else -> null
        }

        _uiState.value = s.copy(
            currentPasswordError = currentErr,
            newPasswordError = newErr,
            confirmPasswordError = confirmErr
        )
        return valid
    }

    private suspend fun doChangePassword() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        try {
            changePasswordUseCase.execute(
                currentPassword = _uiState.value.currentPassword,
                newPassword = _uiState.value.newPassword,
                confirmPassword = _uiState.value.confirmPassword
            )
            _uiState.value = _uiState.value.copy(isLoading = false, showSuccessDialog = true)
        } catch (e: AppError) {
            _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = mapError(e))
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = "No pudimos cambiar tu contraseña. Intenta nuevamente."
            )
        }
    }

    private fun clearSensitiveState() {
        _uiState.value = ChangePasswordUiState()
    }

    private fun mapError(error: AppError): String = when (error) {
        AppError.InvalidRequest -> "Completa todos los campos."
        AppError.PasswordMismatch -> "Las contraseñas nuevas no coinciden."
        AppError.InvalidNewPassword -> "La nueva contraseña no cumple con los requisitos de seguridad."
        AppError.PasswordUnchanged -> "La nueva contraseña debe ser diferente de la actual."
        AppError.InvalidCurrentPassword -> "Tu contraseña actual es incorrecta."
        AppError.SessionExpired, AppError.NotAuthenticated -> "Tu sesión ha expirado. Inicia sesión nuevamente."
        AppError.NetworkUnavailable -> "No pudimos conectarnos. Revisa tu conexión e intenta nuevamente."
        is AppError.TooManyRequests -> {
            val seconds = error.retryAfter
            if (seconds != null && seconds > 0)
                "Has realizado demasiados intentos. Intenta de nuevo en $seconds segundos."
            else
                "Has realizado demasiados intentos. Intenta nuevamente más tarde."
        }
        else -> "No pudimos cambiar tu contraseña. Intenta nuevamente."
    }
}
