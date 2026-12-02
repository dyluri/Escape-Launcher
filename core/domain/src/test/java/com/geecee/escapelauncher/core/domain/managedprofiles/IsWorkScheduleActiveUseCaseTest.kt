package com.geecee.escapelauncher.core.domain.managedprofiles

import com.geecee.escapelauncher.core.model.WorkSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IsWorkScheduleActiveUseCaseTest {
    private val useCase = IsWorkScheduleActiveUseCase()
    private val schedule = WorkSchedule(enabled = true)

    @Test
    fun `start is inclusive and end is exclusive`() {
        assertFalse(useCase(schedule, LocalDateTime.parse("2026-11-30T08:59:59")))
        assertTrue(useCase(schedule, LocalDateTime.parse("2026-11-30T09:00:00")))
        assertTrue(useCase(schedule, LocalDateTime.parse("2026-11-30T16:59:59")))
        assertFalse(useCase(schedule, LocalDateTime.parse("2026-11-30T17:00:00")))
    }

    @Test
    fun `disabled schedule empty days and unselected days do not match`() {
        val monday = LocalDateTime.parse("2026-11-30T12:00")
        assertFalse(useCase(schedule.copy(enabled = false), monday))
        assertFalse(useCase(schedule.copy(days = emptySet()), monday))
        assertFalse(useCase(schedule, LocalDateTime.parse("2026-12-05T12:00")))
        assertTrue(useCase(schedule.copy(days = setOf(DayOfWeek.SATURDAY)),
            LocalDateTime.parse("2026-12-05T12:00")))
    }

    @Test
    fun `holiday dates exclude work hours but do not repeat next year`() {
        val holidaySchedule = schedule.copy(holidays = setOf(LocalDate.parse("2026-11-30")))
        assertFalse(useCase(holidaySchedule, LocalDateTime.parse("2026-11-30T12:00")))
        assertTrue(useCase(holidaySchedule, LocalDateTime.parse("2027-11-30T12:00")))
    }

    @Test
    fun `overnight hours belong to the shift start day even across years`() {
        val overnight = schedule.copy(
            days = setOf(DayOfWeek.THURSDAY),
            start = LocalTime.of(22, 0),
            end = LocalTime.of(6, 0)
        )
        assertFalse(useCase(overnight, LocalDateTime.parse("2026-12-31T05:00")))
        assertTrue(useCase(overnight, LocalDateTime.parse("2026-12-31T22:00")))
        assertTrue(useCase(overnight, LocalDateTime.parse("2027-01-01T05:59:59")))
        assertFalse(useCase(overnight, LocalDateTime.parse("2027-01-01T06:00")))
        assertFalse(useCase(overnight, LocalDateTime.parse("2027-01-01T22:00")))
    }

    @Test
    fun `holiday suppresses overnight carryover and shifts starting on holiday`() {
        val overnight = schedule.copy(start = LocalTime.of(22, 0), end = LocalTime.of(6, 0))
        val mondayHoliday = overnight.copy(holidays = setOf(LocalDate.parse("2026-11-30")))
        assertFalse(useCase(mondayHoliday, LocalDateTime.parse("2026-11-30T23:00")))
        assertFalse(useCase(mondayHoliday, LocalDateTime.parse("2026-12-01T05:00")))
        val tuesdayHoliday = overnight.copy(holidays = setOf(LocalDate.parse("2026-12-01")))
        assertTrue(useCase(tuesdayHoliday, LocalDateTime.parse("2026-11-30T23:00")))
        assertFalse(useCase(tuesdayHoliday, LocalDateTime.parse("2026-12-01T05:00")))
    }

    @Test
    fun `equal start and end times disable schedule`() {
        assertFalse(useCase(schedule.copy(end = schedule.start), LocalDateTime.parse("2026-11-30T12:00")))
    }
}
