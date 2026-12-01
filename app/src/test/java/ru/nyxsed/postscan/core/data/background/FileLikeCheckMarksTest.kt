package ru.nyxsed.postscan.core.data.background

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertEquals

class FileLikeCheckMarksTest {

    @TempDir
    lateinit var directory: File

    private var now = 1_000L

    private fun marks() = FileLikeCheckMarks(File(directory, "marks")) { now }

    @Test
    fun `keeps marks of every group until cleared`() {
        marks().add(1, listOf("a", "b"))
        marks().add(1, listOf("c"))
        marks().add(2, listOf("d"))

        assertEquals(setOf("a", "b", "c"), marks().read(1))
        marks().clear(1)
        assertEquals(emptySet(), marks().read(1))
        assertEquals(setOf("d"), marks().read(2))
    }

    @Test
    fun `forgets marks when their lifetime since the first one is over`() {
        marks().add(1, listOf("a"))
        now += FileLikeCheckMarks.LIFETIME_MS - 1
        marks().add(1, listOf("b"))
        assertEquals(setOf("a", "b"), marks().read(1))

        now += 1
        assertEquals(emptySet(), marks().read(1))

        marks().add(1, listOf("c"))
        assertEquals(setOf("c"), marks().read(1))
    }

    @Test
    fun `ignores a line that was not written completely`() {
        marks().add(1, listOf("a"))
        File(directory, "marks/1").appendText("wall:-1_12")

        assertEquals(setOf("a"), marks().read(1))
    }
}
