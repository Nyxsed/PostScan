package ru.nyxsed.postscan.features.posts.domain.autodelete

/**
 * Хранит пролистанные посты открытой вкладки. Живёт дольше экрана: после просмотра картинки
 * или комментариев счёт продолжается. Переход на другую вкладку начинает его заново
 */
class ViewedPostsSession {
    private data class Key(val groupId: Long, val ascending: Boolean, val keptGroupIds: Set<Long>)

    private var key: Key? = null
    private var tracker: ViewedPostsTracker? = null

    /** Трекер вкладки: прежний, пока не изменились вкладка, сортировка и сохраняемые группы */
    fun tracker(groupId: Long, ascending: Boolean, keptGroupIds: Set<Long>): ViewedPostsTracker {
        val newKey = Key(groupId, ascending, keptGroupIds)
        tracker?.let { if (key == newKey) return it }
        return ViewedPostsTracker(ascending, keptGroupIds).also {
            key = newKey
            tracker = it
        }
    }

    /** Вызывается, когда на экране оказалась вкладка [groupId] */
    fun onTabShown(groupId: Long) {
        if (key?.groupId != groupId) clear()
    }

    /** Забывает все пролистанные посты */
    fun clear() {
        key = null
        tracker = null
    }
}
