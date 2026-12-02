package com.geecee.escapelauncher.core.domain.apps

import com.geecee.escapelauncher.core.domain.search.fuzzyMatch
import com.geecee.escapelauncher.core.domain.search.SearchAppsUseCase
import com.geecee.escapelauncher.core.domain.managedprofiles.ManagedProfileType
import com.geecee.escapelauncher.core.domain.repository.android.AppsRepository
import com.geecee.escapelauncher.core.domain.repository.android.ManagedProfileRepository
import com.geecee.escapelauncher.core.domain.repository.db.ModifiedAppsRepository
import com.geecee.escapelauncher.core.model.InstalledApp
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.Assert.*

class SearchAppsUseCaseTest {
    private val personalApp = app("Mail", "mail")
    private val workApp = app("Mail", "mail")
    private val hiddenApp = app("Hidden Mail", "hidden")
    private val appsRepository = mockk<AppsRepository> {
        every { mainUserApps } returns MutableStateFlow(listOf(personalApp, hiddenApp))
    }
    private val modifiedAppsRepository = mockk<ModifiedAppsRepository> {
        every { getHiddenPackageIdsFlow() } returns flowOf(listOf("hidden"))
    }
    private val workApps = MutableStateFlow(listOf(workApp))
    private val profileRepository = mockk<ManagedProfileRepository> {
        every { getApps(ManagedProfileType.WorkApps) } returns workApps
    }
    private val useCase = SearchAppsUseCase(appsRepository, modifiedAppsRepository, profileRepository)

    private fun app(name: String, packageId: String): InstalledApp = mockk {
        every { displayName } returns name
        every { packageName } returns packageId
    }

    @Test
    fun `search includes both copies of a package without requesting private apps`() = runTest {
        val result = useCase(flowOf("mail"), flowOf(false)).first()
        assertEquals(listOf(personalApp, workApp), result)
        verify(exactly = 0) { profileRepository.getApps(ManagedProfileType.PrivateSpace) }
    }

    @Test
    fun `empty query keeps the personal list and hides hidden apps`() = runTest {
        assertEquals(listOf(personalApp), useCase(flowOf(" "), flowOf(true)).first())
    }

    @Test
    fun `hidden personal package does not hide work copy`() = runTest {
        every { modifiedAppsRepository.getHiddenPackageIdsFlow() } returns flowOf(listOf("mail", "hidden"))
        assertEquals(listOf(workApp), useCase(flowOf("mail"), flowOf(false)).first())
    }

    @Test
    fun `show hidden setting includes hidden personal search matches`() = runTest {
        assertEquals(
            listOf(hiddenApp, personalApp, workApp),
            useCase(flowOf("mail"), flowOf(true)).first().sortedBy { it.displayName }
        )
    }

    @Test
    fun `work profile disappearing removes its apps from active search`() = runTest {
        val workApps = MutableStateFlow(listOf(workApp))
        every { appsRepository.mainUserApps } returns MutableStateFlow(listOf(personalApp, hiddenApp))
        every { modifiedAppsRepository.getHiddenPackageIdsFlow() } returns flowOf(listOf("hidden"))
        every { profileRepository.getApps(ManagedProfileType.WorkApps) } returns workApps
        val results = mutableListOf<List<InstalledApp>>()
        backgroundScope.launch {
            useCase(flowOf("mail"), flowOf(false)).collect { results.add(it) }
        }
        runCurrent()
        assertEquals(listOf(personalApp, workApp), results.last())
        workApps.value = emptyList()
        runCurrent()
        assertEquals(listOf(personalApp), results.last())
    }

    @Test
    fun `hidden search preference preserves hidden personal results`() = runTest {
        assertEquals(listOf(hiddenApp), useCase(flowOf("hidden"), flowOf(true)).first())
        assertTrue(useCase(flowOf("hidden"), flowOf(false)).first().isEmpty())
    }

    @Test
    fun `work profile becoming unavailable removes work search results`() = runTest {
        assertEquals(2, useCase(flowOf("mail"), flowOf(false)).first().size)
        workApps.value = emptyList()
        assertEquals(listOf(personalApp), useCase(flowOf("mail"), flowOf(false)).first())
    }

    @Test
    fun `fuzzyMatch should return true for exact match`() {
        assertTrue(fuzzyMatch("YouTube", "YouTube"))
    }

    @Test
    fun `fuzzyMatch should return true for case-insensitive match`() {
        assertTrue(fuzzyMatch("YouTube", "youtube"))
    }

    @Test
    fun `fuzzyMatch should return true for substring match`() {
        assertTrue(fuzzyMatch("YouTube", "you"))
    }

    @Test
    fun `fuzzyMatch should return true for trimmed query with trailing space`() {
        val query = "you "
        assertTrue(fuzzyMatch("YouTube", query.trim()))
    }

    @Test
    fun `fuzzyMatch should match initials`() {
        assertTrue(fuzzyMatch("Google Maps", "gm"))
    }

    @Test
    fun `fuzzyMatch should match with gaps`() {
        assertTrue(fuzzyMatch("YouTube", "ytb"))
    }

    @Test
    fun `fuzzyMatch should handle accents`() {
        assertTrue(fuzzyMatch("Café", "cafe"))
    }
}
