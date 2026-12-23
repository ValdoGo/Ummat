package com.example.ui.screens

// Temporary minimal restore - full file follows in next commit
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.data.model.PrayerTimesData
import com.example.data.repository.CityLocation
import com.example.util.AppLanguage

@Composable
fun PrayerTimesScreen(
    city: CityLocation,
    prayerData: PrayerTimesData?,
    isLoading: Boolean,
    customOverrides: Map<String, String> = emptyMap(),
    lang: AppLanguage = AppLanguage.PORTUGUESE,
    onUpdateCustomTime: (String, String) -> Unit = { _, _ -> },
    onTestAdhan: (String) -> Unit = {},
    onRefresh: () -> Unit
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("A carregar ecrã Salah... faz pull novamente em breve")
    }
}
