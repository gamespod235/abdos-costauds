package com.local.abs30.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.local.abs30.ReminderReceiver

/**
 * First launch: explains why the app asks for notifications, then shows Android's own request. Asked once; the
 * answer can be changed later in Réglages › Rappel or in Android's settings. Nothing is needed below Android 13.
 */
@Composable
fun FirstLaunchPermissions() {
    val repo = rememberRepo()
    val ctx = LocalContext.current
    var show by remember { mutableStateOf(Build.VERSION.SDK_INT >= 33 && !repo.permissionsAsked() && !ReminderReceiver.canNotify(ctx)) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { repo.setPermissionsAsked() }
    if (!show) return
    AlertDialog(
        onDismissRequest = {},
        icon = { Icon(Icons.Default.NotificationsActive, null) },
        title = { Text("Autoriser les notifications ?") },
        text = {
            Text(
                "Abdos Costauds les utilise uniquement pour le rappel d'entraînement que tu choisis dans Réglages. " +
                    "L'app n'a pas accès à Internet : aucune donnée ne quitte ton téléphone."
            )
        },
        confirmButton = {
            TextButton(onClick = {
                show = false
                if (Build.VERSION.SDK_INT >= 33) request.launch(Manifest.permission.POST_NOTIFICATIONS)
            }) { Text("Continuer") }
        },
        dismissButton = { TextButton(onClick = { show = false; repo.setPermissionsAsked() }) { Text("Plus tard") } },
    )
}
