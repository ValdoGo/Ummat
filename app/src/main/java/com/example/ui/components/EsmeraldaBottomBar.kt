package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.NavTab
import com.example.util.AppLanguage
import com.example.util.AppStrings

data class BottomNavItem(
    val tab: NavTab,
    val icon: ImageVector,
    val label: String,
    val testTag: String
)

@Composable
fun EsmeraldaBottomBar(
    selectedTab: NavTab,
    language: AppLanguage,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val home = when (language) {
        AppLanguage.ENGLISH -> "Home"
        AppLanguage.FRENCH -> "Accueil"
        AppLanguage.SPANISH -> "Inicio"
        AppLanguage.ARABIC -> "الرئيسية"
        else -> "Início"
    }
    val items = listOf(
        BottomNavItem(NavTab.PRAYER, Icons.Default.Home, home, "nav_tab_prayer"),
        BottomNavItem(NavTab.QURAN, Icons.AutoMirrored.Filled.MenuBook, AppStrings.tabQuran(language), "nav_tab_quran"),
        BottomNavItem(NavTab.TASBIH, Icons.Default.Fingerprint, AppStrings.tabTasbih(language), "nav_tab_tasbih"),
        BottomNavItem(NavTab.CALENDAR, Icons.Default.CalendarMonth, AppStrings.tabCalendar(language), "nav_tab_calendar"),
        BottomNavItem(NavTab.SETTINGS, Icons.Default.Settings, AppStrings.tabSettings(language), "nav_tab_settings")
    )

    val selectedIndex = items.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val surface = MaterialTheme.colorScheme.surface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 300),
        label = "nav_index"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
    ) {
        val barTop = 28.dp
        val circleSize = 58.dp
        val sidePadding = 26.dp // deixa o recorte caber nas pontas
        val itemWidth = (maxWidth - sidePadding * 2) / items.size

        // Barra com um recorte suave por baixo do ícone ativo
        Canvas(Modifier.matchParentSize()) {
            val top = barTop.toPx()
            val corner = 18.dp.toPx()
            val cx = sidePadding.toPx() + itemWidth.toPx() * (animatedIndex + 0.5f)
            val dip = top + 38.dp.toPx()
            val path = Path().apply {
                moveTo(0f, top + corner)
                quadraticTo(0f, top, corner, top)
                lineTo(cx - 46.dp.toPx(), top)
                cubicTo(cx - 28.dp.toPx(), top, cx - 32.dp.toPx(), dip, cx, dip)
                cubicTo(cx + 32.dp.toPx(), dip, cx + 28.dp.toPx(), top, cx + 46.dp.toPx(), top)
                lineTo(size.width - corner, top)
                quadraticTo(size.width, top, size.width, top + corner)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, color = surface)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = sidePadding)
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelected(item.tab) }
                        )
                        .testTag(item.testTag)
                        .padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (!isSelected) {
                        Icon(item.icon, item.label, tint = onSurfaceVariant, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Text(
                        text = item.label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) primary else onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // Círculo saliente do separador ativo
        Box(
            modifier = Modifier
                .offset(x = sidePadding + itemWidth * animatedIndex + (itemWidth - circleSize) / 2)
                .size(circleSize)
                .shadow(8.dp, CircleShape)
                .background(surface, CircleShape)
                .padding(6.dp)
                .background(primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(items[selectedIndex].icon, items[selectedIndex].label, tint = onPrimary, modifier = Modifier.size(24.dp))
        }
    }
    // Espaço dos botões/gestos de navegação do Android
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .background(surface)
            .windowInsetsBottomHeight(WindowInsets.navigationBars)
    )
    }
}
