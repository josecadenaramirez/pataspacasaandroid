package com.cadena.pataspacasa.presentation.home

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import coil.compose.AsyncImage
import com.cadena.pataspacasa.domain.entity.Pet
import com.cadena.pataspacasa.domain.entity.PetSpecies
import com.cadena.pataspacasa.presentation.common.*
import com.cadena.pataspacasa.presentation.theme.AppColors
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onNavigateToPetDetail: (String) -> Unit,
    onNavigateToAddPet: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.loadData()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val refreshError by viewModel.refreshError.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    LaunchedEffect(refreshError) {
        val message = refreshError ?: return@LaunchedEffect
        val result = snackbarHost.showSnackbar(message, actionLabel = "Reintentar")
        viewModel.dismissRefreshError()
        if (result == SnackbarResult.ActionPerformed) viewModel.refresh()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TopAppBar(
                title = {},
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(Icons.Default.Person, contentDescription = "Perfil", tint = AppColors.TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.BackgroundPrimary)
            )
        },
        containerColor = AppColors.BackgroundPrimary
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                viewModel.refresh()
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 280.dp),
                modifier = Modifier.fillMaxSize().screenContentWidth(),
                contentPadding = PaddingValues(horizontal = AppDimens.screenPadding, vertical = AppDimens.spacing),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spacing),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spacing)
            ) {
                // Header greeting
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val firstName = userName.split(" ").firstOrNull() ?: userName
                        Text(
                            text = "Hola $firstName 👋",
                            style = MaterialTheme.typography.displaySmall
                        )
                        Text(
                            text = "Aquí están tus compañeros",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.TextSecondary
                        )
                    }
                }

                // Pets section header
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Mis mascotas",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                when (val state = uiState) {
                    is HomeUiState.Loading -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = AppColors.Primary)
                            }
                        }
                    }
                    is HomeUiState.Success -> {
                        items(state.pets, key = { it.id }) { pet ->
                            PetCard(pet = pet, onClick = { onNavigateToPetDetail(pet.id) }, modifier = Modifier.animateItem())
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(Modifier.height(8.dp))
                            PrimaryButton(title = "Agregar mascota", onClick = onNavigateToAddPet)
                        }
                    }
                    is HomeUiState.Empty -> {
                        item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.animateItem()) {
                                EmptyStateView(
                                    title = "Aún no tienes mascotas",
                                    description = "Registra a tu primer compañero y empieza a protegerlo con una placa NFC.",
                                    actionTitle = "Registrar mi primera mascota",
                                    onAction = onNavigateToAddPet
                                )
                            }
                        }
                    }
                    is HomeUiState.Error -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ErrorView(
                                message = state.message,
                                onRetry = { viewModel.retry() }
                            )
                        }
                    }
                    is HomeUiState.Offline -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text("📵", style = MaterialTheme.typography.displaySmall)
                                Text("Sin conexión", style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    "Revisa tu conexión a internet.",
                                    color = AppColors.TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                OutlinedButton(onClick = { viewModel.retry() }) { Text("Reintentar") }
                            }
                        }
                    }
                    is HomeUiState.Unauthorized -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text("🔒", style = MaterialTheme.typography.displaySmall)
                                Text("Sesión expirada", style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    "Inicia sesión de nuevo para continuar.",
                                    color = AppColors.TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PetCard(
    pet: Pet,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.BackgroundSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(AppColors.BackgroundSecondary),
                contentAlignment = Alignment.Center
            ) {
                if (!pet.photoUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = pet.photoUrl,
                        contentDescription = pet.name,
                        placeholder = rememberVectorPainter(Icons.Default.Pets),
                        error = rememberVectorPainter(Icons.Default.Pets),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = when (pet.species) {
                            PetSpecies.DOG -> "🐕"
                            PetSpecies.CAT -> "🐈"
                            PetSpecies.OTHER -> "🐾"
                        },
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(pet.name, style = MaterialTheme.typography.titleLarge)
                if (pet.isLost) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = AppColors.BadgeLost
                    ) {
                        Text(
                            text = "Perdido",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.TextOnDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = buildString {
                        if (pet.breed.isNotEmpty()) append(pet.breed)
                        if (pet.breed.isNotEmpty() && pet.species != PetSpecies.OTHER) append(" · ")
                        if (pet.species != PetSpecies.OTHER) append(pet.species.displayName)
                    }.ifEmpty { pet.species.displayName },
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
                if (!pet.hasNFCTag) {
                    Text(
                        text = "Sin placa NFC",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextDisabled
                    )
                }
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = AppColors.TextDisabled
            )
        }
    }
}
