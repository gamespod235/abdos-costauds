package com.local.abs30.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.AbsApp
import com.local.abs30.data.Exercise
import com.local.abs30.data.Mode
import com.local.abs30.data.Repository
import com.local.abs30.ui.theme.Blue
import com.local.abs30.ui.theme.Surface2

@Composable
fun rememberRepo(): Repository {
    val ctx = LocalContext.current
    return remember { (ctx.applicationContext as AbsApp).repo }
}

/**
 * Decoded frames, kept up to about 32 MB: enough for every visual of a screen, including the 30-frame
 * animations, while older ones are freed when the user browses the library.
 */
private val bitmapCache = object : android.util.LruCache<String, ImageBitmap>(32 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = (value.width * value.height * 4 / 1024).coerceAtLeast(1)
}

/** Corner radius shared by exercise cards and every exercise image or animation. */
val ExerciseCorner: Dp = 16.dp
val ExerciseShape = RoundedCornerShape(ExerciseCorner)

private fun loadFrame(ctx: android.content.Context, file: String?): ImageBitmap? =
    if (file == null) null else bitmapCache.get(file) ?: runCatching {
        ctx.assets.open("exercises/$file").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }.getOrNull()?.also { bitmapCache.put(file, it) }

/**
 * The one component used for every exercise visual (lists, detail, player, previews).
 * Exercises with a start and an end frame alternate between them to show the movement,
 * unless [animate] is false.
 *
 * The picture itself is rounded: it is laid out at its own aspect ratio inside the given
 * area and clipped with [ExerciseShape], so no square corner is ever letterboxed inside a
 * rounded box.
 */
@Composable
fun ExerciseImage(exercise: Exercise?, modifier: Modifier = Modifier, size: Dp? = 64.dp, animate: Boolean = true) {
    val ctx = LocalContext.current
    val frames = exercise?.images.orEmpty()
    var frame by remember(exercise?.id) { mutableIntStateOf(0) }
    if (animate && frames.size > 1) {
        LaunchedEffect(exercise?.id) {
            val pause = exercise?.frameMs?.toLong() ?: 800L
            while (true) { delay(pause); frame = (frame + 1) % frames.size }
        }
    }
    val bmp = remember(frames, frame) { loadFrame(ctx, frames.getOrNull(frame) ?: frames.firstOrNull()) }
    // The first frame fixes the shape so the animation never changes size between frames.
    val first = remember(frames) { loadFrame(ctx, frames.firstOrNull()) }
    val area = if (size != null) modifier.size(size) else modifier
    if (bmp != null && first != null) {
        Box(area, contentAlignment = Alignment.Center) {
            Image(
                bmp, contentDescription = exercise?.name,
                modifier = Modifier.aspectRatio(first.width.toFloat() / first.height).clip(ExerciseShape),
                contentScale = ContentScale.Crop,
            )
        }
    } else {
        Box(area.clip(ExerciseShape).background(Surface2), contentAlignment = Alignment.Center) {
            Text(
                (exercise?.name ?: "?").take(1).uppercase(),
                color = Blue, fontWeight = FontWeight.ExtraBold,
                fontSize = if (size != null) (size.value * 0.4f).sp else 64.sp,
            )
        }
    }
}

fun formatTarget(mode: Mode, target: Int): String = when (mode) {
    Mode.REPS -> "x$target"
    Mode.TIME -> formatClock(target)
}

fun formatClock(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, color: Color = Blue, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
    ) { Text(text.uppercase(), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) }
}

/** −  value  + stepper used everywhere a target is refined. */
@Composable
fun Stepper(
    value: Int,
    mode: Mode,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    format: (Int) -> String = { formatTarget(mode, it) },
    min: Int = if (mode == Mode.TIME) 5 else 1,
) {
    val step = if (mode == Mode.TIME) 5 else 1
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }, modifier = Modifier.size(36.dp), shape = CircleShape) {
            Icon(Icons.Default.Remove, "Moins")
        }
        Text(
            format(value), modifier = Modifier.padding(horizontal = 6.dp).size(width = 64.dp, height = 24.dp),
            textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 17.sp,
        )
        FilledTonalIconButton(onClick = { onChange(value + step) }, modifier = Modifier.size(36.dp), shape = CircleShape) {
            Icon(Icons.Default.Add, "Plus")
        }
    }
}
