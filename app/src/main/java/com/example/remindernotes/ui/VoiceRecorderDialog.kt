package com.example.remindernotes.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.example.remindernotes.R
import com.example.remindernotes.voice.VoiceRecorder
import kotlinx.coroutines.delay

/** রেকর্ডিং ডায়ালগ: খুললেই রেকর্ড শুরু; সংরক্ষণ চাপলে নোট হিসেবে যোগ হয় */
@Composable
fun VoiceRecorderDialog(
    onSaved: (path: String, label: String) -> Unit,
    onCancel: () -> Unit
) {
    val ctx = LocalContext.current
    val recorder = remember { VoiceRecorder(ctx) }
    var seconds by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (recorder.start()) {
            while (true) {
                delay(1_000)
                seconds++
            }
        } else {
            failed = true
        }
    }
    // ডায়ালগ বন্ধ হলে (বাতিল সহ) চলমান রেকর্ডিং মুছে যায়; সংরক্ষণের পর কিছু করে না
    DisposableEffect(Unit) { onDispose { recorder.cancel() } }

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.rec_title)) },
        text = {
            Text(
                if (failed) stringResource(R.string.rec_failed)
                else "🔴 %02d:%02d".format(seconds / 60, seconds % 60),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        confirmButton = {
            if (!failed) {
                TextButton(onClick = {
                    val res = recorder.stop()
                    if (res != null) onSaved(res.path, res.label) else onCancel()
                }) { Text(stringResource(R.string.save)) }
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } }
    )
}
