package com.cifra.master

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cifra.master.ui.nav.CifraMasterRoot
import com.cifra.master.ui.theme.CifraMasterTheme

class MainActivity : ComponentActivity() {

    private val container get() = (application as CifraMasterApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            val settings by container.settings.state.collectAsStateWithLifecycle()
            CifraMasterTheme(mode = settings.themeMode) {
                CifraMasterRoot(container)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
                if (uri != null) container.pendingImport.value = uri
                else intent.getStringExtra(Intent.EXTRA_TEXT)?.let { container.pendingText.value = it }
            }
            Intent.ACTION_VIEW -> intent.data?.let { container.pendingImport.value = it }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            container.player.release()
            container.metronome.stop()
            container.tuner.stop()
        }
    }
}
