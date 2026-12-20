package com.local.abs30.ui.screens

import androidx.compose.material3.TextButton
import com.local.abs30.BuildConfig
import com.local.abs30.ui.theme.Bg
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.layout.Arrangement
import com.local.abs30.ui.theme.Blue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.ExerciseCatalog
import com.local.abs30.data.Mode
import com.local.abs30.ui.components.Stepper
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Surface2

@Composable
fun SettingsScreen(onOpenCredits: () -> Unit) {
    val repo = rememberRepo()
    val s by repo.settings.collectAsState()
    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text("Réglages", Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp), style = MaterialTheme.typography.headlineMedium, color = Ink)

        Group("Séance") {
            Line("Durée du repos") { Stepper(s.restSec, Mode.TIME, { repo.updateSettings(s.copy(restSec = it.coerceAtMost(180))) }) }
            Line("Compte à rebours de départ") { Stepper(s.countdownSec, Mode.TIME, { repo.updateSettings(s.copy(countdownSec = it.coerceAtMost(60))) }) }
            Line("Sons") { Switch(s.sound, { repo.updateSettings(s.copy(sound = it)) }) }
            Line("Vibrations") { Switch(s.vibration, { repo.updateSettings(s.copy(vibration = it)) }) }
        }
        Group("Apparence") {
            Text("Thème", color = Ink)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chip = FilterChipDefaults.filterChipColors(selectedContainerColor = Blue, selectedLabelColor = Color.White)
                listOf(0 to "Système", 1 to "Clair", 2 to "Sombre").forEach { (mode, label) ->
                    FilterChip(s.themeMode == mode, { repo.updateSettings(s.copy(themeMode = mode)) }, label = { Text(label) }, colors = chip)
                }
            }
        }
        ReminderGroup()
        DataGroup()
        Group("Profil") {
            Line("Taille (cm)") {
                Stepper(s.heightCm, Mode.REPS, { repo.updateSettings(s.copy(heightCm = it.coerceIn(100, 230))) }, format = { "$it cm" })
            }
        }
        Group("À propos") {
            Text("Abdos Costauds — version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "Application 100 % locale : aucune publicité, aucun compte, aucune connexion Internet. " +
                    "Toutes tes données restent sur ce téléphone.",
                color = Ink, fontSize = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onOpenCredits) { Text("Crédits et licences") }
        }
    }
}

@Composable
internal fun Group(title: String, content: @Composable () -> Unit) {
    Text(title, Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp), fontWeight = FontWeight.Bold, color = Muted)
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surface2).padding(16.dp)) { content() }
}

@Composable
internal fun Line(label: String, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Ink)
        control()
    }
}
