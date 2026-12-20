package com.local.abs30.ui.screens

import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Line
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.local.abs30.data.CATEGORY_FR
import com.local.abs30.data.Exercise
import com.local.abs30.data.ExerciseCatalog
import com.local.abs30.ui.components.BigButton
import com.local.abs30.ui.components.ExerciseImage
import com.local.abs30.ui.components.ExerciseShape
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.levelBrush
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.AccessibilityNew
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import com.local.abs30.ui.theme.Blue
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Surface2

@Composable
fun LibraryScreen(onOpen: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding()) {
        Text("Exercices", Modifier.padding(20.dp, 16.dp, 20.dp, 4.dp), style = MaterialTheme.typography.headlineMedium, color = Ink)
        Text("${ExerciseCatalog.all.size} exercices au poids du corps • wger.de et dessins originaux", Modifier.padding(horizontal = 20.dp), color = Muted, fontSize = 13.sp)
        ExerciseBrowser(selected = null, onClick = { onOpen(it.id) }, modifier = Modifier.weight(1f))
    }
}

/** Search field + category chips + list. When [selected] is non-null rows show a check mark. */
@Composable
fun ExerciseBrowser(selected: List<Int>?, onClick: (Exercise) -> Unit, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>("Abs") }
    val list = remember(query, category) {
        val q = query.trim().lowercase()
        ExerciseCatalog.all.filter {
            (category == null || it.category == category) &&
                (q.isEmpty() || it.name.lowercase().contains(q) || (it.nameEn?.lowercase()?.contains(q) == true))
        }
    }
    Column(modifier) {
        OutlinedTextField(
            query, { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            placeholder = { Text("Rechercher") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val chipColors = FilterChipDefaults.filterChipColors(selectedContainerColor = Blue, selectedLabelColor = Color.White)
            FilterChip(category == null, { category = null }, label = { Text("Tous") }, colors = chipColors)
            ExerciseCatalog.categories.forEach { c ->
                FilterChip(category == c, { category = c }, label = { Text(CATEGORY_FR[c] ?: c) }, colors = chipColors)
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            items(list, key = { it.id }) { ex ->
                Row(
                    Modifier.fillMaxWidth().clickable { onClick(ex) }.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExerciseImage(ex, size = 60.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ex.name, fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            (listOf(ex.categoryFr) + ex.muscles.take(2)).joinToString(" • "),
                            color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (selected != null) {
                        val n = selected.count { it == ex.id }
                        Icon(
                            if (n > 0) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null,
                            tint = if (n > 0) Blue else Line,
                        )
                    }
                }
            }
        }
    }
}

/** Full-screen multi-select picker; returns the chosen exercise ids in tap order. */
@Composable
fun ExercisePickerDialog(onDismiss: () -> Unit, onConfirm: (List<Int>) -> Unit) {
    val picked = remember { mutableStateListOf<Int>() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding().navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Fermer") }
                Text("Ajouter des exercices", style = MaterialTheme.typography.titleLarge, color = Ink)
            }
            ExerciseBrowser(
                selected = picked,
                onClick = { ex -> if (ex.id in picked) picked.remove(ex.id) else picked.add(ex.id) },
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.padding(16.dp)) {
                BigButton("Ajouter (${picked.size})", enabled = picked.isNotEmpty()) { onConfirm(picked.toList()) }
            }
        }
    }
}

@Composable
fun ExerciseDetailScreen(exerciseId: Int, onBack: () -> Unit) {
    val ex = ExerciseCatalog[exerciseId]
    LazyColumn(Modifier.fillMaxSize().background(Bg).statusBarsPadding()) {
        item {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
        }
        if (ex == null) {
            item { Text("Exercice introuvable", Modifier.padding(20.dp)) }
            return@LazyColumn
        }
        item {
            ExerciseImage(ex, modifier = Modifier.fillMaxWidth().height(260.dp).padding(horizontal = 20.dp), size = null)
        }
        item {
            Column(Modifier.padding(20.dp)) {
                Text(ex.name, style = MaterialTheme.typography.headlineMedium, color = Ink)
                if (ex.nameEn != null && ex.nameEn != ex.name) Text(ex.nameEn, color = Muted)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tag(ex.categoryFr)
                }
                if (ex.muscles.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Muscles", fontWeight = FontWeight.Bold, color = Ink)
                    Text(ex.muscles.joinToString(", "), color = Muted)
                }
                Spacer(Modifier.height(16.dp))
                Text("Instructions", fontWeight = FontWeight.Bold, color = Ink)
                Text(ex.description.ifBlank { "Pas de description disponible." }, color = Ink, lineHeight = 22.sp)
                Spacer(Modifier.height(24.dp))
                Text(
                    listOfNotNull(
                        ex.textCredit.takeIf { it.isNotBlank() }?.let { "Texte : $it" },
                        ex.imageCredit.takeIf { it.isNotBlank() }?.let { "Visuel : $it" },
                    ).joinToString("\n"),
                    color = Muted, fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun Tag(text: String) {
    Text(
        text, Modifier.clip(RoundedCornerShape(10.dp)).background(Surface2).padding(horizontal = 10.dp, vertical = 4.dp),
        color = Blue, fontWeight = FontWeight.Bold, fontSize = 13.sp,
    )
}
