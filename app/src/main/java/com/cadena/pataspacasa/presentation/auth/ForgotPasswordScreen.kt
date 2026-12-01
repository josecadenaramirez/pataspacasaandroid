package com.cadena.pataspacasa.presentation.auth

import com.cadena.pataspacasa.presentation.common.AppBackBar
import com.cadena.pataspacasa.presentation.common.screenContentWidth
import com.cadena.pataspacasa.presentation.common.BlockingLoading
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cadena.pataspacasa.presentation.common.AppTextField
import com.cadena.pataspacasa.presentation.common.PrimaryButton
import com.cadena.pataspacasa.presentation.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    viewModel: ForgotPasswordViewModel = hiltViewModel(),
    initialEmail: String = "",
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BlockingLoading(if (uiState.isLoading) "Enviando correo…" else null)

    LaunchedEffect(initialEmail) {
        viewModel.setInitialEmail(initialEmail)
    }

    uiState.error?.let { error ->
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("Error") },
            text = { Text(error.userMessage) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) { Text("Entendido") }
            }
        )
    }

    Scaffold(
        topBar = {
            AppBackBar("Recuperar contraseña", onNavigateBack)
        },
        containerColor = AppColors.BackgroundPrimary
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .screenContentWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))

            if (uiState.emailSent) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("✉️", style = MaterialTheme.typography.displaySmall)
                    Text("Revisa tu correo", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(
                        "Te enviamos un correo a ${uiState.email} para que puedas restablecer tu contraseña.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = onNavigateBack) {
                        Text("Volver al inicio", color = AppColors.Primary)
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("¿Olvidaste tu contraseña?", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Ingresa tu email y te enviaremos un enlace para crear una nueva contraseña.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(32.dp))

                AppTextField(
                    label = "Correo electrónico",
                    value = uiState.email,
                    onValueChange = viewModel::onEmailChange,
                    placeholder = "hola@ejemplo.com",
                    errorMessage = uiState.emailError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                Spacer(Modifier.height(24.dp))

                PrimaryButton(
                    title = "Enviar correo",
                    onClick = { viewModel.sendReset() },
                    enabled = !uiState.isLoading
                )
            }
        }
    }
}
