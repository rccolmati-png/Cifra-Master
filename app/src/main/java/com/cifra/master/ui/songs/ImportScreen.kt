package com.cifra.master.ui.songs

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import com.cifra.master.importer.ImportException
import com.cifra.master.importer.ImportResult
import com.cifra.master.importer.ImportStage
import com.cifra.master.music.Key
import com.cifra.master.music.KeyDetector
import com.cifra.master.music.SheetParser
import com.cifra.master.ui.components.PaperCard
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.nav.Routes
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.SheetMono
import kotlinx.coroutines.launch
import java.io.File

private sealed interface ImportState {
    data object Choose : ImportState
    data class Paste(val text: String = "") : ImportState
    data class Working(val stage: ImportStage) : ImportState
    data class Review(val result: ImportResult) : ImportState
    data class Failed(val message: String) : ImportState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(nav: NavHostController, mode: String) {
    val c = appContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<ImportState>(if (mode == "paste") ImportState.Paste() else ImportState.Choose) }

    fun run(uri: Uri) {
        scope.launch {
            state = ImportState.Working(ImportStage.READING)
            state = try {
                ImportState.Review(c.importer.import(uri) { st -> state = ImportState.Working(st) })
            } catch (e: ImportException) {
                ImportState.Failed(e.message ?: "Falha na importação.")
            } catch (e: OutOfMemoryError) {
                ImportState.Failed("O arquivo é grande demais para ser processado neste aparelho.")
            } catch (e: Exception) {
                ImportState.Failed("Não foi possível importar: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    // Arquivos recebidos de outros apps
    LaunchedEffect(Unit) {
        c.pendingImport.value?.let { c.pendingImport.value = null; run(it) }
        c.pendingText.value?.let { txt -> c.pendingText.value = null; state = ImportState.Paste(txt) }
    }

    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(::run) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(::run) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) photoUri?.let(::run) }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopAppBar(
            title = { Text("Importar música") },
            navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f)),
        )
        AnimatedContent(targetState = state, label = "import", contentKey = { it::class }) { st ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 720.dp)) {
                    when (st) {
                        ImportState.Choose -> {
                            Text("De onde vem a cifra?", style = MaterialTheme.typography.headlineSmall)
                            Text("PDF, JPG, JPEG e PNG são lidos no próprio aparelho, com reconhecimento de texto offline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(16.dp))
                            SourceCard(Icons.Outlined.PictureAsPdf, "Arquivo PDF", "Cifras digitais ou escaneadas") { pickPdf.launch(arrayOf("application/pdf")) }
                            SourceCard(Icons.Outlined.Image, "Imagem da galeria", "Fotos, capturas de tela (JPG, JPEG, PNG)") { pickImage.launch(arrayOf("image/jpeg", "image/png", "image/*")) }
                            SourceCard(Icons.Outlined.PhotoCamera, "Fotografar cifra impressa", "Use boa iluminação e mantenha a folha reta") {
                                val f = File(context.cacheDir, "camera").apply { mkdirs() }.let { File(it, "foto-${System.currentTimeMillis()}.jpg") }
                                val uri = FileProvider.getUriForFile(context, context.packageName + ".files", f)
                                photoUri = uri
                                takePhoto.launch(uri)
                            }
                            SourceCard(Icons.Outlined.ContentPaste, "Colar ou digitar cifra", "Texto com acordes sobre a letra ou no formato [G]letra") { state = ImportState.Paste() }
                        }
                        is ImportState.Paste -> {
                            var text by remember { mutableStateOf(st.text) }
                            Text("Cole a cifra", style = MaterialTheme.typography.headlineSmall)
                            Text("Mantenha os acordes na linha de cima, alinhados sobre a letra. Linhas como \"Tom: D\" e o título são reconhecidos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = text, onValueChange = { text = it },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp),
                                textStyle = TextStyle(fontFamily = SheetMono, fontSize = 14.sp),
                                placeholder = { Text("Minha música\n\nTom: G\n\nG          D\nHoje eu quero cantar…", fontFamily = SheetMono) },
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = {
                                state = try { ImportState.Review(c.importer.importPlainText(text)) } catch (e: ImportException) { ImportState.Failed(e.message ?: "Texto inválido.") }
                            }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Continuar") }
                        }
                        is ImportState.Working -> {
                            Spacer(Modifier.height(80.dp))
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = CifraTheme.brand.gold) }
                            Spacer(Modifier.height(20.dp))
                            Text(st.stage.label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            Text("Tudo acontece no seu aparelho.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        is ImportState.Failed -> {
                            Spacer(Modifier.height(40.dp))
                            Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.CenterHorizontally))
                            Spacer(Modifier.height(12.dp))
                            Text(st.message, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { state = ImportState.Choose }, modifier = Modifier.fillMaxWidth()) { Text("Tentar outro arquivo") }
                            OutlinedButton(onClick = { state = ImportState.Paste() }, modifier = Modifier.fillMaxWidth()) { Text("Digitar a cifra manualmente") }
                        }
                        is ImportState.Review -> ReviewPane(st.result) { title, artist, key ->
                            scope.launch {
                                val r = st.result
                                val id = c.songs.createFromText(
                                    title, artist, r.text, key, r.sourceType,
                                    r.pagePaths.joinToString("\n").ifBlank { null }, r.overlayJson, r.capo ?: 0,
                                )
                                nav.navigate(Routes.song(id)) { popUpTo(Routes.SONGS) }
                            }
                        }
                    }
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun SourceCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    PaperCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = CifraTheme.brand.gold, modifier = Modifier.padding(end = 14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ReviewPane(r: ImportResult, onSave: (String, String, Key?) -> Unit) {
    val b = CifraTheme.brand
    var title by remember { mutableStateOf(r.title) }
    var artist by remember { mutableStateOf(r.artist) }
    val detected = remember(r) { r.key ?: KeyDetector.detect(SheetParser.chordsOf(r.text))?.key }
    val lines = remember(r) { SheetParser.parse(r.text, lenient = true) }
    Text("Confira o reconhecimento", style = MaterialTheme.typography.headlineSmall)
    Text("Método: ${r.method}. Você poderá corrigir cifras, letra e alinhamento na tela da música.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(artist, { artist = it }, label = { Text("Artista (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Tom ${if (r.key != null) "indicado" else "detectado"}: ", style = MaterialTheme.typography.bodyMedium)
        Text(detected?.symbol ?: "—", style = MaterialTheme.typography.titleMedium, color = b.chord)
        Spacer(Modifier.width(12.dp))
        Text("${lines.sumOf { it.chords.size }} cifras · ${lines.count { it.kind == com.cifra.master.music.LineKind.LYRICS }} linhas de letra", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    r.warnings.forEach { w ->
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.WarningAmber, null, tint = b.copper)
            Spacer(Modifier.width(8.dp))
            Text(w, style = MaterialTheme.typography.bodySmall)
        }
    }
    Spacer(Modifier.height(10.dp))
    PaperCard(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
        Box(Modifier.horizontalScroll(rememberScrollState()).verticalScroll(rememberScrollState())) {
            SheetView(lines, SheetColors(MaterialTheme.colorScheme.onSurface, b.chord, b.section, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.error), 13.sp)
        }
    }
    Spacer(Modifier.height(14.dp))
    Button(onClick = { onSave(title, artist, r.key) }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Salvar e abrir") }
}
