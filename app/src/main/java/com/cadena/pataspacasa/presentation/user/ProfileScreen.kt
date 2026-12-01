package com.cadena.pataspacasa.presentation.user

import androidx.compose.runtime.saveable.rememberSaveable
import com.cadena.pataspacasa.presentation.common.AppBackBar
import com.cadena.pataspacasa.presentation.common.screenContentWidth
import com.cadena.pataspacasa.presentation.common.BlockingLoading
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cadena.pataspacasa.presentation.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToEmailVerification: () -> Unit,
    onNavigateToChangePassword: () -> Unit
) {
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val email by viewModel.email.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val isEmailVerified by viewModel.isEmailVerified.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    BlockingLoading(if (isProcessing) "Cerrando sesión…" else null)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshProfile() }
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }

    errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("Error") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { viewModel.clearError() }) { Text("OK") } }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Podrás volver a entrar con tu cuenta cuando quieras.") },
            confirmButton = {
                TextButton(onClick = { showLogoutConfirm = false; viewModel.signOut() }) {
                    Text("Cerrar sesión", color = AppColors.Error)
                }
            },
            dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancelar") } }
        )
    }

    Scaffold(
        topBar = {
            AppBackBar("Mi perfil", onNavigateBack)
        },
        containerColor = AppColors.BackgroundPrimary
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .screenContentWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar
            Surface(
                shape = CircleShape,
                color = AppColors.BackgroundSecondary,
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, modifier = Modifier.size(48.dp), tint = AppColors.TextSecondary)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                userName,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                email,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(24.dp))

            // Settings list
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Cuenta",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Card(
                    onClick = onNavigateToChangePassword,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.BackgroundSurface)
                ) {
                    ListItem(
                        headlineContent = { Text("Cambiar contraseña") },
                        supportingContent = { Text("Actualiza tu contraseña directamente") },
                        colors = ListItemDefaults.colors(containerColor = AppColors.BackgroundSurface)
                    )
                }

                // Show "Verificar correo" only when the status is confirmed unverified
                if (isEmailVerified == false) {
                    Spacer(Modifier.height(4.dp))
                    Card(
                        onClick = onNavigateToEmailVerification,
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = AppColors.Primary.copy(alpha = 0.08f))
                    ) {
                        ListItem(
                            headlineContent = { Text("Verificar correo", color = AppColors.Primary) },
                            supportingContent = { Text("Vincula tus mascotas por correo electrónico") },
                            leadingContent = {
                                Icon(Icons.Default.Email, contentDescription = null, tint = AppColors.Primary)
                            },
                            colors = ListItemDefaults.colors(containerColor = AppColors.Primary.copy(alpha = 0.08f))
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    "Sesión",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                Card(
                    onClick = { showLogoutConfirm = true },
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.Error.copy(alpha = 0.08f))
                ) {
                    Text(
                        "Cerrar sesión",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppColors.Error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
