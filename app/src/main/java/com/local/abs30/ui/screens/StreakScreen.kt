package com.local.abs30.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.Stats
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.components.rememberToday
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Line
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Orange

/** Big flame with the number of consecutive days under it. */
@Composable
fun StreakScreen(onBack: () -> Unit) {
    val repo = rememberRepo()
    val logs by repo.logs().collectAsState(initial = emptyList())
    val streak = Stats.streak(logs, rememberToday())
    val lit = streak > 0
    val pulse by rememberInfiniteTransition(label = "flamme").animateFloat(
        initialValue = 1f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulsation",
    )
    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Ink) }
            Text("Ma flamme", style = MaterialTheme.typography.titleLarge, color = Ink)
        }
        Spacer(Modifier.weight(1f))
        Icon(
            Icons.Default.LocalFireDepartment, "Flamme", tint = if (lit) Orange else Line,
            modifier = Modifier.size(240.dp).scale(if (lit) pulse else 1f),
        )
        Text("$streak", fontSize = 84.sp, lineHeight = 90.sp, fontWeight = FontWeight.ExtraBold, color = if (lit) Orange else Muted)
        Text(if (streak > 1) "jours consécutifs" else "jour consécutif", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.weight(1f))
        Text(
            if (lit) "Une séance par jour entretient la flamme. Un jour de repos prévu et validé la garde sans l'augmenter ; un jour manqué la remet à zéro."
            else "Termine une séance aujourd'hui pour allumer ta flamme.",
            Modifier.padding(32.dp), color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center,
        )
    }
}
