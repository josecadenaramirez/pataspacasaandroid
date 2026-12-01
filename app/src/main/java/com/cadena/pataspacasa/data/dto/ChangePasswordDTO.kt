package com.cadena.pataspacasa.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class ChangePasswordRequestDTO(
    val currentPassword: String,
    val newPassword: String,
    val confirmPassword: String
)

@Serializable
data class ChangePasswordResponseDTO(
    val ok: Boolean,
    val message: String
)

@Serializable
data class ChangePasswordErrorDTO(
    val error: String,
    val retryAfter: Int? = null
)
