package com.geecee.escapelauncher.core.data.repository.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.geecee.escapelauncher.core.common.DefaultSettings
import com.geecee.escapelauncher.core.data.datastore.PreferencesKeys
import com.geecee.escapelauncher.core.domain.repository.settings.LauncherBehaviorRepository
import com.geecee.escapelauncher.core.model.WorkSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LauncherBehaviorRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : LauncherBehaviorRepository {
    override val workSchedule: Flow<WorkSchedule> = dataStore.data.map { it.toWorkSchedule() }

    override suspend fun updateWorkSchedule(update: (WorkSchedule) -> WorkSchedule) {
        dataStore.edit { preferences ->
            val schedule = update(preferences.toWorkSchedule())
            preferences[PreferencesKeys.WORK_SCHEDULE_ENABLED] = schedule.enabled
            preferences[PreferencesKeys.WORK_SCHEDULE_DAYS] = schedule.days.map { it.name }.toSet()
            preferences[PreferencesKeys.WORK_SCHEDULE_START] = schedule.start.toSecondOfDay()
            preferences[PreferencesKeys.WORK_SCHEDULE_END] = schedule.end.toSecondOfDay()
            preferences[PreferencesKeys.WORK_SCHEDULE_HOLIDAYS] = schedule.holidays.map { it.toString() }.toSet()
        }
    }

    override val hapticFeedBackEnabled: Flow<Boolean> = dataStore.data.map { it[PreferencesKeys.HAPTIC_FEEDBACK] ?: DefaultSettings.HAPTIC_FEEDBACK }
    override suspend fun setHapticFeedback(enabld: Boolean) {
        dataStore.edit { it[PreferencesKeys.HAPTIC_FEEDBACK] = enabld }
    }

    private fun Preferences.toWorkSchedule(): WorkSchedule {
        val defaults = WorkSchedule()
        return WorkSchedule(
            enabled = this[PreferencesKeys.WORK_SCHEDULE_ENABLED] ?: defaults.enabled,
            days = this[PreferencesKeys.WORK_SCHEDULE_DAYS]?.map { DayOfWeek.valueOf(it) }?.toSet() ?: defaults.days,
            start = this[PreferencesKeys.WORK_SCHEDULE_START]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: defaults.start,
            end = this[PreferencesKeys.WORK_SCHEDULE_END]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: defaults.end,
            holidays = this[PreferencesKeys.WORK_SCHEDULE_HOLIDAYS]?.map { LocalDate.parse(it) }?.toSet() ?: defaults.holidays
        )
    }
    override val doubleTapToLock: Flow<Boolean> = dataStore.data.map { it[PreferencesKeys.DOUBLE_TAP_TO_LOCK] ?: DefaultSettings.DOUBLE_TAP_TO_LOCK }
    override suspend fun setDoubleTapToLock(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.DOUBLE_TAP_TO_LOCK] = enabled }
    }
    override val allowAnalyitics: Flow<Boolean> = dataStore.data.map { it[PreferencesKeys.ALLOW_ANALYTICS] ?: DefaultSettings.ALLOW_ANALYTICS }
    override suspend fun setAllowAnalytics(value: Boolean) {
        dataStore.edit { it[PreferencesKeys.ALLOW_ANALYTICS] = value }
    }
    override val hidePrivateSpace: Flow<Boolean> = dataStore.data.map { it[PreferencesKeys.HIDE_PRIVATE_SPACE] ?: DefaultSettings.HIDE_PRIVATE_SPACE }
    override suspend fun setHidePrivateSpace(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.HIDE_PRIVATE_SPACE] = enabled }
    }
}
