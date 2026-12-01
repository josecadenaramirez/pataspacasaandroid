package com.cadena.pataspacasa.presentation.common

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cadena.pataspacasa.presentation.theme.AppColors

private data class LoadingRequest(val owner: Any, val message: String?)
private class LoadingRegistry {
    val requests = mutableStateMapOf<Any, LoadingRequest>()
}

private val LocalLoadingRegistry = compositionLocalOf<LoadingRegistry?> { null }

@Composable
fun BlockingLoading(message: String? = null, active: Boolean = message != null) {
    val registry = LocalLoadingRegistry.current ?: return
    val owner = LocalLifecycleOwner.current
    val id = remember { Any() }
    DisposableEffect(registry, owner, message, active) {
        if (active) registry.requests[id] = LoadingRequest(owner, message)
        onDispose { registry.requests.remove(id) }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun BlockingLoadingHost(activeOwner: Any?, content: @Composable () -> Unit) {
    val registry = remember { LoadingRegistry() }
    val request = registry.requests.values.firstOrNull { it.owner == activeOwner }
    val blocking = request != null
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(blocking) {
        if (blocking) {
            keyboard?.hide()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().then(
            if (blocking) Modifier.clearAndSetSemantics { invisibleToUser() } else Modifier
        )) {
            CompositionLocalProvider(LocalLoadingRegistry provides registry, content = content)
        }
        BackHandler(enabled = blocking) {}
        AnimatedVisibility(
            visible = blocking,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val overlayFocus = remember { FocusRequester() }
            LaunchedEffect(blocking) {
                if (blocking) overlayFocus.requestFocus()
            }
            Box(
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .then(if (blocking) Modifier.focusRequester(overlayFocus)
                        .onPreviewKeyEvent { true }.focusable().pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                            }
                        }
                    } else Modifier)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(AppDimens.screenPadding),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = MaterialTheme.shapes.large, color = AppColors.BackgroundSurface) {
                    Column(
                        Modifier.padding(AppDimens.sectionPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spacing)
                    ) {
                        BrandLoadingIndicator()
                        val label = remember { mutableStateOf(request?.message ?: "Procesando…") }
                        SideEffect { if (request != null) label.value = request.message ?: "Procesando…" }
                        Text(
                            label.value,
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BrandLoadingIndicator(color: Color = AppColors.Primary) {
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(56.dp), color = color)
        Icon(Icons.Default.Pets, contentDescription = null, tint = color)
    }
}
