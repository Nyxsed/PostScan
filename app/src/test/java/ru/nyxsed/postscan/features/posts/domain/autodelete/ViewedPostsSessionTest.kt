package ru.nyxsed.postscan.features.posts.domain.autodelete

import org.junit.jupiter.api.Test
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class ViewedPostsSessionTest {

    private val session = ViewedPostsSession()

    private fun tracker(groupId: Long = 0, ascending: Boolean = true, kept: Set<Long> = emptySet()) =
        session.tracker(groupId, ascending, kept)

    @Test
    fun `returning to the same tab keeps viewed posts`() {
        val first = tracker()

        // так экран сообщает о вкладке после возврата с просмотра картинки
        session.onTabShown(0)

        assertSame(first, tracker())
    }

    @Test
    fun `visiting another tab starts over even without scrolling there`() {
        val first = tracker()

        session.onTabShown(5)
        session.onTabShown(0)

        assertNotSame(first, tracker())
    }

    @Test
    fun `other sorting or kept groups start over`() {
        val first = tracker()
        val descending = tracker(ascending = false)

        assertNotSame(first, descending)
        assertNotSame(descending, tracker(ascending = false, kept = setOf(1L)))
    }

    @Test
    fun `clear starts over`() {
        val first = tracker()

        session.clear()

        assertNotSame(first, tracker())
    }
}
