package ru.nyxsed.postscan.core.data.background

import ru.nyxsed.postscan.core.domain.util.ErrorLog
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Одна запись - одна строка файла, хранятся последние [MAX_ENTRIES].
 *
 * Ошибки диска не прерывают задачу: запись просто пропадёт
 */
class FileErrorLog(
    private val file: File,
    private val currentTime: () -> Long = System::currentTimeMillis,
) : ErrorLog {

    companion object {
        const val MAX_ENTRIES = 100

        // журналом делятся, поэтому токен из адреса запроса в него попасть не должен
        private val TOKEN = Regex("access_token=[^&\\s]+")
    }

    @Synchronized
    override fun add(entry: String) {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(currentTime()))
        val line = "$time | ${entry.replace(TOKEN, "access_token=***").replace('\n', ' ')}"
        try {
            val lines = (readLines() + line).takeLast(MAX_ENTRIES)
            file.parentFile?.mkdirs()
            file.writeText(lines.joinToString(separator = "") { "$it\n" })
        } catch (_: IOException) {
        }
    }

    @Synchronized
    override fun read(): List<String> =
        try {
            readLines().asReversed()
        } catch (_: IOException) {
            emptyList()
        }

    @Synchronized
    override fun clear() {
        file.delete()
    }

    private fun readLines(): List<String> =
        if (file.exists()) file.readLines().filter { it.isNotBlank() } else emptyList()
}
