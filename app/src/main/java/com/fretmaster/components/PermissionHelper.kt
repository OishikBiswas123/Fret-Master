package com.fretmaster.components

import android.Manifest
import android.content.pm.PackageManager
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

@Composable
fun rememberMicPermission(): MicPermissionState {
    val context = LocalContext.current
    var isGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    var showRationale by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isGranted = granted
        if (!granted) {
            showRationale = true
        }
    }

    return MicPermissionState(
        isGranted = isGranted,
        showRationale = showRationale,
        requestPermission = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
        dismissRationale = { showRationale = false },
    )
}

class MicPermissionState(
    val isGranted: Boolean,
    val showRationale: Boolean,
    val requestPermission: () -> Unit,
    val dismissRationale: () -> Unit,
)

@Composable
fun PermissionRationaleDialog(
    onDismiss: () -> Unit,
    onRequestAgain: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Microphone Permission Needed") },
        text = {
            Text("FretMaster needs microphone access for the tuner and voice range finder. Please grant permission in your device settings.")
        },
        confirmButton = {
            Button(onClick = onRequestAgain) {
                Text("Grant Permission")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        },
    )
}
