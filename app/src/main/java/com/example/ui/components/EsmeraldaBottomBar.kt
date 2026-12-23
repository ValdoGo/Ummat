package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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

    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter),
            color = surface,
            shadowElevation = 12.dp,
            tonalElevation = 2.dp,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = selectedTab == item.tab
                    val circleOffset by animateDpAsState(
                        targetValue = if (isSelected) (-22).dp else 0.dp,
                        animationSpec = tween(durationMillis = 280),
                        label = "circle_rise"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onTabSelected(item.tab) }
                            )
                            .testTag(item.testTag)
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = circleOffset)
                                .size(if (isSelected) 48.dp else 28.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .shadow(8.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(primary)
                                            .zIndex(2f)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isSelected) Color.White else onSurfaceVariant,
                                modifier = Modifier.size(if (isSelected) 24.dp else 22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isSelected) 2.dp else 4.dp))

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
        }
    }
}
