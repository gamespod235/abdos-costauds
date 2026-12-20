package com.local.abs30.ui.screens

import com.local.abs30.data.Backup
import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.AbsApp
import com.local.abs30.ReminderReceiver
import com.local.abs30.data.BackupException
import com.local.abs30.data.ReminderSettings
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.Blue
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Line
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Red
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Reminder: on/off, days of the week and time. Asks for the notification permission when it is switched on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderGroup() {
    val repo = rememberRepo()
    val ctx = LocalContext.current
    val r by repo.reminderFlow.collectAsState()
    var pickTime by remember { mutableStateOf(false) }
    var refused by remember { mutableStateOf(false) }
    fun save(new: ReminderSettings) {
        repo.updateReminder(new)
        ReminderReceiver.schedule(ctx, new)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        save(r.copy(enabled = granted))
        refused = !granted
    }

    Group("Rappel") {
        Line("Notification de rappel") {
            Switch(r.enabled, { on ->
                if (on && Build.VERSION.SDK_INT >= 33 && !ReminderReceiver.canNotify(ctx)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else save(r.copy(enabled = on))
            })
        }
        if (refused) Text("Notifications refusées : autorise-les dans les réglages Android de l'app pour recevoir le rappel.", color = Red, fontSize = 12.sp)
        if (r.enabled) {
            Spacer(Modifier.height(8.dp))
            Text("Jours", color = Ink)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.entries.forEach { d ->
                    val on = r.isOn(d)
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(if (on) Blue else Color.Transparent)
                            .border(1.dp, if (on) Blue else Line, CircleShape).clickable { save(r.toggle(d)) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(d.getDisplayName(TextStyle.NARROW, Locale.FRENCH), color = if (on) Color.White else Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Line("Heure") {
                TextButton(onClick = { pickTime = true }) { Text("%02dh%02d".format(r.minuteOfDay / 60, r.minuteOfDay % 60), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) }
            }
            Text(
                if (r.days and 0b1111111 == 0) "Choisis au moins un jour."
                else "Pas de rappel les jours où tu as déjà fait ta séance. Android peut le décaler de quelques minutes pour économiser la batterie.",
                color = Muted, fontSize = 12.sp,
            )
        }
    }

    if (pickTime) {
        val state = rememberTimePickerState(r.minuteOfDay / 60, r.minuteOfDay % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            title = { Text("Heure du rappel") },
            text = { TimePicker(state) },
            confirmButton = { TextButton(onClick = { pickTime = false; save(r.copy(minuteOfDay = state.hour * 60 + state.minute)) }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text("Annuler") } },
        )
    }
}

/** Export to a file, import from a file, erase everything. */
@Composable
internal fun DataGroup() {
    val repo = rememberRepo()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var confirmErase by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                val json = repo.exportJson()
                withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) } }
                "Sauvegarde enregistrée."
            } catch (e: Exception) {
                "Échec de l'enregistrement : ${e.message}"
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                pendingImport = withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)!!.use { input ->
                        // Read at most the size limit, so that a huge file cannot fill the memory.
                        val bytes = input.readNBytesCompat(Backup.MAX_BYTES + 1)
                        if (bytes.size > Backup.MAX_BYTES) throw BackupException("Fichier trop gros pour être une sauvegarde de l'app.")
                        bytes.decodeToString()
                    }
                }
            } catch (e: BackupException) {
                message = e.message
            } catch (e: Exception) {
                message = "Fichier illisible : ${e.message}"
            }
        }
    }

    Group("Mes données") {
        Text(
            "Tes données restent sur ce téléphone. Une sauvegarde est un fichier que tu peux garder ou copier sur un autre téléphone, puis recharger ici. " +
                "Elle contient ton poids et ton historique : ne la partage qu'avec des personnes de confiance.",
            color = Muted, fontSize = 13.sp,
        )
        Spacer(Modifier.height(10.dp))
        DataButton(Icons.Default.FileDownload, "Exporter mes données") { export.launch("abdos-costauds-sauvegarde-${LocalDate.now()}.json") }
        DataButton(Icons.Default.FileUpload, "Charger une sauvegarde") { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
        DataButton(Icons.Default.DeleteForever, "Effacer mes données", Red) { confirmErase = true }
        message?.let { Text(it, color = Ink, fontSize = 13.sp) }
    }

    if (confirmErase) AlertDialog(
        onDismissRequest = { confirmErase = false },
        title = { Text("Effacer toutes tes données ?") },
        text = { Text("Historique, calendrier, poids, programmes personnalisés et progression seront supprimés définitivement. Tes réglages sont gardés. Exporte d'abord tes données si tu veux pouvoir les récupérer.") },
        confirmButton = {
            TextButton(onClick = {
                confirmErase = false
                appScope(ctx).launch { repo.eraseAll(); message = "Données effacées." }
            }, colors = ButtonDefaults.textButtonColors(contentColor = Red)) { Text("Tout effacer") }
        },
        dismissButton = { TextButton(onClick = { confirmErase = false }) { Text("Annuler") } },
    )
    pendingImport?.let { text ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Charger cette sauvegarde ?") },
            text = { Text("Les données actuelles de l'app seront remplacées par celles du fichier.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    appScope(ctx).launch {
                        message = try {
                            repo.importJson(text)
                            ReminderReceiver.schedule(ctx, repo.reminder())
                            "Sauvegarde chargée."
                        } catch (e: BackupException) {
                            e.message
                        } catch (e: Exception) {
                            "Échec du chargement, rien n'a été modifié : ${e.message}"
                        }
                    }
                }) { Text("Remplacer") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Annuler") } },
        )
    }
}

private fun java.io.InputStream.readNBytesCompat(limit: Long): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (total < limit) {
        val n = read(buffer, 0, minOf(buffer.size.toLong(), limit - total).toInt())
        if (n < 0) break
        out.write(buffer, 0, n)
        total += n
    }
    return out.toByteArray()
}

/** Long operations run on the app scope, so leaving the screen cannot cut them in half. */
private fun appScope(ctx: Context) = (ctx.applicationContext as AbsApp).appScope

@Composable
private fun DataButton(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color = Blue, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = color)) {
        Icon(icon, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}
