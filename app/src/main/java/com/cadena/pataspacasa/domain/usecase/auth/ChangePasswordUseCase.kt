package com.cadena.pataspacasa.domain.usecase.auth

import com.cadena.pataspacasa.domain.repository.AuthRepository
import javax.inject.Inject

class ChangePasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend fun execute(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ) = authRepository.changePassword(currentPassword, newPassword, confirmPassword)
}
