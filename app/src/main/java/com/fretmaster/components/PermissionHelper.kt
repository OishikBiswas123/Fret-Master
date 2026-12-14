package com.fretmaster.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

class MicPermissionState(
    val isGranted: Boolean,
    val showRationale: Boolean,
    val isPermanentlyDenied: Boolean,
    val requestPermission: () -> Unit,
    val dismissRationale: () -> Unit,
    val openSettings: () -> Unit,
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun rememberMicPermission(): MicPermissionState {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var isGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    var showRationale by remember { mutableStateOf(false) }
    var isPermanentlyDenied by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isGranted = granted
        if (granted) {
            showRationale = false
            isPermanentlyDenied = false
        } else {
            val canAskAgain = activity?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) ?: false
            isPermanentlyDenied = !canAskAgain
            showRationale = true
        }
    }

    return MicPermissionState(
        isGranted = isGranted,
        showRationale = showRationale,
        isPermanentlyDenied = isPermanentlyDenied,
        requestPermission = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
        dismissRationale = { showRationale = false },
        openSettings = {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        },
    )
}

@Composable
fun PermissionRationaleDialog(
    permanentlyDenied: Boolean,
    onDismiss: () -> Unit,
    onRequestAgain: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (permanentlyDenied) "Microphone Blocked" else "Microphone Permission Needed") },
        text = {
            Text(
                if (permanentlyDenied) {
                    "Microphone access is blocked in your device settings. Open settings, allow the Microphone permission, then come back."
                } else {
                    "FretMaster needs microphone access for the tuner, voice range finder, and riff recorder. Tuner audio is analysed live and never stored; riffs are saved only when you record them."
                }
            )
        },
        confirmButton = {
            Button(onClick = if (permanentlyDenied) onOpenSettings else onRequestAgain) {
                Text(if (permanentlyDenied) "Open settings" else "Grant permission")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not now")
            }
        },
    )
}
