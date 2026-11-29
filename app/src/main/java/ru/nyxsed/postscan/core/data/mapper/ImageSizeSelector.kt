package ru.nyxsed.postscan.core.data.mapper

/** Копия изображения из ответа VK; [type] есть только у фото и документов */
data class ImageSize(
    val url: String,
    val width: Int,
    val height: Int,
    val type: String = "",
)

/**
 * Выбор копии изображения подходящего размера.
 * VK не гарантирует ни порядок копий, ни наличие всех типов, поэтому выбор идёт по размеру в пикселях.
 */
object ImageSizeSelector {
    /** Миниатюры в галерее */
    const val THUMBNAIL = 130

    /** Картинки в ленте */
    const val PREVIEW = 600

    /** Полноэкранный просмотр: хорошее качество, но не оригинал */
    const val GALLERY = 1000

    // при соотношении сторон больше 3:2 эти копии обрезаны
    private val CROPPED_TYPES = setOf("o", "p", "q", "r")

    // у фото, загруженных до 2012 года, width и height равны 0
    private val NOMINAL_SIDES = mapOf(
        "s" to 75, "m" to 130, "o" to 130, "p" to 200, "q" to 320,
        "r" to 510, "x" to 604, "y" to 807, "z" to 1080, "w" to 2560,
    )

    /** Наименьшая копия не меньше [targetSide] по длинной стороне, а если таких нет - наибольшая */
    fun select(sizes: List<ImageSize>, targetSide: Int): ImageSize? {
        val available = sizes.filter { it.url.isNotEmpty() }
        val candidates = available.filter { it.type !in CROPPED_TYPES }.ifEmpty { available }
        return candidates.filter { it.longSide() >= targetSide }.minByOrNull { it.longSide() }
            ?: candidates.maxByOrNull { it.longSide() }
    }

    private fun ImageSize.longSide(): Int =
        maxOf(width, height).takeIf { it > 0 } ?: NOMINAL_SIDES[type] ?: 0
}
