package com.cadena.pataspacasa

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthNavigationTest {
    @Test
    fun registrationPreservesDraftDuringRecreationAndBackReturnsToLogin() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val ui = InstrumentedUi()
            ui.tap("Regístrate")
            ui.waitFor("Crea tu cuenta")

            ui.fillFirstField("Nombre QA")
            scenario.recreate()
            ui.waitFor("Nombre QA")

            ui.tap("Volver")
            ui.waitFor("Regístrate")
            ui.waitUntilMissing("Crea tu cuenta")
        }
    }
}
