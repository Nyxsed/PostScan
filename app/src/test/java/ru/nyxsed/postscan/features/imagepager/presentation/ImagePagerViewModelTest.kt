package ru.nyxsed.postscan.features.imagepager.presentation

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetSettingBooleanFlowUseCase
import ru.nyxsed.postscan.core.domain.usecase.SavePhotoUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetSettingBooleanUseCase
import ru.nyxsed.postscan.core.event.UiEvent
import ru.nyxsed.postscan.features.imagepager.domain.ImageSearchUrls
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchMatch
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchSource
import ru.nyxsed.postscan.features.imagepager.domain.model.SearchImage
import ru.nyxsed.postscan.features.imagepager.domain.model.ShareTarget
import ru.nyxsed.postscan.features.imagepager.domain.repository.ImageSearchRepository
import ru.nyxsed.postscan.stubContent
import java.io.File
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ImagePagerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val link = "https://vk.com/img?a=1&b=2"
    private val image = SearchImage(File("cache/image.jpg"), "image/jpeg")

    private val getSettingBooleanFlowUseCase = mockk<GetSettingBooleanFlowUseCase>()
    private val setSettingBooleanUseCase = mockk<SetSettingBooleanUseCase>(relaxed = true)
    private val savePhotoUseCase = mockk<SavePhotoUseCase>(relaxed = true)
    private val getResourceUseCase = mockk<GetResourceUseCase>()
    private val repository = mockk<ImageSearchRepository>()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { getSettingBooleanFlowUseCase(any()) } returns flowOf(true)
        coEvery { getResourceUseCase(any()) } returns "text"
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ImagePagerViewModel(
        getSettingBooleanFlowUseCase = getSettingBooleanFlowUseCase,
        setSettingBooleanUseCase = setSettingBooleanUseCase,
        savePhotoUseCase = savePhotoUseCase,
        getResourceUseCase = getResourceUseCase,
        imageSearchRepository = repository,
        contentList = listOf(stubContent(urlBig = link)),
        pageIndex = 0,
    )

    @Test
    fun `ascii2d opens encoded url search in browser`() = runTest {
        val vm = createViewModel()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        vm.processIntent(ImagePagerIntent.FindImage(link, ImageSearchSource.ASCII2D))
        runCurrent()

        assertEquals(ImageSearchUrls.ascii2d(link), assertIs<UiEvent.OpenUrl>(event.await()).url)
    }

    @Test
    fun `google lens uploads image and opens results`() = runTest {
        coEvery { repository.download(link) } returns image
        coEvery { repository.uploadToGoogleLens(image) } returns "https://www.google.com/search?vsrid=1"
        val vm = createViewModel()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        vm.processIntent(ImagePagerIntent.FindImage(link, ImageSearchSource.GOOGLE_LENS))
        runCurrent()

        assertEquals("https://www.google.com/search?vsrid=1", assertIs<UiEvent.OpenUrl>(event.await()).url)
        assertFalse(vm.state.value.isSearchingImage)
    }

    @Test
    fun `google lens falls back to url search when upload fails`() = runTest {
        coEvery { repository.download(link) } returns image
        coEvery { repository.uploadToGoogleLens(image) } throws IOException("blocked")
        val vm = createViewModel()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        vm.processIntent(ImagePagerIntent.FindImage(link, ImageSearchSource.GOOGLE_LENS))
        runCurrent()

        assertEquals(ImageSearchUrls.googleLens(link), assertIs<UiEvent.OpenUrl>(event.await()).url)
    }

    @Test
    fun `yandex uploads image and opens results`() = runTest {
        coEvery { repository.download(link) } returns image
        coEvery { repository.uploadToYandex(image) } returns "https://yandex.ru/images/search?cbir_id=1/id"
        val vm = createViewModel()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        vm.processIntent(ImagePagerIntent.FindImage(link, ImageSearchSource.YANDEX))
        runCurrent()

        assertEquals("https://yandex.ru/images/search?cbir_id=1/id", assertIs<UiEvent.OpenUrl>(event.await()).url)
    }

    @Test
    fun `sauceNao results are shown in dialog`() = runTest {
        val matches = listOf(ImageSearchMatch(92f, listOf("Title", "Название"), "Author", null, "H-Mags"))
        coEvery { repository.download(link) } returns image
        coEvery { repository.uploadToSauceNao(image) } returns matches
        val vm = createViewModel()

        vm.processIntent(ImagePagerIntent.FindImage(link, ImageSearchSource.SAUCENAO))
        runCurrent()

        assertTrue(vm.state.value.showSearchResults)
        assertEquals(matches, vm.state.value.searchResults)
    }

    @Test
    fun `sauceNao falls back to browser when upload is blocked`() = runTest {
        coEvery { repository.download(link) } returns image
        coEvery { repository.uploadToSauceNao(image) } throws IOException("blocked")
        val vm = createViewModel()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        vm.processIntent(ImagePagerIntent.FindImage(link, ImageSearchSource.SAUCENAO))
        runCurrent()

        assertEquals(ImageSearchUrls.sauceNao(link), assertIs<UiEvent.OpenUrl>(event.await()).url)
    }

    @Test
    fun `sharing sends downloaded file with prompt and target package`() = runTest {
        coEvery { repository.download(link) } returns image
        val vm = createViewModel()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        vm.processIntent(ImagePagerIntent.ShareImage(link, ShareTarget.CHATGPT))
        runCurrent()

        val share = assertIs<UiEvent.ShareImage>(event.await())
        assertEquals(image.file.absolutePath, share.path)
        assertEquals("image/jpeg", share.mimeType)
        assertEquals(ShareTarget.CHATGPT.packageName, share.packageName)
        assertEquals("text", share.text)
    }

    @Test
    fun `sharing failure shows toast`() = runTest {
        coEvery { repository.download(link) } throws IOException("no image")
        val vm = createViewModel()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        vm.processIntent(ImagePagerIntent.ShareImage(link, ShareTarget.ANY))
        runCurrent()

        assertIs<UiEvent.ShowToast>(event.await())
        coVerify(exactly = 1) { repository.download(link) }
    }

    @Test
    fun `search in Mihon sends title`() = runTest {
        val vm = createViewModel()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.uiEventFlow.first() }

        vm.processIntent(ImagePagerIntent.SearchMihon("English Title"))
        runCurrent()

        assertEquals("English Title", assertIs<UiEvent.OpenMihon>(event.await()).query)
    }
}
