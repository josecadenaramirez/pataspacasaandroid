package com.cadena.pataspacasa.domain.usecase.emailverification

import com.cadena.pataspacasa.domain.entity.ConfirmVerificationResult
import com.cadena.pataspacasa.domain.repository.EmailVerificationRepository
import javax.inject.Inject

class ConfirmEmailVerificationUseCase @Inject constructor(
    private val repository: EmailVerificationRepository
) {
    suspend fun execute(code: String): ConfirmVerificationResult = repository.confirmCode(code)
}
