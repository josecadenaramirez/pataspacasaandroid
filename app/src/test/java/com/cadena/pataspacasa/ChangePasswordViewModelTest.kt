package com.cadena.pataspacasa

import com.cadena.pataspacasa.core.error.AppError
import com.cadena.pataspacasa.domain.usecase.auth.ChangePasswordUseCase
import com.cadena.pataspacasa.domain.usecase.auth.SignOutUseCase
import com.cadena.pataspacasa.presentation.user.ChangePasswordViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChangePasswordViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var changePasswordUseCase: ChangePasswordUseCase
    private lateinit var signOutUseCase: SignOutUseCase

    private fun buildVm() = ChangePasswordViewModel(changePasswordUseCase, signOutUseCase)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        changePasswordUseCase = mockk(relaxed = true)
        signOutUseCase = mockk(relaxed = true)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    // --- Validation ---

    @Test
    fun `submit disabled when form is empty`() = runTest {
        val vm = buildVm()
        assertFalse(vm.uiState.value.isSubmitEnabled)
    }

    @Test
    fun `submit disabled when new password is too short`() = runTest {
        val vm = buildVm()
        vm.onCurrentPasswordChange("oldPass1")
        vm.onNewPasswordChange("short")
        vm.onConfirmPasswordChange("short")
        assertFalse(vm.uiState.value.isSubmitEnabled)
    }

    @Test
    fun `submit disabled when new password same as current`() = runTest {
        val vm = buildVm()
        vm.onCurrentPasswordChange("SamePass1")
        vm.onNewPasswordChange("SamePass1")
        vm.onConfirmPasswordChange("SamePass1")
        assertFalse(vm.uiState.value.isSubmitEnabled)
    }

    @Test
    fun `submit disabled when passwords do not match`() = runTest {
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass2!")
        assertFalse(vm.uiState.value.isSubmitEnabled)
    }

    @Test
    fun `submit enabled when form is locally valid`() = runTest {
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        assertTrue(vm.uiState.value.isSubmitEnabled)
    }

    @Test
    fun `validate sets per-field errors for empty fields`() = runTest {
        val vm = buildVm()
        vm.changePassword()
        assertNotNull(vm.uiState.value.currentPasswordError)
        assertNotNull(vm.uiState.value.newPasswordError)
        assertNotNull(vm.uiState.value.confirmPasswordError)
    }

    @Test
    fun `validate reports new password too short`() = runTest {
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("abc")
        vm.onConfirmPasswordChange("abc")
        vm.changePassword()
        assertNotNull(vm.uiState.value.newPasswordError)
        coVerify(exactly = 0) { changePasswordUseCase.execute(any(), any(), any()) }
    }

    // --- Successful change ---

    @Test
    fun `changePassword shows success dialog on ok`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } returns Unit
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertTrue(vm.uiState.value.showSuccessDialog)
        assertNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `confirmSuccessAndSignOut calls signOut`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } returns Unit
        coEvery { signOutUseCase.execute() } returns Unit
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        vm.confirmSuccessAndSignOut()
        coVerify { signOutUseCase.execute() }
    }

    @Test
    fun `confirmSuccessAndSignOut clears sensitive state`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } returns Unit
        coEvery { signOutUseCase.execute() } returns Unit
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        vm.confirmSuccessAndSignOut()
        assertEquals("", vm.uiState.value.currentPassword)
        assertEquals("", vm.uiState.value.newPassword)
        assertEquals("", vm.uiState.value.confirmPassword)
    }

    // --- Error mapping ---

    @Test
    fun `invalid current password shows correct message`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } throws AppError.InvalidCurrentPassword
        val vm = buildVm()
        vm.onCurrentPasswordChange("WrongPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertEquals("Tu contraseña actual es incorrecta.", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.showSuccessDialog)
    }

    @Test
    fun `password mismatch error shows correct message`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } throws AppError.PasswordMismatch
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertEquals("Las contraseñas nuevas no coinciden.", vm.uiState.value.errorMessage)
    }

    @Test
    fun `invalid new password error shows correct message`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } throws AppError.InvalidNewPassword
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertEquals("La nueva contraseña no cumple con los requisitos de seguridad.", vm.uiState.value.errorMessage)
    }

    @Test
    fun `password unchanged error shows correct message`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } throws AppError.PasswordUnchanged
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertEquals("La nueva contraseña debe ser diferente de la actual.", vm.uiState.value.errorMessage)
    }

    @Test
    fun `network error shows correct message`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } throws AppError.NetworkUnavailable
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertEquals("No pudimos conectarnos. Revisa tu conexión e intenta nuevamente.", vm.uiState.value.errorMessage)
    }

    @Test
    fun `session expired error shows correct message`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } throws AppError.SessionExpired
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertEquals("Tu sesión ha expirado. Inicia sesión nuevamente.", vm.uiState.value.errorMessage)
    }

    @Test
    fun `rate limiting with retryAfter shows countdown message`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } throws AppError.TooManyRequests(45)
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertTrue(vm.uiState.value.errorMessage?.contains("45") == true)
    }

    @Test
    fun `clearError removes error message`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } throws AppError.InvalidCurrentPassword
        val vm = buildVm()
        vm.onCurrentPasswordChange("WrongPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        assertNotNull(vm.uiState.value.errorMessage)
        vm.clearError()
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `duplicate submit while loading is ignored`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } returns Unit
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        // After success, showSuccessDialog is true; a second submit should not call use case again
        vm.changePassword()
        coVerify(exactly = 1) { changePasswordUseCase.execute(any(), any(), any()) }
    }

    @Test
    fun `signOut failure during confirmSuccessAndSignOut clears state anyway`() = runTest {
        coEvery { changePasswordUseCase.execute(any(), any(), any()) } returns Unit
        coEvery { signOutUseCase.execute() } throws AppError.NetworkUnavailable
        val vm = buildVm()
        vm.onCurrentPasswordChange("OldPass1")
        vm.onNewPasswordChange("NewPass1!")
        vm.onConfirmPasswordChange("NewPass1!")
        vm.changePassword()
        vm.confirmSuccessAndSignOut()
        // State should be cleared regardless of signOut failure
        assertEquals("", vm.uiState.value.currentPassword)
    }
}
