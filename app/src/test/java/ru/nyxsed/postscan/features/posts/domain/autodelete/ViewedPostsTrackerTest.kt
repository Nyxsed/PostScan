package ru.nyxsed.postscan.features.posts.domain.autodelete

import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.Post
import kotlin.test.assertEquals

class ViewedPostsTrackerTest {

    private fun post(number: Int, text: String = "", content: List<Content> = emptyList()) = Post(
        postId = number.toLong(),
        ownerId = -1,
        ownerName = "group",
        ownerImageUrl = "",
        publicationDate = number.toLong(),
        contentText = text,
        content = content,
        isLiked = false,
        haveReposts = false,
    )

    private val feed = (0 until 30).map { post(it) }

    /** На экране два поста, начиная с [first] */
    private fun viewport(first: Int, posts: List<Post> = feed) = ViewportSnapshot(
        totalCount = posts.size,
        firstIndex = first,
        posts = (first..first + 1).map { VisiblePost(it, posts[it]) },
    )

    private fun ViewedPostsTracker.scroll(from: Int, to: Int, posts: List<Post> = feed): List<Long> {
        val steps = if (to >= from) (from..to) else (from downTo to)
        return steps.zipWithNext().flatMap { (a, b) ->
            onScrolled(viewport(a, posts), viewport(b, posts)).map { it.postId }
        }
    }

    private fun tracker(ascending: Boolean = true) = ViewedPostsTracker(ascending, keepBehind = 3)

    @Test
    fun `deletes only posts left far behind`() {
        val tracker = tracker()

        assertEquals(emptyList(), tracker.scroll(0, 3))
        assertEquals(listOf(0L, 1L), tracker.scroll(3, 5))
    }

    @Test
    fun `posts above the starting position are not touched`() {
        assertEquals(listOf(10L), tracker().scroll(10, 14))
    }

    @Test
    fun `scrolling back deletes nothing and forgets revealed posts`() {
        val tracker = tracker()
        tracker.scroll(0, 3)

        assertEquals(emptyList(), tracker.scroll(3, 0))
        assertEquals(emptyList(), tracker.scroll(0, 3))
    }

    @Test
    fun `jump to the top without user does not delete posts ahead`() {
        val tracker = tracker()
        tracker.scroll(10, 13)

        // список переместили программно, пользователь листает уже сначала
        assertEquals(listOf(0L), tracker.scroll(0, 4))
    }

    @Test
    fun `step during data change is ignored`() {
        val tracker = tracker(ascending = true)
        val shorter = feed.dropLast(1)

        val deleted = tracker.onScrolled(viewport(0), viewport(10, shorter))

        assertEquals(emptyList(), deleted)
    }

    @Test
    fun `posts with search text are kept but counted`() {
        val album = Content(contentId = 1, ownerId = -1, type = "album", urlSmall = "", urlMedium = "", urlBig = "", title = "Title")
        val posts = feed.toMutableList().apply {
            this[0] = post(0, text = "Title")
            this[1] = post(1, content = listOf(album))
            this[2] = post(2, text = "  \n")
        }

        assertEquals(listOf(2L), tracker().scroll(0, 6, posts))
    }

    @Test
    fun `works with descending order`() {
        assertEquals(listOf(29L, 28L), tracker(ascending = false).scroll(0, 5, feed.reversed()))
    }
}
