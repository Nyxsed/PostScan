package ru.nyxsed.postscan.core.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImageSizeSelectorTest {

    private fun size(type: String, width: Int, height: Int = width * 2 / 3) =
        ImageSize(url = type, width = width, height = height, type = type)

    // порядок как в ответе VK: типы идут не по возрастанию
    private val photo = listOf(
        size("m", 130), size("w", 2560), size("r", 510), size("s", 75),
        size("x", 604), size("y", 807), size("z", 1280),
    )

    private fun select(sizes: List<ImageSize>, target: Int) = ImageSizeSelector.select(sizes, target)?.url

    @Test
    fun `picks moderate copies instead of the original`() {
        assertEquals("m", select(photo, ImageSizeSelector.THUMBNAIL))
        assertEquals("x", select(photo, ImageSizeSelector.PREVIEW))
        assertEquals("z", select(photo, ImageSizeSelector.GALLERY))
    }

    @Test
    fun `falls back to the largest uncropped copy when the target is not available`() {
        val small = listOf(size("x", 604), size("r", 510), size("s", 75))
        assertEquals("x", select(small, ImageSizeSelector.GALLERY))
    }

    @Test
    fun `uses nominal sides when dimensions are unknown`() {
        val old = listOf("w", "s", "z", "x").map { size(it, 0, 0) }
        assertEquals("x", select(old, ImageSizeSelector.PREVIEW))
        assertEquals("z", select(old, ImageSizeSelector.GALLERY))
    }

    @Test
    fun `selects video frames by pixels`() {
        val frames = listOf(130, 4096, 720, 320, 1280).map { ImageSize("$it", it, it * 9 / 16) }
        assertEquals("720", select(frames, ImageSizeSelector.PREVIEW))
        assertEquals("1280", select(frames, ImageSizeSelector.GALLERY))
    }

    @Test
    fun `returns null without urls`() {
        assertNull(ImageSizeSelector.select(emptyList(), ImageSizeSelector.PREVIEW))
    }
}
