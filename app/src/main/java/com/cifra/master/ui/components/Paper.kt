package com.cifra.master.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.SmallCaps
import kotlin.random.Random

/** Fundo de papel: leve vinheta e granulação, como uma página de livro antigo. */
fun Modifier.paperBackground(paper: Color, edge: Color, grain: Boolean = true): Modifier = this.drawBehind {
    drawRect(paper)
    drawRect(
        Brush.radialGradient(
            colors = listOf(Color.Transparent, edge.copy(alpha = 0.55f)),
            center = Offset(size.width / 2, size.height * 0.4f),
            radius = maxOf(size.width, size.height) * 0.85f,
        ),
    )
    if (grain) {
        val rnd = Random(42)
        val count = (size.width * size.height / 900f).toInt().coerceAtMost(4000)
        repeat(count) {
            drawCircle(
                color = edge.copy(alpha = rnd.nextFloat() * 0.18f),
                radius = rnd.nextFloat() * 1.3f + 0.3f,
                center = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height),
            )
        }
    }
}

@Composable
fun Modifier.appPaper(): Modifier {
    val b = CifraTheme.brand
    return this.paperBackground(b.paper, b.paperEdge, grain = !b.isDark)
}

/** Cartão no estilo "folha de caderno": papel claro, borda dourada fina. */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    highlight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val b = CifraTheme.brand
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .border(if (highlight) 1.5.dp else 0.8.dp, b.gold.copy(alpha = if (highlight) 0.9f else 0.45f), shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** Título de seção em versalete com filete dourado, como em livros de teoria. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    val b = CifraTheme.brand
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = SmallCaps, color = b.section)
        Spacer(Modifier.width(10.dp))
        Canvas(Modifier.weight(1f).height(8.dp)) {
            drawLine(b.gold.copy(alpha = 0.6f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 1.2f)
            drawCircle(b.gold, radius = 2.4f, center = Offset(size.width, size.height / 2))
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** Ornamento central (losango e filetes). */
@Composable
fun OrnamentDivider(modifier: Modifier = Modifier, width: Dp = 160.dp) {
    val gold = CifraTheme.brand.gold
    Canvas(modifier.width(width).height(12.dp)) {
        val cy = size.height / 2
        val cx = size.width / 2
        drawLine(gold.copy(alpha = 0.7f), Offset(0f, cy), Offset(cx - 10f, cy), strokeWidth = 1.2f)
        drawLine(gold.copy(alpha = 0.7f), Offset(cx + 10f, cy), Offset(size.width, cy), strokeWidth = 1.2f)
        val p = Path().apply { moveTo(cx, cy - 5f); lineTo(cx + 6f, cy); lineTo(cx, cy + 5f); lineTo(cx - 6f, cy); close() }
        drawPath(p, gold)
        drawCircle(gold, 1.8f, Offset(cx - 16f, cy))
        drawCircle(gold, 1.8f, Offset(cx + 16f, cy))
    }
}

/** Selo circular com texto (ex.: grau "IV", tom "G"). */
@Composable
fun Seal(text: String, color: Color, modifier: Modifier = Modifier, size: Dp = 40.dp, filled: Boolean = true) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(if (filled) color else Color.Transparent)
            .border(1.2.dp, color, RoundedCornerShape(50)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
            color = if (filled) Color.White else color,
        )
    }
}

/** Logotipo: diagrama estilizado + nome em serifa. */
@Composable
fun CifraMasterLogo(modifier: Modifier = Modifier, size: Dp = 44.dp, color: Color = CifraTheme.brand.gold) {
    val dot = MaterialTheme.colorScheme.surface
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val left = w * 0.2f
        val right = w * 0.8f
        val top = h * 0.2f
        val bottom = h * 0.82f
        drawRoundRect(color, Offset(left - w * 0.03f, top - h * 0.05f), androidx.compose.ui.geometry.Size(right - left + w * 0.06f, h * 0.05f))
        for (i in 0 until 6) {
            val x = left + (right - left) * i / 5f
            drawLine(color, Offset(x, top), Offset(x, bottom), strokeWidth = w * 0.022f)
        }
        for (j in 1..3) {
            val y = top + (bottom - top) * j / 3.2f
            drawLine(color.copy(alpha = 0.8f), Offset(left, y), Offset(right, y), strokeWidth = w * 0.02f)
        }
        val r = w * 0.065f
        listOf(0 to 2.5f, 1 to 1.55f, 5 to 0.6f).forEach { (s, f) ->
            val c = Offset(left + (right - left) * s / 5f, top + (bottom - top) * f / 3.2f)
            drawCircle(dot, r, c)
            drawCircle(color, r, c, style = Stroke(w * 0.02f))
        }
    }
}

@Composable
fun rememberSeededFloat(seed: Int): Float = remember(seed) { Random(seed).nextFloat() }

/** Rótulo pequeno com fundo suave. */
@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(0.8.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
fun VerticalSpace(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CifraMasterLogo(size = 64.dp)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        action?.invoke()
    }
}
