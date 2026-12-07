package com.cifra.master

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Abre o app real e fotografa cada aba principal.
 * As imagens ficam em app/build/outputs/roborazzi/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class ScreenshotTestBase(private val device: String) {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/${device}_$name.png")
    }

    private fun openTab(label: String) {
        compose.onAllNodesWithContentDescription(label, useUnmergedTree = true).onFirst().performClick()
    }

    @Test
    fun telasPrincipais() {
        shot("01_inicio")
        openTab("Acordes"); shot("02_acordes")
        openTab("Músicas"); shot("03_musicas")
        openTab("Campos"); shot("04_campos")
        openTab("Ferramentas"); shot("05_ferramentas")
        openTab("Acordes")
        compose.onAllNodesWithText("Cm").onFirst().performClick(); shot("06_acorde_detalhe")
    }
}

@Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
class ScreenshotPhoneSmall : ScreenshotTestBase("celular_pequeno")

@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotPhone : ScreenshotTestBase("celular")

@Config(sdk = [34], qualifiers = "w800dp-h1280dp-xhdpi")
class ScreenshotTablet : ScreenshotTestBase("tablet")

@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xxhdpi")
class ScreenshotPhoneDark : ScreenshotTestBase("celular_escuro")
