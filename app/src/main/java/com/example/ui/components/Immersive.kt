package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Falso enquanto o ecrã está a desaparecer na troca de aba. */
val LocalScreenActive = compositionLocalOf { true }

/** Cores que um ecrã inteiro (leitor MP3, páginas PDF) estende até à barra de estado e ao menu. */
object Immersive {
    data class Colors(val top: Color, val bottom: Color, val darkIcons: Boolean)

    var colors by mutableStateOf<Colors?>(null)
        private set

    @Composable
    fun Apply(top: Color, bottom: Color, darkIcons: Boolean) {
        // Um ecrã que está a sair deixa logo de pintar as barras do telefone.
        val active = LocalScreenActive.current
        DisposableEffect(top, bottom, darkIcons, active) {
            if (!active) return@DisposableEffect onDispose {}
            val mine = Colors(top, bottom, darkIcons)
            colors = mine
            onDispose { if (colors === mine) colors = null }
        }
    }
}

/** O único controlo no topo dos ecrãs de leitura. */
@Composable
fun BackCircle(tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.10f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = tint)
    }
}
