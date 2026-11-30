package com.geecee.escapelauncher.feature.settings.workschedule

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.geecee.escapelauncher.core.model.WorkSchedule
import com.geecee.escapelauncher.core.ui.R
import com.geecee.escapelauncher.core.ui.composables.EscapeHeader
import com.geecee.escapelauncher.core.ui.composables.EscapeSubhead
import com.geecee.escapelauncher.core.ui.composables.SettingsNavigationItem
import com.geecee.escapelauncher.core.ui.composables.SettingsSwitch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WorkScheduleSettings(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkScheduleViewModel = hiltViewModel()
) {
    val schedule by viewModel.schedule.collectAsState()
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        EscapeHeader(onBack, stringResource(R.string.work_schedule))
        schedule?.let {
            WorkScheduleOptions(it, viewModel::updateSchedule)
        }
    }
}

@Composable
private fun WorkScheduleOptions(
    schedule: WorkSchedule,
    onUpdate: ((WorkSchedule) -> WorkSchedule) -> Unit
) {
    val context = LocalContext.current
    val timeFormatter = DateTimeFormatter.ofPattern(
        if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a",
        Locale.getDefault()
    )
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

    SettingsSwitch(
        label = stringResource(R.string.work_schedule_enabled),
        checked = schedule.enabled,
        onCheckedChange = { enabled -> onUpdate { it.copy(enabled = enabled) } },
        isTopOfGroup = true,
        isBottomOfGroup = true
    )
    Text(stringResource(R.string.work_schedule_description), Modifier.padding(vertical = 12.dp))
    EscapeSubhead(stringResource(R.string.work_schedule_hours))
    SettingsNavigationItem(
        label = stringResource(R.string.work_schedule_start, schedule.start.format(timeFormatter)),
        diagonalArrow = false,
        isTopOfGroup = true,
        onClick = {
            TimePickerDialog(context, { _, hour, minute ->
                onUpdate { it.copy(start = LocalTime.of(hour, minute)) }
            }, schedule.start.hour, schedule.start.minute, DateFormat.is24HourFormat(context)).show()
        }
    )
    SettingsNavigationItem(
        label = stringResource(R.string.work_schedule_end, schedule.end.format(timeFormatter)),
        diagonalArrow = false,
        isBottomOfGroup = true,
        onClick = {
            TimePickerDialog(context, { _, hour, minute ->
                onUpdate { it.copy(end = LocalTime.of(hour, minute)) }
            }, schedule.end.hour, schedule.end.minute, DateFormat.is24HourFormat(context)).show()
        }
    )
    Text(stringResource(R.string.work_schedule_overnight), Modifier.padding(vertical = 12.dp))
    EscapeSubhead(stringResource(R.string.work_schedule_days))
    DayOfWeek.entries.forEach { day ->
        SettingsSwitch(
            label = day.getDisplayName(TextStyle.FULL, Locale.getDefault()),
            checked = day in schedule.days,
            onCheckedChange = { selected ->
                onUpdate { it.copy(days = if (selected) it.days + day else it.days - day) }
            },
            isTopOfGroup = day == DayOfWeek.MONDAY,
            isBottomOfGroup = day == DayOfWeek.SUNDAY
        )
    }
    HolidayOptions(schedule, dateFormatter, onUpdate)
}

@Composable
private fun HolidayOptions(
    schedule: WorkSchedule,
    dateFormatter: DateTimeFormatter,
    onUpdate: ((WorkSchedule) -> WorkSchedule) -> Unit
) {
    val context = LocalContext.current
    EscapeSubhead(stringResource(R.string.work_schedule_holidays))
    SettingsNavigationItem(
        label = stringResource(R.string.work_schedule_add_holiday),
        diagonalArrow = false,
        isTopOfGroup = true,
        isBottomOfGroup = schedule.holidays.isEmpty(),
        onClick = {
            val today = LocalDate.now()
            DatePickerDialog(context, { _, year, month, day ->
                onUpdate { it.copy(holidays = it.holidays + LocalDate.of(year, month + 1, day)) }
            }, today.year, today.monthValue - 1, today.dayOfMonth).show()
        }
    )
    val holidays = schedule.holidays.sorted()
    holidays.forEachIndexed { index, date ->
        SettingsNavigationItem(
            label = stringResource(R.string.work_schedule_remove_holiday, date.format(dateFormatter)),
            diagonalArrow = false,
            isBottomOfGroup = index == holidays.lastIndex,
            onClick = { onUpdate { it.copy(holidays = it.holidays - date) } }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WorkScheduleOptionsPreview() {
    Column {
        WorkScheduleOptions(WorkSchedule(), {})
    }
}
