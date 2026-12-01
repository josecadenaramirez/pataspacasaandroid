package com.cadena.pataspacasa

import com.cadena.pataspacasa.core.error.AppError
import com.cadena.pataspacasa.domain.entity.ConfirmVerificationResult
import com.cadena.pataspacasa.domain.entity.EmailVerificationStatus
import com.cadena.pataspacasa.domain.entity.SendVerificationResult
import com.cadena.pataspacasa.domain.usecase.emailverification.ConfirmEmailVerificationUseCase
import com.cadena.pataspacasa.domain.usecase.emailverification.GetEmailVerificationStatusUseCase
import com.cadena.pataspacasa.domain.usecase.emailverification.SendVerificationEmailUseCase
import com.cadena.pataspacasa.presentation.emailverification.EmailVerificationViewModel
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
class EmailVerificationViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var getStatusUseCase: GetEmailVerificationStatusUseCase
    private lateinit var sendUseCase: SendVerificationEmailUseCase
    private lateinit var confirmUseCase: ConfirmEmailVerificationUseCase

    private fun buildVm() = EmailVerificationViewModel(getStatusUseCase, sendUseCase, confirmUseCase)

    private val notVerifiedStatus = EmailVerificationStatus("test@example.com", verified = false)
    private val verifiedStatus = EmailVerificationStatus("test@example.com", verified = true)
    private val sendResult = SendVerificationResult(expiresIn = 600, resendAfter = 60)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        getStatusUseCase = mockk(relaxed = true)
        sendUseCase = mockk(relaxed = true)
        confirmUseCase = mockk(relaxed = true)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `onAppear sets navigateVerified when already verified`() = runTest {
        coEvery { getStatusUseCase.execute() } returns verifiedStatus
        val vm = buildVm()
        vm.onAppear()
        assertTrue(vm.uiState.value.navigateVerified)
        coVerify(exactly = 0) { sendUseCase.execute() }
    }

    @Test
    fun `onAppear sends code when not yet verified`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        val vm = buildVm()
        vm.onAppear()
        coVerify { sendUseCase.execute() }
        assertEquals("test@example.com", vm.uiState.value.userEmail)
    }

    @Test
    fun `onAppear is idempotent on multiple calls`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        val vm = buildVm()
        vm.onAppear()
        vm.onAppear()
        coVerify(exactly = 1) { getStatusUseCase.execute() }
    }

    @Test
    fun `confirm succeeds without pets and sets navigateVerified`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        coEvery { confirmUseCase.execute(any()) } returns ConfirmVerificationResult(verified = true, linkedPetsCount = 0)
        val vm = buildVm()
        vm.onAppear()
        repeat(6) { i -> vm.updateDigit("1", i) }
        vm.confirm()
        assertTrue(vm.uiState.value.navigateVerified)
        assertFalse(vm.uiState.value.isSending)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `confirm with linked pets shows alert before navigating`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        coEvery { confirmUseCase.execute(any()) } returns ConfirmVerificationResult(verified = true, linkedPetsCount = 2)
        val vm = buildVm()
        vm.onAppear()
        repeat(6) { i -> vm.updateDigit("1", i) }
        vm.confirm()
        assertTrue(vm.uiState.value.showLinkedPetsAlert)
        assertEquals(2, vm.uiState.value.linkedPetsCount)
        assertFalse(vm.uiState.value.navigateVerified)
        vm.confirmedLinkedPets()
        assertFalse(vm.uiState.value.showLinkedPetsAlert)
        assertTrue(vm.uiState.value.navigateVerified)
    }

    @Test
    fun `confirm with invalid code shows error and clears digits`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        coEvery { confirmUseCase.execute(any()) } throws AppError.InvalidVerificationCode
        val vm = buildVm()
        vm.onAppear()
        repeat(6) { i -> vm.updateDigit("1", i) }
        vm.confirm()
        assertEquals(AppError.InvalidVerificationCode, vm.uiState.value.error)
        assertTrue(vm.uiState.value.codeDigits.all { it.isEmpty() })
    }

    @Test
    fun `confirm with expired code shows error and clears digits`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        coEvery { confirmUseCase.execute(any()) } throws AppError.VerificationCodeExpired
        val vm = buildVm()
        vm.onAppear()
        repeat(6) { i -> vm.updateDigit("1", i) }
        vm.confirm()
        assertEquals(AppError.VerificationCodeExpired, vm.uiState.value.error)
    }

    @Test
    fun `emailAlreadyVerified during confirm sets navigateVerified`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        coEvery { confirmUseCase.execute(any()) } throws AppError.EmailAlreadyVerified
        val vm = buildVm()
        vm.onAppear()
        repeat(6) { i -> vm.updateDigit("1", i) }
        vm.confirm()
        assertTrue(vm.uiState.value.navigateVerified)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `tooManyRequests on sendCode starts cooldown`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } throws AppError.TooManyRequests(30)
        val vm = buildVm()
        vm.onAppear()
        assertEquals(30, vm.uiState.value.resendCooldown)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `handlePaste fills all six cells`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        val vm = buildVm()
        vm.onAppear()
        vm.handlePaste("1 2 3 4 5 6")
        assertEquals(listOf("1", "2", "3", "4", "5", "6"), vm.uiState.value.codeDigits)
    }

    @Test
    fun `handlePaste ignores strings with fewer than 6 digits`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        val vm = buildVm()
        vm.onAppear()
        vm.handlePaste("123")
        assertTrue(vm.uiState.value.codeDigits.all { it.isEmpty() })
    }

    @Test
    fun `network error during status check shows error`() = runTest {
        coEvery { getStatusUseCase.execute() } throws AppError.NetworkUnavailable
        val vm = buildVm()
        vm.onAppear()
        assertEquals(AppError.NetworkUnavailable, vm.uiState.value.error)
    }

    @Test
    fun `emailUnavailable during sendCode shows error`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } throws AppError.EmailUnavailable
        val vm = buildVm()
        vm.onAppear()
        assertEquals(AppError.EmailUnavailable, vm.uiState.value.error)
    }

    @Test
    fun `clearError removes error from state`() = runTest {
        coEvery { getStatusUseCase.execute() } throws AppError.NetworkUnavailable
        val vm = buildVm()
        vm.onAppear()
        assertNotNull(vm.uiState.value.error)
        vm.clearError()
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `resendCode is blocked when cooldown is active`() = runTest {
        coEvery { getStatusUseCase.execute() } returns notVerifiedStatus
        coEvery { sendUseCase.execute() } returns sendResult
        val vm = buildVm()
        vm.onAppear()
        // Cooldown was set to 60; resend should not call sendCode again
        vm.resendCode()
        coVerify(exactly = 1) { sendUseCase.execute() }
    }
}
