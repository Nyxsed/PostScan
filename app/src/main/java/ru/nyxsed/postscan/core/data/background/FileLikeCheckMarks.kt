package ru.nyxsed.postscan.core.data.background

import ru.nyxsed.postscan.core.domain.util.LikeCheckMarks
import java.io.File
import java.io.IOException

/**
 * Отметки каждой группы лежат в своём файле: в первой строке время первой отметки, дальше сами отметки.
 * Отметок бывают тысячи, а файл можно дописывать, не переписывая целиком.
 *
 * Ошибки диска не прерывают проверку: без отметок она просто начнётся заново
 */
class FileLikeCheckMarks(
    private val directory: File,
    private val currentTime: () -> Long = System::currentTimeMillis,
) : LikeCheckMarks {

    companion object {
        /**
         * Позже отметки сбрасываются: на проверенном могли появиться новые лайки.
         * Срок большой, потому что из-за лимитов VK полная проверка может растянуться на несколько дней
         */
        const val LIFETIME_MS = 7 * 24 * 60 * 60 * 1000L
    }

    override fun read(groupId: Long): Set<String> =
        readActualLines(file(groupId))?.drop(1)?.toSet().orEmpty()

    override fun add(groupId: Long, marks: Collection<String>) {
        if (marks.isEmpty()) return
        val file = file(groupId)
        val text = marks.joinToString(separator = "") { "$it\n" }
        try {
            if (readActualLines(file) == null) {
                directory.mkdirs()
                file.writeText("${currentTime()}\n$text")
            } else {
                file.appendText(text)
            }
        } catch (_: IOException) {
        }
    }

    override fun clear(groupId: Long) {
        file(groupId).delete()
    }

    private fun file(groupId: Long) = File(directory, groupId.toString())

    /** @return null, если отметок нет или они устарели */
    private fun readActualLines(file: File): List<String>? {
        val text = try {
            if (!file.exists()) return null
            file.readText()
        } catch (_: IOException) {
            return null
        }
        // строка без перевода в конце записана не полностью
        val lines = text.split('\n').dropLast(1)
        val startedAt = lines.firstOrNull()?.toLongOrNull()
        if (startedAt == null || currentTime() - startedAt !in 0 until LIFETIME_MS) {
            file.delete()
            return null
        }
        return lines
    }
}
