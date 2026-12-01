package com.cadena.pataspacasa.presentation.user

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cadena.pataspacasa.presentation.common.AppTextField
import com.cadena.pataspacasa.presentation.common.PrimaryButton
import com.cadena.pataspacasa.presentation.theme.AppColors
import androidx.compose.foundation.text.KeyboardOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    viewModel: ChangePasswordViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Error dialog
    uiState.errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("No pudimos cambiar tu contraseña") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) { Text("Entendido") }
            }
        )
    }

    // Success dialog – user must tap "Iniciar sesión" to close and sign out
    if (uiState.showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { /* force explicit confirmation */ },
            title = { Text("Contraseña actualizada") },
            text = { Text("Tu contraseña se cambió correctamente.") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmSuccessAndSignOut() },
                    enabled = !uiState.isLoading
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AppColors.Primary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Iniciar sesión", color = AppColors.Primary)
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cambiar contraseña") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.BackgroundPrimary)
            )
        },
        containerColor = AppColors.BackgroundPrimary
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = AppColors.Primary,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = "Cambiar contraseña",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Actualiza tu contraseña para mantener tu cuenta segura.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                }
            }

            // Form card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AppColors.BackgroundSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PasswordField(
                        label = "Contraseña actual",
                        placeholder = "Ingresa tu contraseña actual",
                        value = uiState.currentPassword,
                        onValueChange = viewModel::onCurrentPasswordChange,
                        errorMessage = uiState.currentPasswordError,
                        enabled = !uiState.isLoading
                    )

                    PasswordField(
                        label = "Nueva contraseña",
                        placeholder = "Ingresa tu nueva contraseña",
                        value = uiState.newPassword,
                        onValueChange = viewModel::onNewPasswordChange,
                        errorMessage = uiState.newPasswordError,
                        enabled = !uiState.isLoading
                    )

                    PasswordField(
                        label = "Confirmar nueva contraseña",
                        placeholder = "Repite tu nueva contraseña",
                        value = uiState.confirmPassword,
                        onValueChange = viewModel::onConfirmPasswordChange,
                        errorMessage = uiState.confirmPasswordError,
                        enabled = !uiState.isLoading
                    )

                    // Password requirements
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Requisitos de contraseña",
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.TextSecondary
                        )
                        Text(
                            text = "• Entre 8 y 64 caracteres",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary
                        )
                        Text(
                            text = "• Debe ser diferente de tu contraseña actual",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            }

            PrimaryButton(
                title = "Cambiar contraseña",
                onClick = { viewModel.changePassword() },
                isLoading = uiState.isLoading,
                enabled = uiState.isSubmitEnabled
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PasswordField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    errorMessage: String?,
    enabled: Boolean
) {
    var showPassword by remember { mutableStateOf(false) }

    AppTextField(
        label = label,
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        errorMessage = errorMessage,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        isPassword = !showPassword,
        trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showPassword) "Ocultar contraseña" else "Mostrar contraseña",
                    tint = AppColors.TextSecondary
                )
            }
        }
    )
}
