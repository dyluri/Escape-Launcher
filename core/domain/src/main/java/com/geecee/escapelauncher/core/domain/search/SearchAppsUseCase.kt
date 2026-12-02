package com.geecee.escapelauncher.core.domain.search

import com.geecee.escapelauncher.core.domain.repository.android.AppsRepository
import com.geecee.escapelauncher.core.domain.repository.db.ModifiedAppsRepository
import com.geecee.escapelauncher.core.domain.repository.android.ManagedProfileRepository
import com.geecee.escapelauncher.core.domain.managedprofiles.ManagedProfileType
import com.geecee.escapelauncher.core.model.InstalledApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import jakarta.inject.Inject

/***
 * Use case to return all installed apps filtered with a query
 */
class SearchAppsUseCase @Inject constructor(
    private val appsRepository: AppsRepository,
    private val modifiedAppsRepository: ModifiedAppsRepository,
    private val managedProfileRepository: ManagedProfileRepository
) {
    operator fun invoke(queryFlow: Flow<String>, showHiddenFlow: Flow<Boolean>): Flow<List<InstalledApp>> {
        return combine(
            combine(
                appsRepository.mainUserApps,
                managedProfileRepository.getApps(ManagedProfileType.WorkApps)
            ) { personal, work -> personal to work },
            modifiedAppsRepository.getHiddenPackageIdsFlow(),
            queryFlow,
            showHiddenFlow
        ) { (personalApps, workApps), hiddenIds, rawQuery, showHidden ->
            val query = rawQuery.trim()
            val hiddenSet = hiddenIds.toSet()

            val filtered = if (query.isBlank()) {
                personalApps.filter { !hiddenSet.contains(it.packageName) }
            } else {
                val visiblePersonal = personalApps.filter { app ->
                    val isHidden = hiddenSet.contains(app.packageName)
                    !isHidden || showHidden
                }
                (visiblePersonal + workApps).filter { fuzzyMatch(it.displayName, query) }
            }

            if (query.isNotBlank()) {
                sortAppsByRelevance(filtered, query)
            } else {
                filtered
            }
        }
    }
}
