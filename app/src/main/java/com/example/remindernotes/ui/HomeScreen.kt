package com.example.remindernotes.ui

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.remindernotes.R
import com.example.remindernotes.data.Reminder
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
    val state by vm.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Reminder?>(null) }
    var showCompleted by remember { mutableStateOf(false) }

    // মূল তালিকা: সক্রিয় (অ্যালার্মের সময় হয়েছে) → আসন্ন → সাধারণ নোট
    val all = state.due + state.upcoming + state.notes
    val dueIds = state.due.map { it.id }.toSet()

    Scaffold(
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingActionButton(onClick = { editing = null; showEditor = true }) {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(all, key = { it.id }) { r ->
                        ReminderCard(
                            r = r,
                            canSnooze = r.id in dueIds,
                            onToggle = { vm.toggle(r) },
                            onSnooze = { vm.snooze(r) },
                            onEdit = { editing = r; showEditor = true }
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.completed, key = { it.id }) { r ->
                        ReminderCard(
                            r = r,
                            canSnooze = false,
                            onToggle = { vm.toggle(r) },
                            onSnooze = {},
                            onEdit = { editing = r; showEditor = true }
                        )
                    }
                }
            }
        }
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
            text = { Text(stringResource(R.string.delete_msg, r.title)) },
            confirmButton = {
                TextButton(onClick = { vm.delete(r); deleting = null }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun ReminderCard(
    r: Reminder,
    canSnooze: Boolean,
    onToggle: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit
) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onEdit)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    r.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (r.completed) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (r.createdAt > 0) {
                    Text(
                        stamp(r.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            if (r.description.isNotBlank()) {
                Text(r.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            }
            if (r.triggerAt > 0) {
                Text(
                    "⏰ " + stamp(r.triggerAt),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canSnooze) TextButton(onClick = onSnooze) { Text(stringResource(R.string.snooze_btn)) }
                IconButton(onClick = onToggle) {
                    Icon(
                        Icons.Default.Check,
                        stringResource(if (r.completed) R.string.mark_undone else R.string.complete),
                        tint = if (r.completed) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
