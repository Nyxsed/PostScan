package ru.nyxsed.postscan.features.posts.domain.autodelete

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SCREEN = 2000
private const val FRAME = 16L

class ScrollSpeedGuardTest {

    private val guard = ScrollSpeedGuard()
    private var time = 0L

    /** Прокручивает [frames] кадров по [distance] пикселей */
    private fun scroll(frames: Int, distance: Float, isDrag: Boolean = true): List<Boolean> =
        List(frames) {
            time += FRAME
            guard.onScroll(time, distance, SCREEN, isDrag)
        }

    @Test
    fun `slow scroll is allowed`() {
        assertTrue(scroll(frames = 200, distance = 40f).none { it })
    }

    /** Порог - два экрана за окно измерения: полтора экрана ещё удаляют посты */
    @Test
    fun `scroll of one and a half screens per window is allowed`() {
        assertTrue(scroll(frames = 15, distance = 200f, isDrag = false).none { it })
    }

    @Test
    fun `fast scroll is blocked`() {
        assertTrue(scroll(frames = 15, distance = 400f, isDrag = false).last())
    }

    @Test
    fun `stays blocked while fling slows down`() {
        scroll(frames = 15, distance = 400f, isDrag = false)

        assertTrue(scroll(frames = 100, distance = 10f, isDrag = false).all { it })
    }

    @Test
    fun `new scroll after a pause is allowed`() {
        scroll(frames = 15, distance = 400f, isDrag = false)
        time += 500

        assertFalse(scroll(frames = 1, distance = 20f).single())
    }

    @Test
    fun `slow drag releases the block without a pause`() {
        scroll(frames = 15, distance = 400f, isDrag = false)

        assertFalse(scroll(frames = 30, distance = 20f).last())
    }
}
