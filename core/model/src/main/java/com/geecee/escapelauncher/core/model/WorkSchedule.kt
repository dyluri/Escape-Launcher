package com.geecee.escapelauncher.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class WorkSchedule(
    val enabled: Boolean = false,
    val days: Set<DayOfWeek> = DayOfWeek.entries.take(5).toSet(),
    val start: LocalTime = LocalTime.of(9, 0),
    val end: LocalTime = LocalTime.of(17, 0),
    val holidays: Set<LocalDate> = emptySet()
)
