package com.cadena.pataspacasa.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadena.pataspacasa.domain.repository.AuthRepository
import com.cadena.pataspacasa.domain.repository.SessionState
import com.cadena.pataspacasa.domain.usecase.emailverification.GetEmailVerificationStatusUseCase
import kotlinx.coroutines.CancellationException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val getEmailVerificationStatus: GetEmailVerificationStatusUseCase
) : ViewModel() {
    val state: StateFlow<SessionState?> = authRepository.observeAuthState().stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        null
    )

    suspend fun unverifiedEmail(): String? = try {
        val status = getEmailVerificationStatus.execute()
        status.email.takeUnless { status.verified || it.isBlank() }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}
