package com.local.abs30.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.ExerciseCatalog
import com.local.abs30.R
import androidx.compose.ui.res.stringResource
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted

/**
 * Credits required by the licences of the exercise data: who made each picture or text taken from wger.de,
 * under which licence, and that it was changed (resized, translated).
 */
@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val sourceUrl = stringResource(R.string.source_code_url)
    val credited = remember { ExerciseCatalog.all.filter { it.imageCredit.startsWith("wger") }.sortedBy { it.name } }
    LazyColumn(Modifier.fillMaxSize().background(Bg).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Ink) }
                Text("Crédits et licences", style = MaterialTheme.typography.titleLarge, color = Ink)
            }
        }
        item {
            Section(
                "Code source",
                "Abdos Costauds est un logiciel libre sous licence GNU AGPL 3.0 ou ultérieure : tu peux l'étudier, le modifier et le redistribuer " +
                    "aux mêmes conditions." + if (sourceUrl.isNotBlank()) " Code source : $sourceUrl" else "",
            )
            Section("Exercices de wger.de",
                "Une partie des exercices (noms, consignes et images) vient du projet libre wger (https://wger.de, https://github.com/wger-project/wger), " +
                    "publié sous licence Creative Commons Attribution - Partage dans les mêmes conditions (CC-BY-SA 3.0 et 4.0). " +
                    "Les consignes ont été traduites et adaptées en français, les images redimensionnées et converties. " +
                    "Ces textes et images modifiés restent disponibles sous la même licence CC-BY-SA : " +
                    "https://creativecommons.org/licenses/by-sa/4.0/deed.fr")
            Section("Dessins originaux", "Les pictogrammes bleus des exercices ont été dessinés pour Abdos Costauds et sont sous licence CC-BY-SA 4.0, comme les consignes marquées « Texte original ».")
            Section("Autres visuels", "Le logo et les visuels de la correction de posture et de la roue abdominale ont été fournis par l'éditeur de l'application (tous droits réservés).")
            Section("Logiciel", "Application construite avec Android Jetpack (Compose, Room, Navigation), sous licence Apache 2.0.")
            Text("Images issues de wger.de", Modifier.padding(top = 20.dp, bottom = 6.dp), fontWeight = FontWeight.Bold, color = Ink)
        }
        items(credited, key = { it.id }) { ex ->
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(ex.name, color = Ink, fontSize = 14.sp)
                Text(ex.imageCredit, color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun Section(title: String, text: String) {
    Text(title, Modifier.padding(top = 16.dp, bottom = 4.dp), fontWeight = FontWeight.Bold, color = Ink)
    Text(text, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
}
