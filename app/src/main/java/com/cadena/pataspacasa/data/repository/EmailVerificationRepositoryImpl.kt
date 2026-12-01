package com.cadena.pataspacasa.data.repository

import com.cadena.pataspacasa.data.datasource.EmailVerificationDataSource
import com.cadena.pataspacasa.domain.entity.ConfirmVerificationResult
import com.cadena.pataspacasa.domain.entity.EmailVerificationStatus
import com.cadena.pataspacasa.domain.entity.SendVerificationResult
import com.cadena.pataspacasa.domain.repository.EmailVerificationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmailVerificationRepositoryImpl @Inject constructor(
    private val dataSource: EmailVerificationDataSource
) : EmailVerificationRepository {
    override suspend fun getStatus(): EmailVerificationStatus = dataSource.getStatus()
    override suspend fun sendCode(): SendVerificationResult = dataSource.sendCode()
    override suspend fun confirmCode(code: String): ConfirmVerificationResult = dataSource.confirmCode(code)
}
