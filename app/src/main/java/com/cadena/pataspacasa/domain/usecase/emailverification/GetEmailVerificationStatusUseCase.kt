package com.cadena.pataspacasa.domain.usecase.emailverification

import com.cadena.pataspacasa.domain.entity.EmailVerificationStatus
import com.cadena.pataspacasa.domain.repository.EmailVerificationRepository
import javax.inject.Inject

class GetEmailVerificationStatusUseCase @Inject constructor(
    private val repository: EmailVerificationRepository
) {
    suspend fun execute(): EmailVerificationStatus = repository.getStatus()
}
