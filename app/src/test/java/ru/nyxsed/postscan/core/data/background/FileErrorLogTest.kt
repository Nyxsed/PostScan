package ru.nyxsed.postscan.core.data.background

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FileErrorLogTest {

    @TempDir
    lateinit var directory: File

    private fun log() = FileErrorLog(File(directory, "errors.log"))

    @Test
    fun `keeps only the latest entries, newest first`() {
        repeat(FileErrorLog.MAX_ENTRIES + 2) { log().add("entry $it") }

        val entries = log().read()

        assertEquals(FileErrorLog.MAX_ENTRIES, entries.size)
        assertTrue(entries.first().endsWith("| entry ${FileErrorLog.MAX_ENTRIES + 1}"))
        assertTrue(entries.last().endsWith("| entry 2"))
        log().clear()
        assertEquals(emptyList(), log().read())
    }

    @Test
    fun `writes an entry as one line without the token`() {
        log().add("failed\nhttps://api.vk.com/method/wall.get?access_token=secret&offset=0")

        val entry = log().read().single()

        assertTrue(entry.endsWith("| failed https://api.vk.com/method/wall.get?access_token=***&offset=0"))
    }
}
