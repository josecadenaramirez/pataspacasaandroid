package com.cadena.pataspacasa.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class EmailVerificationStatusResponseDTO(
    val email: String,
    val verified: Boolean
)

@Serializable
data class SendEmailVerificationResponseDTO(
    val ok: Boolean,
    val expiresIn: Int,
    val resendAfter: Int
)

@Serializable
data class ConfirmEmailVerificationRequestDTO(val code: String)

@Serializable
data class ConfirmEmailVerificationResponseDTO(
    val ok: Boolean,
    val verified: Boolean,
    val linkedPetsCount: Int
)

@Serializable
data class EmailVerificationErrorDTO(
    val error: String,
    val retryAfter: Int? = null
)
