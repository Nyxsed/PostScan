package ru.nyxsed.postscan.features.imagepager.domain

import java.net.URLEncoder

/**
 * Ссылки на поиск по картинке по её адресу.
 * Используются как быстрый путь и как запасной вариант, если загрузка файла не удалась
 */
object ImageSearchUrls {
    private const val ENCODING = "UTF-8"

    fun googleLens(imageUrl: String): String =
        "https://lens.google.com/uploadbyurl?url=${encode(imageUrl)}"

    fun yandex(imageUrl: String): String =
        "https://yandex.ru/images/search?rpt=imageview&url=${encode(imageUrl)}"

    fun sauceNao(imageUrl: String): String =
        "https://saucenao.com/search.php?url=${encode(imageUrl)}"

    // ascii2d принимает адрес картинки в пути, поэтому пробелы должны быть %20, а не +
    fun ascii2d(imageUrl: String): String =
        "https://ascii2d.net/search/url/${encode(imageUrl)}"

    private fun encode(value: String): String =
        URLEncoder.encode(value, ENCODING).replace("+", "%20")
}
