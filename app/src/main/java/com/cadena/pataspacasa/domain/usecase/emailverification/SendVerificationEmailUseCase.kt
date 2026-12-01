package com.cadena.pataspacasa.domain.usecase.emailverification

import com.cadena.pataspacasa.domain.entity.SendVerificationResult
import com.cadena.pataspacasa.domain.repository.EmailVerificationRepository
import javax.inject.Inject

class SendVerificationEmailUseCase @Inject constructor(
    private val repository: EmailVerificationRepository
) {
    suspend fun execute(): SendVerificationResult = repository.sendCode()
}
