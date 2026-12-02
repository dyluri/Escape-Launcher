package com.geecee.escapelauncher.core.domain.managedprofiles

import com.geecee.escapelauncher.core.model.WorkSchedule
import java.time.LocalDateTime
import jakarta.inject.Inject

class IsWorkScheduleActiveUseCase @Inject constructor() {
    operator fun invoke(schedule: WorkSchedule, now: LocalDateTime = LocalDateTime.now()): Boolean {
        val date = now.toLocalDate()
        val time = now.toLocalTime()
        if (!schedule.enabled || date in schedule.holidays || schedule.start == schedule.end) {
            return false
        }

        return if (schedule.start < schedule.end) {
            date.dayOfWeek in schedule.days && time >= schedule.start && time < schedule.end
        } else if (time >= schedule.start) {
            date.dayOfWeek in schedule.days
        } else {
            val previousDate = date.minusDays(1)
            time < schedule.end && previousDate.dayOfWeek in schedule.days &&
                previousDate !in schedule.holidays
        }
    }
}
