package com.cifra.master.ui.songs

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.components.appViewModel
import com.cifra.master.ui.theme.Palette
import kotlinx.coroutines.launch

/**
 * Modo palco: fundo escuro, letras grandes, cifras destacadas em dourado, tela sempre ativa,
 * rolagem automática com velocidade ajustável e transposição rápida.
 */
@Composable
fun StageModeScreen(nav: NavHostController, songId: Long) {
    val c = appContainer()
    val vm = appViewModel(key = "song$songId") { SongViewModel(it, songId) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings by c.settings.state.collectAsStateWithLifecycle()
    val view = LocalView.current
    val activity = LocalContext.current as? Activity
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var playing by remember { mutableStateOf(false) }
    var controls by remember { mutableStateOf(true) }
    var fontSize by remember { mutableIntStateOf(settings.stageFontSize) }
    var speed by remember { mutableFloatStateOf(ui?.song?.scrollSpeed ?: 1f) }
    var tapped by remember { mutableStateOf<com.cifra.master.music.Chord?>(null) }

    // Tela sempre ligada + modo imersivo
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            view.keepScreenOn = false
            controller?.show(WindowInsetsCompat.Type.systemBars())
            vm.setScrollSpeed(speed)
            c.settings.update { it.copy(stageFontSize = fontSize) }
        }
    }

    // Rolagem automática suave por quadro
    LaunchedEffect(playing, speed) {
        if (!playing) return@LaunchedEffect
        var last = 0L
        while (playing) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = (now - last) / 1_000_000_000f
                    val px = 28f * speed * dt * view.resources.displayMetrics.density
                    scope.launch { scroll.scrollBy(px) }
                }
                last = now
            }
            if (scroll.value >= scroll.maxValue && scroll.maxValue > 0) playing = false
        }
    }

    val gold = Palette.GoldBright
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0F1310))
            .pointerInput(Unit) { detectTapGestures(onTap = { controls = !controls }) },
    ) {
        val u = ui
        if (u != null) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 28.dp)) {
                Text(u.song.title, style = MaterialTheme.typography.headlineMedium, color = Palette.NightText)
                val info = buildString {
                    append("Tom ${u.soundingKey.symbol}")
                    if (u.capoActive) append("  ·  Capo ${u.plan.capo}ª casa  ·  formas de ${u.shapeKey.symbol}")
                }
                Text(info, style = MaterialTheme.typography.titleSmall, color = gold)
                Spacer(Modifier.height(16.dp))
                Box(Modifier.horizontalScroll(rememberScrollState())) {
                    SheetView(
                        u.lines,
                        SheetColors(Palette.NightText, gold, Color(0xFFD08A5A), Palette.NightTextSoft, Color(0xFFE08A7A)),
                        fontSize.sp,
                        onChordTap = { tapped = it },
                    )
                }
                Spacer(Modifier.height(400.dp))
            }
        }
        AnimatedVisibility(controls, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
            Column(
                Modifier.fillMaxWidth().background(Color(0xE6141A16)).padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Velocidade", color = Palette.NightTextSoft, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = speed, onValueChange = { speed = it }, valueRange = 0.2f..4f,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        colors = SliderDefaults.colors(thumbColor = gold, activeTrackColor = gold),
                    )
                    Text("%.1fx".format(speed), color = gold, style = MaterialTheme.typography.labelLarge)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Outlined.Close, "Sair do modo palco", tint = Palette.NightText) }
                    IconButton(onClick = { scope.launch { scroll.animateScrollTo(0) } }) { Icon(Icons.Outlined.VerticalAlignTop, "Voltar ao início", tint = Palette.NightText) }
                    IconButton(onClick = { fontSize = (fontSize - 2).coerceAtLeast(14) }) { Icon(Icons.Outlined.TextDecrease, "Diminuir letra", tint = Palette.NightText) }
                    FilledIconButton(onClick = { playing = !playing }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = gold, contentColor = Color.Black)) {
                        Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (playing) "Pausar rolagem" else "Rolagem automática")
                    }
                    IconButton(onClick = { fontSize = (fontSize + 2).coerceAtMost(48) }) { Icon(Icons.Outlined.TextIncrease, "Aumentar letra", tint = Palette.NightText) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.shift(-1) }) { Icon(Icons.Outlined.Remove, "Meio tom abaixo", tint = Palette.NightText) }
                        Text(ui?.soundingKey?.symbol ?: "", color = gold, style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { vm.shift(1) }) { Icon(Icons.Outlined.Add, "Meio tom acima", tint = Palette.NightText) }
                    }
                }
            }
        }
    }
    tapped?.let { ch -> ChordPeekSheet(ch, onDismiss = { tapped = null }, onOpen = { tapped = null }) }
}
