package com.cadena.pataspacasa.domain.entity

data class EmailVerificationStatus(val email: String, val verified: Boolean)

data class SendVerificationResult(val expiresIn: Int, val resendAfter: Int)

data class ConfirmVerificationResult(val verified: Boolean, val linkedPetsCount: Int)
