package com.cadena.pataspacasa.domain.repository

import com.cadena.pataspacasa.domain.entity.ConfirmVerificationResult
import com.cadena.pataspacasa.domain.entity.EmailVerificationStatus
import com.cadena.pataspacasa.domain.entity.SendVerificationResult

interface EmailVerificationRepository {
    suspend fun getStatus(): EmailVerificationStatus
    suspend fun sendCode(): SendVerificationResult
    suspend fun confirmCode(code: String): ConfirmVerificationResult
}
