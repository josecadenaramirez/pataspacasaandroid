package com.cadena.pataspacasa.data.datasource

import com.cadena.pataspacasa.core.config.AppConfiguration
import com.cadena.pataspacasa.core.error.AppError
import com.cadena.pataspacasa.data.dto.ConfirmEmailVerificationRequestDTO
import com.cadena.pataspacasa.data.dto.ConfirmEmailVerificationResponseDTO
import com.cadena.pataspacasa.data.dto.EmailVerificationErrorDTO
import com.cadena.pataspacasa.data.dto.EmailVerificationStatusResponseDTO
import com.cadena.pataspacasa.data.dto.SendEmailVerificationResponseDTO
import com.cadena.pataspacasa.data.network.RestClient
import com.cadena.pataspacasa.data.network.RestResponse
import com.cadena.pataspacasa.domain.entity.ConfirmVerificationResult
import com.cadena.pataspacasa.domain.entity.EmailVerificationStatus
import com.cadena.pataspacasa.domain.entity.SendVerificationResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmailVerificationDataSource @Inject constructor(
    private val client: RestClient,
    private val auth: BackendAuthDataSource
) {
    suspend fun getStatus(): EmailVerificationStatus =
        authorized("GET", "me/email-verification/status") { response ->
            client.decode(response, EmailVerificationStatusResponseDTO.serializer()).let {
                EmailVerificationStatus(email = it.email, verified = it.verified)
            }
        }

    suspend fun sendCode(): SendVerificationResult =
        authorized("POST", "me/email-verification/send", body = "{}") { response ->
            val dto = client.decode(response, SendEmailVerificationResponseDTO.serializer())
            if (!dto.ok) throw AppError.InvalidServerResponse
            SendVerificationResult(expiresIn = dto.expiresIn, resendAfter = dto.resendAfter)
        }

    suspend fun confirmCode(code: String): ConfirmVerificationResult {
        val body = client.json.encodeToString(
            ConfirmEmailVerificationRequestDTO.serializer(),
            ConfirmEmailVerificationRequestDTO(code = code)
        )
        return authorized("POST", "me/email-verification/confirm", body = body) { response ->
            val dto = client.decode(response, ConfirmEmailVerificationResponseDTO.serializer())
            if (!dto.ok) throw AppError.InvalidServerResponse
            ConfirmVerificationResult(verified = dto.verified, linkedPetsCount = dto.linkedPetsCount)
        }
    }

    // Retries with token refresh once on 401, following the same pattern as RestPetDataSource.
    private suspend fun <T> authorized(
        method: String,
        path: String,
        body: String? = null,
        block: (RestResponse) -> T
    ): T {
        var token = auth.getAccessToken(forceRefresh = false)
        repeat(2) { attempt ->
            val response = client.request(
                method = method,
                url = "${AppConfiguration.apiBaseUrl}/$path",
                bearerToken = token,
                body = body,
                timeoutMillis = 20_000
            )
            if (response.status == 401 && attempt == 0) {
                token = auth.getAccessToken(forceRefresh = true)
            } else {
                if (response.status !in 200..299) throw mapError(response.status, response.body)
                return block(response)
            }
        }
        throw AppError.SessionExpired
    }

    private fun mapError(status: Int, body: String): AppError {
        val dto = runCatching {
            client.json.decodeFromString(EmailVerificationErrorDTO.serializer(), body)
        }.getOrNull()

        if (dto != null) {
            return when (dto.error) {
                "invalid_verification_code" -> AppError.InvalidVerificationCode
                "verification_code_expired"  -> AppError.VerificationCodeExpired
                "verification_code_used"     -> AppError.VerificationCodeUsed
                "email_already_verified"     -> AppError.EmailAlreadyVerified
                "too_many_requests"          -> AppError.TooManyRequests(dto.retryAfter ?: 60)
                "email_unavailable"          -> AppError.EmailUnavailable
                "unauthorized"               -> AppError.SessionExpired
                "user_disabled"              -> AppError.PermissionDenied
                else                         -> AppError.ServerError(status)
            }
        }

        return when (status) {
            401  -> AppError.SessionExpired
            429  -> AppError.TooManyRequests(60)
            else -> AppError.ServerError(status)
        }
    }
}
