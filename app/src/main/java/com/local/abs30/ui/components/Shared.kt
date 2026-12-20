package com.local.abs30.ui.components

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.local.abs30.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.local.abs30.data.Program
import com.local.abs30.ui.theme.Blue
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.levelBrush
import com.local.abs30.ui.theme.levelColor
import kotlinx.coroutines.delay
import java.time.LocalDate

/** Today's date, kept right at midnight, when the app comes back, and after a clock or time-zone change. */
@Composable
fun rememberToday(): LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                today = LocalDate.now()
                delay(15_000)
            }
        }
    }
    return today
}

// ---------------------------------------------------------------- program colours

fun programColor(p: Program): Color = if (p.color != 0) Color(p.color) else levelColor(p.level)

fun programBrush(p: Program): Brush =
    if (p.color != 0) Color(p.color).let { Brush.linearGradient(listOf(lerp(it, Color.White, 0.22f), lerp(it, Color.Black, 0.18f))) }
    else levelBrush(p.level)

/** Colours proposed for personal programs; white text stays readable on all of them. */
val ProgramColors: List<Color> = listOf(
    Color(0xFF7B4DFF), Color(0xFF2453D1), Color(0xFF0277BD), Color(0xFF0E8C8C), Color(0xFF2E7D32),
    Color(0xFF6D7C1B), Color(0xFFC25700), Color(0xFFD7263D), Color(0xFFC2185B), Color(0xFF8E24AA), Color(0xFF6D4C41), Color(0xFF455A64),
)

/** Round swatches; [selected] is an ARGB value. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPicker(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ProgramColors.forEach { c ->
            val on = c.toArgb() == selected
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(c).border(if (on) 3.dp else 0.dp, if (on) Ink else c, CircleShape)
                    .clickable { onSelect(c.toArgb()) },
                contentAlignment = Alignment.Center,
            ) {
                if (on) Icon(Icons.Default.Check, "Couleur choisie", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Logo of the app, translucent white so that it blends tone on tone into the coloured headers and cards. */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.ic_abs_logo), contentDescription = null, modifier = modifier, alpha = 0.18f)
}

// ---------------------------------------------------------------- folded lists

/** Chevron that unfolds the rest of a list. */
@Composable
fun ExpandRow(expanded: Boolean, hidden: Int, onToggle: () -> Unit) {
    val angle by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (expanded) "Réduire" else "Voir tout ($hidden de plus)", color = Blue, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Default.ExpandMore, null, tint = Blue, modifier = Modifier.rotate(angle))
    }
}
