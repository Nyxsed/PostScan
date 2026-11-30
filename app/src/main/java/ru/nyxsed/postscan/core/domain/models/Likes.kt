package ru.nyxsed.postscan.core.domain.models

/** Объект, лайк на котором проверяется методом likes.isLiked */
data class LikeTarget(
    val type: String,
    val ownerId: Long,
    val itemId: Long,
)

/**
 * Ответ на пачку проверок
 *
 * @param liked по порядку объектов; null - проверить этот объект не удалось
 * @param errorCodes коды ошибок вызовов внутри пачки
 */
data class LikesBatch(
    val liked: List<Boolean?>,
    val errorCodes: List<Int>,
)
