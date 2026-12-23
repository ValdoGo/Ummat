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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
    val items = listOf(
        BottomNavItem(NavTab.PRAYER, Icons.Default.Mosque, AppStrings.tabPrayer(language), "nav_tab_prayer"),
        BottomNavItem(NavTab.QURAN, Icons.AutoMirrored.Filled.MenuBook, AppStrings.tabQuran(language), "nav_tab_quran"),
        BottomNavItem(NavTab.TASBIH, Icons.Default.Fingerprint, AppStrings.tabTasbih(language), "nav_tab_tasbih"),
        BottomNavItem(NavTab.CALENDAR, Icons.Default.CalendarMonth, AppStrings.tabCalendar(language), "nav_tab_calendar"),
        BottomNavItem(NavTab.SETTINGS, Icons.Default.Settings, AppStrings.tabSettings(language), "nav_tab_settings")
    )

    val selectedIndex = items.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 300),
        label = "nav_index"
    )

    Column(modifier = modifier.fillMaxWidth()) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
    ) {
        val barHeight = 64.dp
        val circleSize = 56.dp
        val itemWidth = maxWidth / items.size

        // Bar with circular cutout (notch) under active icon
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val itemW = w / items.size
            val cx = itemW * (animatedIndex + 0.5f)
            val cutRadius = circleSize.toPx() / 2f + 10.dp.toPx()

            val barPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = w,
                        bottom = h,
                        topLeftCornerRadius = CornerRadius(20.dp.toPx()),
                        topRightCornerRadius = CornerRadius(20.dp.toPx())
                    )
                )
            }

            val holePath = Path().apply {
                addOval(
                    Rect(
                        left = cx - cutRadius,
                        top = -cutRadius + 8.dp.toPx(),
                        right = cx + cutRadius,
                        bottom = cutRadius + 8.dp.toPx()
                    )
                )
            }

            val cutPath = Path().apply {
                op(barPath, holePath, PathOperation.Difference)
            }

            drawPath(cutPath, color = surface)
        }

        // Icons + labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .align(Alignment.BottomCenter)
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = selectedTab == item.tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelected(item.tab) }
                        )
                        .testTag(item.testTag)
                        .padding(top = if (isSelected) 18.dp else 8.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (!isSelected) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    } else {
                        Spacer(modifier = Modifier.height(28.dp))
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

        // Floating selected circle in the notch
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(
                    x = itemWidth * animatedIndex + (itemWidth - circleSize) / 2,
                    y = (-18).dp
                )
                .size(circleSize)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(primary)
                .zIndex(3f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onTabSelected(items[selectedIndex].tab) }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = items[selectedIndex].icon,
                contentDescription = items[selectedIndex].label,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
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
