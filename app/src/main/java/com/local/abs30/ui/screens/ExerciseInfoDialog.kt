package com.local.abs30.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.local.abs30.data.ExerciseCatalog
import com.local.abs30.ui.components.BigButton
import com.local.abs30.ui.components.ExerciseImage
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted

/**
 * How to do an exercise, opened by touching it during a session. The session stays where it is and its timer is
 * paused while this is open; Back or "Reprendre" closes it and the session goes on.
 */
@Composable
fun ExerciseInfoDialog(exerciseId: Int, color: Color, onResume: () -> Unit) {
    val ex = ExerciseCatalog[exerciseId]
    Dialog(onDismissRequest = onResume, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding().navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onResume) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour à la séance", tint = Ink) }
                Text("Indications", style = MaterialTheme.typography.titleLarge, color = Ink, modifier = Modifier.weight(1f))
                Row(
                    Modifier.padding(end = 16.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Pause, null, tint = color, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SÉANCE EN PAUSE", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                ExerciseImage(ex, modifier = Modifier.fillMaxWidth().height(240.dp), size = null)
                Spacer(Modifier.height(16.dp))
                Text(ex?.name ?: "", style = MaterialTheme.typography.headlineMedium, color = Ink)
                if (ex != null && ex.muscles.isNotEmpty()) Text(ex.muscles.joinToString(", "), color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Text(ex?.description?.ifBlank { null } ?: "Pas d'indications pour cet exercice.", color = Ink, lineHeight = 22.sp)
                Spacer(Modifier.height(16.dp))
            }
            Box(Modifier.padding(20.dp)) { BigButton("Reprendre", color = color, onClick = onResume) }
        }
    }
}
