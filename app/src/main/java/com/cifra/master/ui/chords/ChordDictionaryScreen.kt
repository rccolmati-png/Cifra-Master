package com.cifra.master.ui.chords

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.data.ChordNotation
import com.cifra.master.music.Chord
import com.cifra.master.music.ChordCategory
import com.cifra.master.music.ChordQualities
import com.cifra.master.music.ChordSearch
import com.cifra.master.music.NoteName
import com.cifra.master.music.Tuning
import com.cifra.master.music.Voicing
import com.cifra.master.music.VoicingGenerator
import com.cifra.master.ui.components.ChordDiagram
import com.cifra.master.ui.components.SectionTitle
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.components.display
import com.cifra.master.ui.nav.Routes
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.SheetMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ROOT_LABELS = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")

@Composable
fun ChordDictionaryScreen(nav: NavHostController, initialQuery: String) {
    val c = appContainer()
    val settings by c.settings.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var root by rememberSaveable { mutableStateOf("C") }
    val focus = remember { FocusRequester() }
    val suggestions = remember(query) { ChordSearch.suggest(query) }
    val b = CifraTheme.brand

    LaunchedEffect(Unit) { if (initialQuery.isEmpty()) runCatching { focus.requestFocus() } }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            Text("Dicionário de Acordes", style = MaterialTheme.typography.headlineMedium)
            Text("Digite a cifra, como G, Bm7, F#m7(b5), Gmaj7 ou Sol7", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                singleLine = true,
                placeholder = { Text("Pesquisar acorde") },
                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = b.gold) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Limpar") } },
                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = SheetMono),
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onSearch = { suggestions.firstOrNull()?.let { nav.navigate(Routes.chord(it.canonicalSymbol)) } }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = b.gold.copy(alpha = 0.6f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )
            Spacer(Modifier.height(8.dp))
        }
        if (query.isNotBlank()) {
            if (suggestions.isEmpty()) {
                Text(
                    "Nenhum acorde encontrado para \"$query\". Comece pela nota (C, D, E, F, G, A, B) seguida do tipo, como m, 7, 7M, sus4.",
                    Modifier.padding(24.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(suggestions, key = { it.canonicalSymbol }) { chord ->
                    SuggestionRow(chord, settings.notation, settings.tuning) { nav.navigate(Routes.chord(chord.canonicalSymbol)) }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                items(ROOT_LABELS) { r ->
                    val sel = r == root
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(50))
                            .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                            .border(1.dp, b.gold.copy(alpha = if (sel) 1f else 0.5f), RoundedCornerShape(50))
                            .clickable { root = r },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(r, style = MaterialTheme.typography.titleMedium, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            val rootNote = NoteName.parse(root)!!
            val grouped = remember(root) { ChordQualities.ALL.groupBy { it.category }.toSortedMap(compareBy { it.ordinal }) }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally),
            ) {
                grouped.forEach { (cat: ChordCategory, quals) ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "h${cat.name}") { SectionTitle(cat.ptName) }
                    items(quals, key = { "${root}${it.id}" }) { q ->
                        val chord = Chord(rootNote, q)
                        ChordTile(chord, settings.notation, settings.tuning, settings.leftHanded) { nav.navigate(Routes.chord(chord.canonicalSymbol)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberEasiest(chord: Chord, tuning: Tuning): Voicing? {
    val v by produceState<Voicing?>(null, chord.soundKey, tuning.id) {
        value = withContext(Dispatchers.Default) { VoicingGenerator.easiest(chord, tuning) }
    }
    return v
}

@Composable
private fun SuggestionRow(chord: Chord, notation: ChordNotation, tuning: Tuning, onClick: () -> Unit) {
    val b = CifraTheme.brand
    val v = rememberEasiest(chord, tuning)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(chord.display(notation), fontFamily = SheetMono, style = MaterialTheme.typography.headlineSmall, color = b.chord)
            Text(chord.ptName.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(chord.notes.joinToString("  ") { it.symbol }, style = MaterialTheme.typography.labelMedium, color = b.section)
        }
        Box(Modifier.width(58.dp)) {
            if (v != null) ChordDiagram(v, tuning, compact = true, showNoteNames = false)
        }
    }
}

@Composable
private fun ChordTile(chord: Chord, notation: ChordNotation, tuning: Tuning, leftHanded: Boolean, onClick: () -> Unit) {
    val b = CifraTheme.brand
    val v = rememberEasiest(chord, tuning)
    Column(
        Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
            .border(0.8.dp, b.gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(chord.display(notation), fontFamily = SheetMono, style = MaterialTheme.typography.titleLarge, color = b.chord, maxLines = 1)
        Text(chord.quality.ptName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.width(96.dp).padding(top = 4.dp), contentAlignment = Alignment.Center) {
            if (v != null) ChordDiagram(v, tuning, compact = true, showNoteNames = false, leftHanded = leftHanded)
            else Box(Modifier.size(96.dp, 110.dp))
        }
    }
}
