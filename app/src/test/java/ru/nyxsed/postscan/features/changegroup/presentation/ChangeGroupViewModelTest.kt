package ru.nyxsed.postscan.features.changegroup.presentation

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import ru.nyxsed.postscan.core.domain.background.BackgroundTasksState
import ru.nyxsed.postscan.core.domain.usecase.DeleteGroupPostsUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsInternetAvailableUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetGroupKeepViewedPostsUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetGroupLastFetchDateUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetGroupNameUseCase
import ru.nyxsed.postscan.core.util.Constants.toDateLong
import ru.nyxsed.postscan.stubGroup
import kotlin.test.Test
import kotlin.test.assertEquals

class ChangeGroupViewModelTest {

    private lateinit var vm: ChangeGroupViewModel
    private val testDispatcher = StandardTestDispatcher()

    private val group = stubGroup()
    private val getResourceUseCase = mockk<GetResourceUseCase>(relaxed = true)
    private val isInternetAvailableUseCase = mockk<IsInternetAvailableUseCase>()
    private val deleteGroupPostsUseCase = mockk<DeleteGroupPostsUseCase>(relaxed = true)
    private val setGroupNameUseCase = mockk<SetGroupNameUseCase>(relaxed = true)
    private val setGroupLastFetchDateUseCase = mockk<SetGroupLastFetchDateUseCase>(relaxed = true)
    private val setGroupKeepViewedPostsUseCase = mockk<SetGroupKeepViewedPostsUseCase>(relaxed = true)

    @OptIn(ExperimentalCoroutinesApi::class)
    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        vm = ChangeGroupViewModel(
            group = group,
            getResourceUseCase = getResourceUseCase,
            isInternetAvailableUseCase = isInternetAvailableUseCase,
            deleteGroupPostsUseCase = deleteGroupPostsUseCase,
            setGroupNameUseCase = setGroupNameUseCase,
            setGroupLastFetchDateUseCase = setGroupLastFetchDateUseCase,
            setGroupKeepViewedPostsUseCase = setGroupKeepViewedPostsUseCase,
            backgroundTasks = mockk(relaxed = true) {
                every { state } returns flowOf(BackgroundTasksState())
            },
            getSettingBooleanFlowUseCase = mockk {
                every { this@mockk.invoke(any()) } returns flowOf(false)
            },
            isTokenValidUseCase = mockk(),
            getPostCountsUseCase = mockk {
                every { this@mockk.invoke() } returns flowOf(mapOf(group.groupId to 3))
            }
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `post count of the group is shown`() = runTest {
        runCurrent()
        assertEquals(3, vm.state.value.postCount)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `ChangeGroupName intent updates state`() = runTest {
        vm.processIntent(ChangeGroupIntent.ChangeGroupName("newName"))
        runCurrent() // запуск отложенных корутин
        assertEquals("newName", vm.state.value.groupName)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `ToggleDeleteDialog toggles flag`() = runTest {
        vm.processIntent(ChangeGroupIntent.ToggleDeleteDialog)
        runCurrent()
        assertTrue(vm.state.value.showDeleteDialog)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `new name is saved immediately, empty one is not`() = runTest {
        vm.processIntent(ChangeGroupIntent.ChangeGroupName(""))
        vm.processIntent(ChangeGroupIntent.ChangeGroupName("newName"))
        runCurrent()

        coVerify(exactly = 1) { setGroupNameUseCase(any(), any()) }
        coVerify { setGroupNameUseCase(group.groupId, "newName") }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `date is saved only when it is complete and valid`() = runTest {
        vm.processIntent(ChangeGroupIntent.ChangeLastFetchDate("0102"))
        vm.processIntent(ChangeGroupIntent.ChangeLastFetchDate("31022026"))
        vm.processIntent(ChangeGroupIntent.ChangeLastFetchDate("01022026"))
        runCurrent()

        coVerify(exactly = 1) { setGroupLastFetchDateUseCase(any(), any()) }
        coVerify { setGroupLastFetchDateUseCase(group.groupId, "01022026".toDateLong()) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `keepViewedPosts is saved immediately`() = runTest {
        vm.processIntent(ChangeGroupIntent.ChangeKeepViewedPosts(true))
        runCurrent()

        coVerify { setGroupKeepViewedPostsUseCase(group.groupId, true) }
    }
}
