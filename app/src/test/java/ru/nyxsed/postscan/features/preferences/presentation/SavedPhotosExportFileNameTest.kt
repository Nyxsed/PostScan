package ru.nyxsed.postscan.features.preferences.presentation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class SavedPhotosExportFileNameTest {

    @Test
    fun `file name contains the export date and time`() {
        val now = LocalDateTime.of(2026, 12, 4, 22, 0, 12)

        assertEquals("postscan_data_2026-12-04_22-00-12.json", savedPhotosExportFileName(now))
    }
}
