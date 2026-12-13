package dev.ptc.james

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

/**
 * Compose-UI-Test für den Hauptbildschirm.
 * Läuft auf einem Emulator/Gerät (androidTest), nicht als reiner JVM-Test.
 */
class MainScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun hauptbildschirm_zeigt_titel_und_ordnerwahl() {
        composeRule.onNodeWithText("James").assertIsDisplayed()
        composeRule.onNodeWithText("Ordner wählen").assertIsDisplayed()
    }
}
