package com.cadena.pataspacasa

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cadena.pataspacasa.presentation.common.BlockingLoading
import com.cadena.pataspacasa.presentation.common.BlockingLoadingHost
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BlockingLoadingTest {
    @Test
    fun operationsReleaseIndependentlyAndOnlyBlockTheirDestination() {
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            val ui = InstrumentedUi()
            var first by mutableStateOf(false)
            var second by mutableStateOf(false)
            var destinationActive by mutableStateOf(true)
            var taps by mutableStateOf(0)

            scenario.onActivity { activity ->
                activity.setContent {
                    val owner = LocalLifecycleOwner.current
                    BlockingLoadingHost(activeOwner = owner.takeIf { destinationActive }) {
                        if (first) BlockingLoading("Guardando cambios…")
                        if (second) BlockingLoading("Actualizando foto…")
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                            Button(onClick = { taps++ }) { Text("Acción $taps") }
                        }
                    }
                }
            }

            val buttonBounds = ui.boundsOf("Acción 0")
            ui.onMain { first = true }
            ui.waitFor("Guardando cambios…")
            ui.tap(buttonBounds)
            ui.pressKey(KeyEvent.KEYCODE_TAB)
            ui.pressKey(KeyEvent.KEYCODE_ENTER)
            ui.pressKey(KeyEvent.KEYCODE_BACK)
            ui.waitFor("Guardando cambios…")
            ui.onMain { check(taps == 0) }

            ui.onMain { second = true }
            ui.onMain { first = false }
            ui.waitFor("Actualizando foto…")
            ui.waitUntilMissing("Guardando cambios…")

            ui.onMain { destinationActive = false }
            ui.waitUntilMissing("Actualizando foto…")
            ui.tap(buttonBounds)
            ui.waitFor("Acción 1")

            ui.onMain { destinationActive = true }
            ui.waitFor("Actualizando foto…")
            ui.onMain { second = false }
            ui.waitUntilMissing("Actualizando foto…")
            ui.waitFor("Acción 1")
        }
    }
}
