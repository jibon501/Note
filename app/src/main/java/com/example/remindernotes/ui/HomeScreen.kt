package com.example.remindernotes.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.remindernotes.R
import com.example.remindernotes.alarm.SnoozePrefs
import com.example.remindernotes.data.Reminder
import com.example.remindernotes.data.mainText
import com.example.remindernotes.data.shortLabel
import com.example.remindernotes.data.subText
import com.example.remindernotes.voice.VoicePlayer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val stampFmt = DateTimeFormatter.ofPattern("dd-MM-yy hh:mm a", Locale.ENGLISH)

private fun stamp(ms: Long): String =
    stampFmt.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())).lowercase()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: MainViewModel = viewModel()) {
    val ctx = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val snoozeMinutes by vm.snoozeMinutes.collectAsStateWithLifecycle()
    val playingPath by VoicePlayer.playing.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Reminder?>(null) }
    var showCompleted by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) recording = true
    }

    // মূল তালিকা: সক্রিয় (অ্যালার্মের সময় হয়েছে) → আসন্ন → সাধারণ নোট
    val all = state.due + state.upcoming + state.notes
    val dueIds = state.due.map { it.id }.toSet()

    Scaffold(
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // বড় বাটন: 🎤 (ভয়েস নোট)
                FloatingActionButton(onClick = {
                    val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) recording = true else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    Text("🎤", fontSize = 24.sp)
                }
                // ছোট বাটন: + (নতুন নোট)
                SmallFloatingActionButton(onClick = { editing = null; showEditor = true }) {
                    Icon(Icons.Default.Add, stringResource(R.string.add_reminder))
                }
                SmallFloatingActionButton(onClick = { showCompleted = true }) {
                    Text("📮", fontSize = 20.sp)
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            PermissionsBanner()
            state.error?.let {
                Text(
                    stringResource(R.string.sync_error, it),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                all.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.empty_all), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(all, key = { it.id }) { r ->
                        ReminderCard(
                            r = r,
                            canSnooze = r.id in dueIds,
                            isPlaying = r.audioPath != null && r.audioPath == playingPath,
                            onPlay = { r.audioPath?.let { VoicePlayer.toggle(it) } },
                            onToggle = { vm.toggle(r) },
                            onSnooze = { vm.snooze(r) },
                            snoozeMinutes = snoozeMinutes,
                            onSnoozeMinus = { vm.changeSnooze(-SnoozePrefs.STEP) },
                            onSnoozePlus = { vm.changeSnooze(SnoozePrefs.STEP) },
                            onEdit = { editing = r; showEditor = true },
                            onDelete = { deleting = r }
                        )
                    }
                }
            }
        }
    }

    if (showCompleted) {
        ModalBottomSheet(onDismissRequest = { showCompleted = false }) {
            Text(
                stringResource(R.string.completed_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            if (state.completed.isEmpty()) {
                Text(
                    stringResource(R.string.empty_completed),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.completed, key = { it.id }) { r ->
                        ReminderCard(
                            r = r,
                            canSnooze = false,
                            isPlaying = r.audioPath != null && r.audioPath == playingPath,
                            onPlay = { r.audioPath?.let { VoicePlayer.toggle(it) } },
                            onToggle = { vm.toggle(r) },
                            onSnooze = {},
                            snoozeMinutes = snoozeMinutes,
                            onSnoozeMinus = {},
                            onSnoozePlus = {},
                            onEdit = { editing = r; showEditor = true },
                            onDelete = { deleting = r }
                        )
                    }
                }
            }
        }
    }

    if (recording) {
        VoiceRecorderDialog(
            onSaved = { path, label -> vm.addVoice(path, label); recording = false },
            onCancel = { recording = false }
        )
    }

    if (showEditor) {
        ReminderEditorDialog(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { t, d, ms -> vm.save(editing, t, d, ms); showEditor = false },
            onDelete = editing?.let { r -> { showEditor = false; deleting = r } }
        )
    }

    deleting?.let { r ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_msg, r.shortLabel().take(40))) },
            confirmButton = {
                TextButton(onClick = { vm.delete(r); deleting = null }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

/** ডানে স্লাইড (৩/৪ অংশ) = সম্পন্ন ✅, বামে স্লাইড (৩/৪ অংশ) = মোছা ❌ (নিশ্চিত করার ডায়ালগসহ) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderCard(
    r: Reminder,
    canSnooze: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onToggle: () -> Unit,
    onSnooze: () -> Unit,
    snoozeMinutes: Int,
    onSnoozeMinus: () -> Unit,
    onSnoozePlus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val toggle by rememberUpdatedState(onToggle)
    val delete by rememberUpdatedState(onDelete)
    val swipe = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> { toggle(); true }
                SwipeToDismissBoxValue.EndToStart -> { delete(); false }
                else -> false
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.75f }
    )

    SwipeToDismissBox(
        state = swipe,
        modifier = Modifier.fillMaxWidth(),
        backgroundContent = {
            val (color, icon, align) = when (swipe.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    if (r.completed) "↩️" else "✅",
                    Alignment.CenterStart
                )
                SwipeToDismissBoxValue.EndToStart -> Triple(
                    MaterialTheme.colorScheme.errorContainer,
                    "❌",
                    Alignment.CenterEnd
                )
                else -> Triple(Color.Transparent, "", Alignment.Center)
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.medium)
                    .background(color)
                    .padding(horizontal = 24.dp),
                contentAlignment = align
            ) {
                Text(icon, fontSize = 24.sp)
            }
        }
    ) {
        Card(Modifier.fillMaxWidth().clickable(onClick = onEdit)) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                // অ্যালার্ম থাকলে ডানের তারিখ = অ্যালার্মের সময়, না থাকলে নোট লেখার সময়
                val shown = if (r.triggerAt > 0) r.triggerAt else r.createdAt
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        r.mainText(),
                        style = if (r.title.isNotBlank()) MaterialTheme.typography.titleMedium
                        else MaterialTheme.typography.bodyLarge,
                        textDecoration = if (r.completed) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f)
                    )
                    if (r.triggerAt > 0) {
                        Text("⏰", fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                    if (shown > 0) {
                        Text(
                            stamp(shown),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
                if (r.subText().isNotBlank()) {
                    Text(r.subText(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
                }
                if (canSnooze || r.audioPath != null) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // ভয়েস নোট: ▶ / ⏸
                        if (r.audioPath != null) {
                            CompactAction(if (isPlaying) "⏸" else "▶", onPlay)
                        }
                        // ( −  N মিনিট স্নুজ  + )
                        if (canSnooze) {
                            CompactAction("−", onSnoozeMinus, 20.sp)
                            CompactAction(stringResource(R.string.snooze_btn, snoozeMinutes), onSnooze, 14.sp, highlight = true)
                            CompactAction("+", onSnoozePlus, 20.sp)
                        }
                    }
                }
            }
        }
    }
}

/** কম উচ্চতার ক্লিকযোগ্য লেখা (কার্ড ছোট রাখার জন্য TextButton নয়) */
@Composable
private fun CompactAction(
    text: String,
    onClick: () -> Unit,
    fontSize: TextUnit = 18.sp,
    highlight: Boolean = false
) {
    Text(
        text,
        fontSize = fontSize,
        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 4.dp)
    )
}
