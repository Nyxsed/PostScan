package ru.nyxsed.postscan.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

/**
 * Константы приложения и утилиты для работы с датами
 */
object Constants {
    const val VK_API_VERSION = "5.199"
    const val VK_BASE_URL = "https://api.vk.com/method/"
    const val VK_WALL_URL = "https://vk.com/wall"
    const val VK_URL = "https://vk.com/"
    const val VK_PHOTO_URL = "https://vk.com/photo"

    const val MANGA_SEARCH_ACTION = "eu.kanade.tachiyomi.SEARCH"

    const val YANDEX_SEARCH_URL = "https://yandex.ru/images/search?rpt=imageview&url="
    const val BING_SEARCH_URL = "https://www.bing.com/images/searchbyimage?FORM=IRSBIQ&cbir=sbi&imgurl="
    const val SAUCENAO_SEARCH_URL = "https://saucenao.com/search.php?url="
    const val TINEYE_SEARCH_URL = "https://www.tineye.com/search?url="
    const val IQDB_SEARCH_URL = "https://iqdb.org/?url="
    const val TRACE_SEARCH_URL = "https://trace.moe/?url="

    const val DATE_MASK = "##.##.####"
    const val MIN_YEAR = 1970
    const val MAX_YEAR = 2100

    // uuuu, а не yyyy: строгий режим требует год эры без привязки к эпохе
    private val DATE_INPUT_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("ddMMuuuu", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)

    private val DATE_OUTPUT_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)

    /**
     * Возвращает элемент списка, удовлетворяющий условию, иначе первый элемент списка
     */
    fun <T> List<T>.findOrFirst(predicate: (T) -> Boolean): T =
        find(predicate) ?: first()

    /**
     * Возвращает элемент списка, удовлетворяющий условию, иначе последний элемент списка
     */
    fun <T> List<T>.findOrLast(predicate: (T) -> Boolean): T =
        find(predicate) ?: last()

    /**
     * Проверяет, что строка в формате "ddMMyyyy" - существующая дата
     */
    fun String.isValidDate(): Boolean {
        if (length != 8 || !all { it in '0'..'9' }) return false
        if (substring(4).toInt() !in MIN_YEAR..MAX_YEAR) return false
        return runCatching { LocalDate.parse(this, DATE_INPUT_FORMATTER) }.isSuccess
    }

    /**
     * Преобразует строку формата "ddMMyyyy" в начало этих суток в миллисекундах.
     * Строка должна быть проверена через [isValidDate]
     */
    fun String.toDateLong(): Long =
        parseDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /**
     * Преобразует строку формата "ddMMyyyy" в конец этих суток (23:59:59.999) в миллисекундах.
     * Считается как начало следующих суток минус миллисекунда, поэтому переход на летнее/зимнее время не мешает
     */
    fun String.toDateEndLong(): Long {
        val nextDayStart = parseDate().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return nextDayStart - 1
    }

    /**
     * Преобразует миллисекунды в строку формата "dd.MM.yyyy"
     */
    fun Long.toStringDate(): String {
        val date = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
        return date.format(DATE_OUTPUT_FORMATTER)
    }

    private fun String.parseDate(): LocalDate =
        try {
            LocalDate.parse(this, DATE_INPUT_FORMATTER)
        } catch (e: DateTimeParseException) {
            throw IllegalArgumentException("Invalid date: $this", e)
        }
}
