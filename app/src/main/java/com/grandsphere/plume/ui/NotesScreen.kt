package com.grandsphere.plume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grandsphere.plume.data.DayLog
import com.grandsphere.plume.data.Entry
import com.grandsphere.plume.ui.chrome.ScreenBar

private data class NoteRow(
    val key: String,
    val epochDay: Long,
    val header: String,
    val body: String,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(entries: List<Entry>, days: List<DayLog>, onOpenDay: (Long) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val rows = noteRows(entries, days)
    Column(Modifier.fillMaxSize()) {
        ScreenBar(title = "Notes", onBack = onBack)
        if (rows.isEmpty()) {
            Text(
                "No notes yet",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                fontSize = 16.sp,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn(
                Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                items(rows, key = { it.key }) { row ->
                    val talk = "${row.header}. ${row.body}. Go to this day."
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    ) {
                        Column(
                            Modifier
                                .combinedClickable(onClick = {}, onLongClick = { onOpenDay(row.epochDay) })
                                .semantics {
                                    role = Role.Button
                                    contentDescription = talk
                                    customActions = listOf(
                                        CustomAccessibilityAction("Go to") {
                                            onOpenDay(row.epochDay)
                                            true
                                        },
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(row.header, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f), fontSize = 13.sp)
                            Text(
                                row.body,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun noteRows(entries: List<Entry>, days: List<DayLog>): List<NoteRow> {
    val fromDays = days.filter { it.note.isNotBlank() }.map { day ->
        NoteRow(
            key = "d${day.epochDay}",
            epochDay = day.epochDay,
            header = formatDay(day.epochDay, true),
            body = day.note,
        )
    }
    val fromEntries = entries.filter { it.note.isNotBlank() }.map { entry ->
        val weight = entry.weightKg?.let { " · ${formatNumber(it)} kg" }.orEmpty()
        NoteRow(
            key = "e${entry.id}",
            epochDay = entry.epochDay,
            header = "${formatDay(entry.epochDay, true)} · ${formatClock(entry.minuteOfDay)}$weight",
            body = entry.note,
        )
    }
    return (fromDays + fromEntries).sortedWith(compareByDescending<NoteRow> { it.epochDay }.thenByDescending { it.header })
}
