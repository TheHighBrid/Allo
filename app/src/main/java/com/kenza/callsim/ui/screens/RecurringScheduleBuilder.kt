package com.kenza.callsim.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.schedule.CallScheduler
import com.kenza.callsim.schedule.ScheduleKind
import com.kenza.callsim.schedule.ScheduledCall
import com.kenza.callsim.ui.components.IosSectionCaption
import java.util.UUID

private val WEEKDAY_CALENDAR_DAYS = listOf(2, 3, 4, 5, 6)
private val WEEKEND_CALENDAR_DAYS = listOf(1, 7)

/**
 * Composes a weekly or monthly recurring schedule. Each control group is its own
 * composable so the builder stays readable and the add action is validated in one place.
 */
@Composable
internal fun RecurringScheduleBuilder(scheduler: CallScheduler, onAdded: () -> Unit) {
    var monthly by remember { mutableStateOf(false) }
    val days = remember { mutableStateListOf<Int>() }
    var dayOfMonth by remember { mutableStateOf(1) }
    val window = remember { TimeWindowFormState() }

    Card {
        IosSectionCaption("Recurring")
        Row {
            Chip("Weekly", selected = !monthly) { monthly = false }
            Spacer(Modifier.size(8.dp))
            Chip("Monthly", selected = monthly) { monthly = true }
        }
        Spacer(Modifier.height(8.dp))

        if (monthly) {
            DayOfMonthPicker(dayOfMonth = dayOfMonth, onChange = { dayOfMonth = it })
        } else {
            WeekdayPicker(days = days)
        }

        Spacer(Modifier.height(8.dp))
        TimeWindowControls(window)

        Spacer(Modifier.height(10.dp))
        AddScheduleButton(enabled = monthly || days.isNotEmpty()) {
            scheduler.add(
                ScheduledCall(
                    id = UUID.randomUUID().toString(),
                    kind = if (monthly) ScheduleKind.MONTHLY else ScheduleKind.WEEKLY,
                    label = if (monthly) "Monthly" else "Weekly",
                    daysOfWeek = days.toSet(),
                    dayOfMonth = dayOfMonth,
                    startMinute = window.startMinute,
                    endMinute = if (window.useWindow && window.endMinute > window.startMinute) {
                        window.endMinute
                    } else {
                        -1
                    },
                ),
            )
            days.clear()
            onAdded()
        }
    }
}

@Composable
private fun WeekdayPicker(days: MutableList<Int>) {
    Text("Days", color = Color.White, fontSize = 13.sp)
    WrapRow {
        DAY_LABELS.forEachIndexed { index, label ->
            val calendarDay = index + 1
            Chip(label, selected = days.contains(calendarDay)) {
                if (days.contains(calendarDay)) days.remove(calendarDay) else days.add(calendarDay)
            }
        }
    }
    Row {
        Chip("Weekdays") { days.clear(); days.addAll(WEEKDAY_CALENDAR_DAYS) }
        Spacer(Modifier.size(8.dp))
        Chip("Weekend") { days.clear(); days.addAll(WEEKEND_CALENDAR_DAYS) }
    }
}

@Composable
private fun DayOfMonthPicker(dayOfMonth: Int, onChange: (Int) -> Unit) {
    Text("Day of month: $dayOfMonth", color = Color.White, fontSize = 13.sp)
    Row {
        Chip("−") { if (dayOfMonth > 1) onChange(dayOfMonth - 1) }
        Spacer(Modifier.size(8.dp))
        Chip("+") { if (dayOfMonth < 31) onChange(dayOfMonth + 1) }
    }
}

private class TimeWindowFormState {
    var startMinute by mutableStateOf(13 * 60)
    var endMinute by mutableStateOf(15 * 60 + 30)
    var useWindow by mutableStateOf(false)
}

@Composable
private fun TimeWindowControls(window: TimeWindowFormState) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (window.useWindow) "From ${minLabel(window.startMinute)}" else "At ${minLabel(window.startMinute)}",
            color = Color.White, fontSize = 14.sp,
        )
        Spacer(Modifier.size(10.dp))
        Chip("Set") {
            TimePickerDialog(
                context, { _, hour, minute -> window.startMinute = hour * 60 + minute },
                window.startMinute / 60, window.startMinute % 60, false,
            ).show()
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Random time window", color = Color.White, fontSize = 14.sp)
        Spacer(Modifier.size(10.dp))
        Switch(checked = window.useWindow, onCheckedChange = { window.useWindow = it })
    }
    if (window.useWindow) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Until ${minLabel(window.endMinute)}", color = Color.White, fontSize = 14.sp)
            Spacer(Modifier.size(10.dp))
            Chip("Set") {
                TimePickerDialog(
                    context, { _, hour, minute -> window.endMinute = hour * 60 + minute },
                    window.endMinute / 60, window.endMinute % 60, false,
                ).show()
            }
        }
    }
}

@Composable
private fun AddScheduleButton(enabled: Boolean, onAdd: () -> Unit) {
    Chip(if (enabled) "Add schedule" else "Pick day(s) first", selected = enabled) {
        if (enabled) onAdd()
    }
}
