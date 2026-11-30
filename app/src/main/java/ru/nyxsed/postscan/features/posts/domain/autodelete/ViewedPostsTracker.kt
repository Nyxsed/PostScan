package ru.nyxsed.postscan.features.posts.domain.autodelete

import ru.nyxsed.postscan.core.domain.models.Post
import java.util.TreeSet

/** Сколько пролистанных постов остаётся позади, прежде чем самый дальний удаляется */
const val KEEP_VIEWED_POSTS = 7

/** Пост на экране и его номер в списке */
data class VisiblePost(val index: Int, val post: Post)

/**
 * Состояние списка в один момент прокрутки
 *
 * @param totalCount количество элементов в списке
 * @param firstIndex номер верхнего элемента на экране
 * @param posts загруженные посты на экране, сверху вниз
 */
data class ViewportSnapshot(
    val totalCount: Int,
    val firstIndex: Int,
    val posts: List<VisiblePost>,
)

/** Пост с названием, по которому пользователь переходит в Mihon: в тексте или в названии альбома */
val Post.hasSearchText: Boolean
    get() = contentText.isNotBlank() || content.any { it.type == "album" && it.title.isNotBlank() }

/**
 * Запоминает посты, которые пользователь сам пролистал вверх, и решает, какие из них пора удалить.
 * Посты, уже стоявшие выше экрана до начала слежения, не учитываются
 */
class ViewedPostsTracker(
    ascending: Boolean,
    private val keepBehind: Int = KEEP_VIEWED_POSTS,
) {
    // порядок совпадает с порядком ленты в базе
    private val feedOrder: Comparator<Post> =
        compareBy<Post>({ it.publicationDate }, { it.ownerId }, { it.postId })
            .let { if (ascending) it else it.reversed() }

    // пролистанные посты, первым - самый дальний от экрана
    private val passed = TreeSet(feedOrder)

    /** Забывает пролистанные посты: они не будут удалены, пока их не пролистают снова */
    fun reset() {
        passed.clear()
    }

    /**
     * Обрабатывает один шаг прокрутки пользователем
     *
     * @param before список до сдвига
     * @param after список после сдвига
     * @return посты, которые нужно удалить
     */
    fun onScrolled(before: ViewportSnapshot, after: ViewportSnapshot): List<Post> {
        // во время шага изменились данные: номера постов сравнивать нельзя
        if (before.totalCount != after.totalCount) return emptyList()
        val top = after.posts.firstOrNull()?.post ?: return emptyList()

        before.posts
            .filter { it.index < after.firstIndex }
            .forEach { passed.add(it.post) }

        // позади остаются только посты выше экрана: пользователь мог вернуться назад
        // или список прокрутился в начало без его участия
        passed.removeAll { feedOrder.compare(it, top) >= 0 }

        val toDelete = mutableListOf<Post>()
        while (passed.size > keepBehind) {
            val post = passed.pollFirst() ?: break
            // пост с текстом остаётся, но тоже считается пролистанным
            if (!post.hasSearchText) toDelete.add(post)
        }
        return toDelete
    }
}
