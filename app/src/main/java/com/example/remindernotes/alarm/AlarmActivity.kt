package com.example.remindernotes.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.remindernotes.R
import com.example.remindernotes.ui.RemindersTheme

/** লক স্ক্রিনের উপর full-screen অ্যালার্ম */
class AlarmActivity : ComponentActivity() {

    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val id = intent.getStringExtra(AlarmKeys.ID).orEmpty()
        val title = intent.getStringExtra(AlarmKeys.TITLE).orEmpty()
        val desc = intent.getStringExtra(AlarmKeys.DESC).orEmpty()

        ContextCompat.registerReceiver(
            this, stopReceiver, IntentFilter(AlarmService.ACTION_STOPPED), ContextCompat.RECEIVER_NOT_EXPORTED
        )

        fun send(action: String) {
            startService(
                Intent(this, AlarmService::class.java).setAction(action)
                    .putExtra(AlarmKeys.ID, id).putExtra(AlarmKeys.TITLE, title).putExtra(AlarmKeys.DESC, desc)
            )
            finish()
        }

        setContent {
            RemindersTheme {
                var minutes by remember { mutableIntStateOf(SnoozePrefs.get(this@AlarmActivity)) }
                AlarmScreen(
                    title = title,
                    desc = desc,
                    minutes = minutes,
                    onMinus = { minutes = SnoozePrefs.change(this@AlarmActivity, -SnoozePrefs.STEP) },
                    onPlus = { minutes = SnoozePrefs.change(this@AlarmActivity, SnoozePrefs.STEP) },
                    onSnooze = { send(AlarmService.ACTION_SNOOZE) },
                    onDismiss = { send(AlarmService.ACTION_DISMISS) }
                )
            }
        }
    }

    override fun onDestroy() {
        unregisterReceiver(stopReceiver)
        super.onDestroy()
    }
}

@Composable
private fun AlarmScreen(
    title: String,
    desc: String,
    minutes: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                stringResource(R.string.alarm_ringing),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(24.dp))
            Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            if (desc.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(desc, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(48.dp))
            Button(onDismiss, Modifier.fillMaxWidth().height(64.dp)) { Text(stringResource(R.string.dismiss)) }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onMinus, Modifier.width(64.dp).height(64.dp)) {
                    Text("−", style = MaterialTheme.typography.titleLarge)
                }
                FilledTonalButton(onSnooze, Modifier.weight(1f).height(64.dp).padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.snooze_btn, minutes))
                }
                OutlinedButton(onPlus, Modifier.width(64.dp).height(64.dp)) {
                    Text("+", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}
