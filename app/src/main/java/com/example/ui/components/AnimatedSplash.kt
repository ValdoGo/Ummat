package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

private val Night = Color(0xFF07140F)
private val Gold = Color(0xFFD9B35B)
private val Mint = Color(0xFF3CC48F)
private val Mosque = Color(0xFF153427)
private val Ivory = Color(0xFFEEF5EF)

const val SPLASH_DURATION_MS = 2600

/** Ecrã de abertura animado; um toque salta-o. */
@Composable
fun AnimatedSplash(onFinished: () -> Unit) {
    val time = remember { Animatable(0f) }
    val visibility = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        time.animateTo(SPLASH_DURATION_MS.toFloat(), tween(SPLASH_DURATION_MS, easing = LinearEasing))
        visibility.animateTo(0f, tween(300))
        onFinished()
    }
    SplashFrame(
        timeMs = time.value,
        modifier = Modifier
            .alpha(visibility.value)
            .clickable(remember { MutableInteractionSource() }, indication = null) { onFinished() }
    )
}

/** Progresso suave (0 a 1) de um elemento entre [start] e [end] milissegundos. */
private fun phase(timeMs: Float, start: Int, end: Int) =
    FastOutSlowInEasing.transform(((timeMs - start) / (end - start)).coerceIn(0f, 1f))

/** Estrelas: x e y relativos ao ecrã, raio em dp. */
private val STARS = listOf(
    Triple(0.13f, 0.10f, 2f), Triple(0.33f, 0.18f, 1.5f), Triple(0.82f, 0.085f, 2.5f), Triple(0.89f, 0.23f, 1.5f),
    Triple(0.09f, 0.29f, 1.5f), Triple(0.63f, 0.15f, 1.5f), Triple(0.23f, 0.06f, 1f), Triple(0.74f, 0.28f, 1f),
    Triple(0.47f, 0.055f, 1.5f), Triple(0.07f, 0.52f, 1f), Triple(0.93f, 0.48f, 1.5f)
)

@Composable
fun SplashFrame(timeMs: Float, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().background(Night).testTag("animated_splash")) {
        val height = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            drawSky(timeMs)
            drawMosque(phase(timeMs, 0, 1100))
            drawStarLogo(
                Offset(size.width / 2, size.height * 0.36f),
                grow = phase(timeMs, 100, 1100),
                moon = phase(timeMs, 800, 1500)
            )
        }
        val arabic = phase(timeMs, 1200, 1800)
        val name = phase(timeMs, 1450, 2050)
        Column(
            Modifier.fillMaxWidth().offset(y = height * 0.50f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.offset(y = 16.dp * (1 - arabic)).alpha(arabic)) {
                Text("أُمَّة", fontSize = 40.sp, color = Gold)
            }
            Box(Modifier.offset(y = 16.dp * (1 - name)).alpha(name)) {
                Text("Ummah", fontSize = 52.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Ivory)
            }
        }
    }
}

private fun DrawScope.drawSky(timeMs: Float) {
    STARS.forEachIndexed { index, (x, y, radius) ->
        val twinkle = 0.65f + 0.35f * sin((timeMs / 900f * 2 * PI + index * 1.7).toFloat())
        drawCircle(
            Gold.copy(alpha = twinkle * phase(timeMs, index * 70, index * 70 + 500)),
            radius.dp.toPx(), Offset(size.width * x, size.height * y)
        )
    }
}

/** A estrela de oito pontas roda até ao lugar e a lua nasce no centro. */
private fun DrawScope.drawStarLogo(center: Offset, grow: Float, moon: Float) {
    if (grow <= 0f) return
    val unit = 0.667f.dp.toPx() * (0.4f + 0.6f * grow)
    val half = 96 * unit
    val gold = Gold.copy(alpha = grow)
    rotate(-135f * (1 - grow), center) {
        val topLeft = Offset(center.x - half, center.y - half)
        val square = Size(half * 2, half * 2)
        drawRoundRect(gold, topLeft, square, CornerRadius(10 * unit))
        rotate(45f, center) { drawRoundRect(gold, topLeft, square, CornerRadius(10 * unit)) }
    }
    drawCircle(Night, 84 * unit, center)

    fun circle(x: Float, y: Float, r: Float) = Path().apply {
        val c = Offset(center.x + x * unit, center.y + y * unit)
        addOval(Rect(c.x - r * unit, c.y - r * unit, c.x + r * unit, c.y + r * unit))
    }
    // A sombra desliza para o lado e revela o crescente
    val crescent = Path.combine(
        PathOperation.Difference,
        circle(-6f, 2f, 54f),
        circle(-6f + 24f * moon, 2f - 15f * moon, 46f)
    )
    drawPath(crescent, Mint.copy(alpha = moon))
}

/** Silhueta da mesquita, desenhada numa largura de 390 e ancorada em baixo. */
private fun DrawScope.drawMosque(rise: Float) {
    val s = size.width / 390f
    val path = Path().apply {
        fun x(v: Float) = v * s
        fun y(v: Float) = size.height - (844f - v) * s
        moveTo(x(0f), y(844f)); lineTo(x(0f), y(752f)); lineTo(x(70f), y(752f)); lineTo(x(70f), y(726f))
        cubicTo(x(70f), y(700f), x(100f), y(690f), x(112f), y(674f))
        cubicTo(x(124f), y(690f), x(154f), y(700f), x(154f), y(726f))
        lineTo(x(154f), y(752f)); lineTo(x(186f), y(752f)); lineTo(x(186f), y(640f)); lineTo(x(194f), y(622f))
        lineTo(x(202f), y(640f)); lineTo(x(202f), y(752f)); lineTo(x(236f), y(752f)); lineTo(x(236f), y(718f))
        cubicTo(x(236f), y(692f), x(272f), y(678f), x(288f), y(660f))
        cubicTo(x(304f), y(678f), x(340f), y(692f), x(340f), y(718f))
        lineTo(x(340f), y(752f)); lineTo(x(390f), y(752f)); lineTo(x(390f), y(844f)); close()
    }
    translate(top = 240f * s * (1 - rise)) { drawPath(path, Mosque) }
}
