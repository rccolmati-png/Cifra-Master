package com.cifra.master.ui.songs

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.ui.components.EmptyState
import com.cifra.master.ui.components.PaperCard
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.nav.Routes
import com.cifra.master.ui.theme.CifraTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun SongLibraryScreen(nav: NavHostController) {
    val c = appContainer()
    val songs by c.songs.all.collectAsStateWithLifecycle(initialValue = emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    var onlyFav by rememberSaveable { mutableStateOf(false) }
    val b = CifraTheme.brand
    val filtered = songs.filter { s ->
        (!onlyFav || s.favorite) && (query.isBlank() || s.title.contains(query, true) || s.artist.contains(query, true))
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(12.dp))
                Text("Transpositor e Biblioteca", style = MaterialTheme.typography.headlineMedium)
                Text("Importe uma cifra, mude o tom e leve para o palco.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                if (songs.isNotEmpty()) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), placeholder = { Text("Buscar por título ou artista") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = b.gold) }, shape = RoundedCornerShape(24.dp),
                    )
                    Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !onlyFav, onClick = { onlyFav = false }, label = { Text("Todas (${songs.size})") })
                        FilterChip(selected = onlyFav, onClick = { onlyFav = true }, label = { Text("Favoritas") }, leadingIcon = { Icon(Icons.Filled.Favorite, null, Modifier.size(16.dp)) })
                    }
                }
            }
            if (songs.isEmpty()) {
                EmptyState(
                    "Sua biblioteca está vazia",
                    "Importe um PDF, uma foto de cifra impressa, uma captura de tela ou cole o texto da cifra. Tudo é processado no próprio celular, sem internet.",
                    Modifier.padding(top = 40.dp),
                )
            } else {
                LazyColumn(
                    Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { s ->
                        PaperCard(Modifier.fillMaxWidth(), onClick = { nav.navigate(Routes.song(s.id)) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    when (s.sourceType) { "pdf" -> Icons.Outlined.PictureAsPdf; "image" -> Icons.Outlined.Image; else -> Icons.Outlined.MusicNote },
                                    null, tint = b.gold,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sub = listOfNotNull(s.artist.ifBlank { null }, s.originalKey?.let { "Tom $it" }, if (s.capoEnabled && s.capo > 0) "Capo ${s.capo}" else null)
                                    Text(sub.joinToString(" · ").ifBlank { "Sem informações" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Editada em " + DateFormat.getDateInstance(DateFormat.SHORT).format(Date(s.updatedAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (s.favorite) Icon(Icons.Filled.Favorite, null, tint = b.copper, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { nav.navigate(Routes.import()) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Outlined.Add, null) },
            text = { Text("Importar música") },
        )
    }
}
