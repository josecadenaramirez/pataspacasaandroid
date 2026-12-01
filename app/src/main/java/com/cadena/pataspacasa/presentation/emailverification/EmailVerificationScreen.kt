package com.cadena.pataspacasa.presentation.emailverification

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cadena.pataspacasa.presentation.common.PrimaryButton
import com.cadena.pataspacasa.presentation.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailVerificationScreen(
    viewModel: EmailVerificationViewModel = hiltViewModel(),
    canSkip: Boolean,
    onVerified: () -> Unit,
    onSkip: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Collect one-shot navigation events from channel
    LaunchedEffect(Unit) {
        viewModel.navEvent.collect { event ->
            when (event) {
                EmailVerificationNavEvent.Verified -> onVerified()
            }
        }
    }

    // Also observe state-based navigate flag (for cases where channel delivery timing varies)
    val navigateVerified = uiState.navigateVerified
    LaunchedEffect(navigateVerified) {
        if (navigateVerified) {
            viewModel.consumeNavigateVerified()
            onVerified()
        }
    }

    // Send initial status check once on composition
    LaunchedEffect(Unit) {
        viewModel.onAppear()
    }

    // Linked pets dialog
    if (uiState.showLinkedPetsAlert) {
        AlertDialog(
            onDismissRequest = { /* required confirmation */ },
            title = { Text("¡Encontramos tus mascotas!") },
            text = {
                val count = uiState.linkedPetsCount
                val msg = if (count == 1)
                    "Vinculamos automáticamente 1 mascota registrada con tu correo electrónico."
                else
                    "Vinculamos automáticamente $count mascotas registradas con tu correo electrónico."
                Text(msg)
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmedLinkedPets() }) {
                    Text("¡Genial!", color = AppColors.Primary)
                }
            }
        )
    }

    // Error dialog (for non-code errors)
    uiState.error?.let { error ->
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = {
                val isCodeError = error is com.cadena.pataspacasa.core.error.AppError.InvalidVerificationCode ||
                        error is com.cadena.pataspacasa.core.error.AppError.VerificationCodeExpired ||
                        error is com.cadena.pataspacasa.core.error.AppError.VerificationCodeUsed
                Text(if (isCodeError) "Código incorrecto" else "Error")
            },
            text = { Text(error.userMessage) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) { Text("Entendido") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("") },
                actions = {
                    if (canSkip) {
                        TextButton(onClick = onSkip) {
                            Text("Verificar más tarde", color = AppColors.TextSecondary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.BackgroundPrimary)
            )
        },
        containerColor = AppColors.BackgroundPrimary
    ) { paddingValues ->
        if (uiState.isCheckingStatus) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppColors.Primary)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            // Header
            EmailVerificationHeader(email = uiState.userEmail)

            // 6-digit code boxes
            OtpCodeInput(
                digits = uiState.codeDigits,
                onDigitChange = { digit, index -> viewModel.updateDigit(digit, index) },
                onPaste = { text -> viewModel.handlePaste(text) },
                onConfirm = { viewModel.confirm() }
            )

            // Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PrimaryButton(
                    title = "Verificar correo",
                    onClick = { viewModel.confirm() },
                    isLoading = uiState.isSending,
                    enabled = uiState.isCodeComplete && !uiState.isSending
                )

                ResendSection(
                    cooldown = uiState.resendCooldown,
                    isResending = uiState.isResending,
                    canResend = uiState.canResend,
                    onResend = { viewModel.resendCode() }
                )
            }
        }
    }
}

@Composable
private fun EmailVerificationHeader(email: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(top = 8.dp)
    ) {
        // Email icon in branded circle
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(AppColors.Primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Email,
                contentDescription = null,
                tint = AppColors.Primary,
                modifier = Modifier.size(44.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Verifica tu correo",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Enviamos un código de 6 dígitos a:",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Text(
                text = email.ifEmpty { "tu correo electrónico" },
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun OtpCodeInput(
    digits: List<String>,
    onDigitChange: (String, Int) -> Unit,
    onPaste: (String) -> Unit,
    onConfirm: () -> Unit
) {
    val focusRequesters = remember { List(6) { FocusRequester() } }
    var focusedIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(digits) {
        // Auto-advance to first empty cell when code is pasted
        val firstEmpty = digits.indexOfFirst { it.isEmpty() }
        if (firstEmpty >= 0 && digits.any { it.isNotEmpty() }) {
            runCatching { focusRequesters[firstEmpty].requestFocus() }
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(6) { index ->
            OtpCell(
                value = digits[index],
                isFocused = focusedIndex == index,
                focusRequester = focusRequesters[index],
                onFocusChange = { focused -> if (focused) focusedIndex = index },
                onValueChange = { newValue ->
                    when {
                        // Paste: 6+ digits received at once
                        newValue.filter { it.isDigit() }.length >= 6 -> {
                            onPaste(newValue)
                        }
                        // Normal input
                        newValue.length <= 1 -> {
                            onDigitChange(newValue, index)
                            if (newValue.isNotEmpty() && index < 5) {
                                runCatching { focusRequesters[index + 1].requestFocus() }
                            } else if (newValue.isNotEmpty() && index == 5) {
                                // Last digit filled – trigger confirmation
                                onConfirm()
                            }
                        }
                    }
                },
                onBackspace = {
                    if (digits[index].isEmpty() && index > 0) {
                        onDigitChange("", index - 1)
                        runCatching { focusRequesters[index - 1].requestFocus() }
                    } else {
                        onDigitChange("", index)
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun OtpCell(
    value: String,
    isFocused: Boolean,
    focusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isFocused -> AppColors.Primary
        value.isNotEmpty() -> AppColors.PrimaryLight.copy(alpha = 0.5f)
        else -> AppColors.Border
    }
    val borderWidth = if (isFocused) 2.dp else 1.5.dp

    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.BackgroundSurface)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .onFocusChanged { onFocusChange(it.isFocused) }
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace) {
                        onBackspace()
                        true
                    } else false
                },
            textStyle = MaterialTheme.typography.headlineSmall.copy(
                textAlign = TextAlign.Center,
                color = AppColors.TextPrimary
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(AppColors.Primary),
            singleLine = true,
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    innerTextField()
                }
            }
        )
    }
}

@Composable
private fun ResendSection(
    cooldown: Int,
    isResending: Boolean,
    canResend: Boolean,
    onResend: () -> Unit
) {
    AnimatedContent(
        targetState = cooldown > 0,
        transitionSpec = {
            fadeIn(tween(300)) togetherWith fadeOut(tween(300))
        },
        label = "resend_section"
    ) { isCoolingDown ->
        if (isCoolingDown) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(44.dp)
            ) {
                Text(
                    text = "Reenviar código en ${cooldown}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDisabled
                )
            }
        } else {
            TextButton(
                onClick = onResend,
                enabled = canResend,
                modifier = Modifier.height(44.dp)
            ) {
                if (isResending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = AppColors.Primary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = "Reenviar código",
                    color = if (canResend) AppColors.Primary else AppColors.TextDisabled
                )
            }
        }
    }
}
