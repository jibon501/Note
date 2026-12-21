package com.example.remindernotes.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.remindernotes.MainActivity
import com.example.remindernotes.R
import com.example.remindernotes.data.AppDatabase
import com.example.remindernotes.data.Reminder
import com.example.remindernotes.data.shortLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BG = Color(0xFF1F1F1F)
private val FG = Color(0xFFF2F2F2)
private val GRAY = Color(0xFFA8A8A8)

private val stampFmt = DateTimeFormatter.ofPattern("dd-MM-yy hh:mm a", Locale.ENGLISH)

private fun stamp(ms: Long): String =
    stampFmt.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())).lowercase()

/** হোম স্ক্রিন উইজেট: সম্পন্ন নয় এমন নোট (সক্রিয় → আসন্ন → সাধারণ নোট) */
class ReminderWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val now = System.currentTimeMillis()
        val all = AppDatabase.instance.reminderDao().pending()
        val sorted = all.filter { it.triggerAt in 1L..now }.sortedBy { it.triggerAt } +
            all.filter { it.triggerAt > now }.sortedBy { it.triggerAt } +
            all.filter { it.triggerAt == 0L }.sortedByDescending { it.createdAt }
        val title = context.getString(R.string.app_name)
        val empty = context.getString(R.string.empty_all)
        provideContent { WidgetContent(context, title, empty, sorted) }
    }
}

@Composable
private fun WidgetContent(context: Context, title: String, empty: String, list: List<Reminder>) {
    val open = actionStartActivity(Intent(context, MainActivity::class.java))
    Column(
        GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(BG))
            .cornerRadius(20.dp)
            .padding(8.dp)
    ) {
        Text(
            "📝 $title",
            modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).clickable(open),
            style = TextStyle(color = ColorProvider(FG), fontSize = 15.sp, fontWeight = FontWeight.Bold)
        )
        if (list.isEmpty()) {
            Text(
                empty,
                modifier = GlanceModifier.fillMaxWidth().padding(8.dp).clickable(open),
                style = TextStyle(color = ColorProvider(GRAY), fontSize = 13.sp)
            )
        } else {
            LazyColumn(GlanceModifier.fillMaxSize()) {
                items(list) { r ->
                    val shown = if (r.triggerAt > 0) r.triggerAt else r.createdAt
                    Row(
                        GlanceModifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).clickable(open),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            r.shortLabel(),
                            modifier = GlanceModifier.defaultWeight(),
                            maxLines = 1,
                            style = TextStyle(color = ColorProvider(FG), fontSize = 14.sp)
                        )
                        if (r.triggerAt > 0) {
                            Text("⏰", style = TextStyle(color = ColorProvider(FG), fontSize = 11.sp))
                        }
                        if (shown > 0) {
                            Text(
                                " " + stamp(shown),
                                style = TextStyle(color = ColorProvider(GRAY), fontSize = 10.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}

class ReminderWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReminderWidget()
}
