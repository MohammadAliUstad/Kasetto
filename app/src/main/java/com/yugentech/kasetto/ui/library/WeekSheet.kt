package com.yugentech.kasetto.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yugentech.kasetto.library.PlayStats
import com.yugentech.kasetto.library.playTimeText
import com.yugentech.kasetto.ui.components.Facts
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.KasettoSheet
import com.yugentech.kasetto.ui.components.SheetHeader
import com.yugentech.kasetto.ui.components.WeekScale
import com.yugentech.theme.LocalPalette
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** How you've been playing: this week standing on the scale, day by day, and your streaks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekSheet(stats: PlayStats, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    KasettoSheet(onDismiss = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(if (stats.weekMs > 0) "${playTimeText(stats.weekMs)} this week" else "Nothing played this week", null)
        Column(Modifier.padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val spoken =
                DayOfWeek.entries.joinToString { day ->
                    "${day.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${playTimeText(stats.timeByDay[day] ?: 0L)}"
                }
            WeekScale(
                minutes = DayOfWeek.entries.map { (stats.timeByDay[it] ?: 0L) / 60_000 },
                today = stats.today.ordinal,
                modifier = Modifier.semantics { contentDescription = spoken },
            )
            Row(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
                DayOfWeek.entries.forEach { day ->
                    Text(
                        day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (day == stats.today) palette.accent else palette.pale,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Facts(
                listOf(
                    daysText(stats.currentStreak) to "in a row",
                    daysText(stats.bestStreak) to "longest run",
                    "${stats.gamesPlayed} of ${stats.gamesTotal}" to "games tried",
                )
            )
        }
    }
}

private fun daysText(days: Int) = if (days == 1) "1 day" else "$days days"
