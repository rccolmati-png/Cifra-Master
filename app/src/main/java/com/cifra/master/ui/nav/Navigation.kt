package com.cifra.master.ui.nav

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cifra.master.AppContainer
import com.cifra.master.ui.chords.ChordDetailScreen
import com.cifra.master.ui.chords.ChordDictionaryScreen
import com.cifra.master.ui.components.appPaper
import com.cifra.master.ui.fields.HarmonicFieldScreen
import com.cifra.master.ui.home.HomeScreen
import com.cifra.master.ui.songs.ExportScreen
import com.cifra.master.ui.songs.ImportScreen
import com.cifra.master.ui.songs.SongLibraryScreen
import com.cifra.master.ui.songs.SongScreen
import com.cifra.master.ui.songs.StageModeScreen
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.tools.MetronomeScreen
import com.cifra.master.ui.tools.SettingsScreen
import com.cifra.master.ui.tools.TheoryScreen
import com.cifra.master.ui.tools.TheoryTopicScreen
import com.cifra.master.ui.tools.ToolsScreen
import com.cifra.master.ui.tools.TunerScreen

object Routes {
    const val HOME = "home"
    const val CHORDS = "chords?q={q}"
    const val CHORD = "chord/{symbol}"
    const val SONGS = "songs"
    const val SONG = "song/{id}"
    const val EXPORT = "song/{id}/export"
    const val STAGE = "song/{id}/stage"
    const val IMPORT = "import?mode={mode}"
    const val FIELDS = "fields"
    const val TOOLS = "tools"
    const val TUNER = "tuner"
    const val METRONOME = "metronome"
    const val THEORY = "theory"
    const val THEORY_TOPIC = "theory/{topic}"
    const val SETTINGS = "settings"

    fun chords(query: String = "") = "chords?q=${Uri.encode(query)}"
    fun chord(symbol: String) = "chord/${Uri.encode(symbol)}"
    fun song(id: Long) = "song/$id"
    fun export(id: Long) = "song/$id/export"
    fun stage(id: Long) = "song/$id/stage"
    fun import(mode: String = "") = "import?mode=$mode"
    fun theory(topic: String) = "theory/$topic"
}

private data class Tab(val route: String, val baseRoute: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "home", "Início", Icons.Outlined.Home),
    Tab(Routes.chords(), "chords", "Acordes", Icons.Outlined.GridView),
    Tab(Routes.SONGS, "songs", "Músicas", Icons.Outlined.LibraryMusic),
    Tab(Routes.FIELDS, "fields", "Campos", Icons.Outlined.Layers),
    Tab(Routes.TOOLS, "tools", "Ferramentas", Icons.Outlined.Build),
)

/** Telas sem barra inferior (modo palco, exportação, importação). */
private val fullScreenPrefixes = listOf("song/{id}/stage", "song/{id}/export", "import")

@Composable
fun CifraMasterRoot(container: AppContainer) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: ""
    val pendingUri by container.pendingImport.collectAsStateWithLifecycle()
    val pendingText by container.pendingText.collectAsStateWithLifecycle()

    LaunchedEffect(pendingUri, pendingText) {
        if (pendingUri != null || pendingText != null) nav.navigate(Routes.import("shared"))
    }

    val showBar = fullScreenPrefixes.none { route.startsWith(it) }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { if (showBar) BottomBar(nav, route) },
    ) { padding ->
        Box(Modifier.fillMaxSize().appPaper().padding(bottom = padding.calculateBottomPadding())) {
            AppNavHost(nav)
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, route: String) {
    val b = CifraTheme.brand
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            val selected = route.startsWith(tab.baseRoute) ||
                (tab.baseRoute == "chords" && route.startsWith("chord/")) ||
                (tab.baseRoute == "songs" && route.startsWith("song/")) ||
                (tab.baseRoute == "tools" && listOf("tuner", "metronome", "theory", "settings").any { route.startsWith(it) })
            NavigationBarItem(
                selected = selected,
                onClick = {
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = {
                    androidx.compose.foundation.text.BasicText(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant),
                        maxLines = 1,
                        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelSmall.fontSize),
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = b.gold.copy(alpha = 0.22f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}


@Composable
private fun AppNavHost(nav: NavHostController) {
    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn(tween(220)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260), initialOffset = { it / 10 }) },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(180)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(240), targetOffset = { it / 10 }) },
    ) {
        composable(Routes.HOME) { HomeScreen(nav) }
        composable(Routes.CHORDS, arguments = listOf(navArgument("q") { type = NavType.StringType; defaultValue = "" })) {
            ChordDictionaryScreen(nav, initialQuery = it.arguments?.getString("q") ?: "")
        }
        composable(Routes.CHORD, arguments = listOf(navArgument("symbol") { type = NavType.StringType })) {
            ChordDetailScreen(nav, symbol = Uri.decode(it.arguments?.getString("symbol") ?: "C"))
        }
        composable(Routes.SONGS) { SongLibraryScreen(nav) }
        composable(Routes.SONG, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
            SongScreen(nav, songId = it.arguments?.getLong("id") ?: 0L)
        }
        composable(Routes.EXPORT, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
            ExportScreen(nav, songId = it.arguments?.getLong("id") ?: 0L)
        }
        composable(Routes.STAGE, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
            StageModeScreen(nav, songId = it.arguments?.getLong("id") ?: 0L)
        }
        composable(Routes.IMPORT, arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = "" })) {
            ImportScreen(nav, mode = it.arguments?.getString("mode") ?: "")
        }
        composable(Routes.FIELDS) { HarmonicFieldScreen(nav) }
        composable(Routes.TOOLS) { ToolsScreen(nav) }
        composable(Routes.TUNER) { TunerScreen(nav) }
        composable(Routes.METRONOME) { MetronomeScreen(nav) }
        composable(Routes.THEORY) { TheoryScreen(nav) }
        composable(Routes.THEORY_TOPIC, arguments = listOf(navArgument("topic") { type = NavType.StringType })) {
            TheoryTopicScreen(nav, topicId = it.arguments?.getString("topic") ?: "")
        }
        composable(Routes.SETTINGS) { SettingsScreen(nav) }
    }
}
