package ru.nyxsed.postscan.features.pickgroup.presentation

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.PickGroupMode
import ru.nyxsed.postscan.core.domain.usecase.DeleteGroupPostsUseCase
import ru.nyxsed.postscan.core.domain.usecase.DeleteGroupUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetAllGroupsUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsInternetAvailableUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsTokenValidUseCase
import ru.nyxsed.postscan.core.event.UiEvent
import ru.nyxsed.postscan.features.pickgroup.domain.usecase.AddGroupUseCase
import ru.nyxsed.postscan.features.pickgroup.domain.usecase.GetUserGroupsUseCase
import ru.nyxsed.postscan.features.pickgroup.domain.usecase.SearchGroupsUseCase
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PickGroupViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val getResourceUseCase = mockk<GetResourceUseCase>()
    private val isInternetAvailableUseCase = mockk<IsInternetAvailableUseCase>()
    private val isTokenValidUseCase = mockk<IsTokenValidUseCase>()
    private val getUserGroupsUseCase = mockk<GetUserGroupsUseCase>()
    private val searchGroupsUseCase = mockk<SearchGroupsUseCase>()
    private val getAllGroupsUseCase = mockk<GetAllGroupsUseCase>()
    private val addGroupUseCase = mockk<AddGroupUseCase>(relaxed = true)
    private val deleteGroupUseCase = mockk<DeleteGroupUseCase>(relaxed = true)
    private val deleteGroupPostsUseCase = mockk<DeleteGroupPostsUseCase>(relaxed = true)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery { getResourceUseCase(any()) } returns "fallback"
        every { getAllGroupsUseCase() } returns MutableStateFlow(emptyList())
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(mode: PickGroupMode) = PickGroupViewModel(
        getResourceUseCase = getResourceUseCase,
        isInternetAvailableUseCase = isInternetAvailableUseCase,
        isTokenValidUseCase = isTokenValidUseCase,
        getUserGroupsUseCase = getUserGroupsUseCase,
        searchGroupsUseCase = searchGroupsUseCase,
        getAllGroupsUseCase = getAllGroupsUseCase,
        addGroupUseCase = addGroupUseCase,
        deleteGroupUseCase = deleteGroupUseCase,
        deleteGroupPostsUseCase = deleteGroupPostsUseCase,
        mode = mode,
    )

    @Test
    fun `failure to load user groups shows toast instead of crashing`() = runTest {
        every { getUserGroupsUseCase() } returns flow { throw IOException("network") }
        val vm = createViewModel(PickGroupMode.USER)
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        runCurrent()

        assertEquals(UiEvent.ShowToast::class, event.await()::class)
    }

    @Test
    fun `failure to load user groups without message shows fallback text`() = runTest {
        every { getUserGroupsUseCase() } returns flow { throw IllegalStateException() }
        val vm = createViewModel(PickGroupMode.USER)
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        runCurrent()

        assertEquals("fallback", (event.await() as UiEvent.ShowToast).message)
    }

    @Test
    fun `search failure uses fallback text when exception has no message`() = runTest {
        every { isInternetAvailableUseCase() } returns true
        coEvery { isTokenValidUseCase() } returns true
        coEvery { searchGroupsUseCase(any()) } throws IllegalStateException()
        val vm = createViewModel(PickGroupMode.SEARCH)
        vm.processIntent(PickGroupIntent.FetchGroups("query"))
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        runCurrent()

        assertEquals("fallback", (event.await() as UiEvent.ShowToast).message)
        assertEquals(PickGroupMode.SEARCH, vm.state.value.mode)
    }

    @Test
    fun `search shows VK error message from exception`() = runTest {
        every { isInternetAvailableUseCase() } returns true
        coEvery { isTokenValidUseCase() } returns true
        coEvery { searchGroupsUseCase(any()) } throws IllegalStateException("Access denied")
        val vm = createViewModel(PickGroupMode.SEARCH)
        vm.processIntent(PickGroupIntent.FetchGroups("query"))
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        runCurrent()

        assertEquals("Access denied", (event.await() as UiEvent.ShowToast).message)
    }

    @Test
    fun `deleting without selected group does nothing`() = runTest {
        every { getUserGroupsUseCase() } returns flowOf(emptyList())
        val vm = createViewModel(PickGroupMode.SEARCH)

        vm.processIntent(PickGroupIntent.DeleteGroupWithPosts)
        runCurrent()

        coVerify(exactly = 0) { deleteGroupUseCase(any()) }
        coVerify(exactly = 0) { deleteGroupPostsUseCase(any()) }
        assertNull(vm.state.value.groupToDelete)
    }

    @Test
    fun `cancelled search is not reported as an error`() = runTest {
        every { isInternetAvailableUseCase() } returns true
        coEvery { isTokenValidUseCase() } returns true
        coEvery { searchGroupsUseCase(any()) } throws CancellationException("cancelled")
        val vm = createViewModel(PickGroupMode.SEARCH)
        vm.processIntent(PickGroupIntent.FetchGroups("query"))

        runCurrent()

        assertEquals(PickGroupMode.SEARCH, vm.state.value.mode)
        assertTrue(vm.state.value.fetchedGroups.isEmpty())
    }
}
