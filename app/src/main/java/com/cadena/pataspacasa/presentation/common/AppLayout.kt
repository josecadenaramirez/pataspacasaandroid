package com.cadena.pataspacasa.presentation.common

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cadena.pataspacasa.presentation.theme.AppColors

internal object AppDimens {
    val spacing = 16.dp
    val screenPadding = 20.dp
    val sectionPadding = 24.dp
    val contentMaxWidth = 640.dp
}

internal fun Modifier.screenContentWidth(): Modifier =
    wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = AppDimens.contentMaxWidth).fillMaxWidth()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppBackBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.BackgroundPrimary)
    )
}

@Composable
internal fun SuccessFeedback() {
    val view = LocalView.current
    val played = rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(view) {
        if (!played.value && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        }
        played.value = true
    }
}
