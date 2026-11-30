package com.geecee.escapelauncher.feature.settings.workschedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geecee.escapelauncher.core.domain.repository.settings.LauncherBehaviorRepository
import com.geecee.escapelauncher.core.model.WorkSchedule
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class WorkScheduleViewModel @Inject constructor(
    private val repository: LauncherBehaviorRepository
) : ViewModel() {
    val schedule = repository.workSchedule.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    fun updateSchedule(update: (WorkSchedule) -> WorkSchedule) {
        viewModelScope.launch {
            repository.updateWorkSchedule(update)
        }
    }
}
