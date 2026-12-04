package ru.nyxsed.postscan.features.preferences.presentation

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val EXPORT_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")

/**
 * Имя файла выгрузки с временем экспорта: postscan_data_2026-12-04_22-00-12.json.
 *
 * Двоеточия не используются: часть файловых систем и провайдеров SAF их не принимает.
 */
internal fun savedPhotosExportFileName(now: LocalDateTime = LocalDateTime.now()): String =
    "postscan_data_${now.format(EXPORT_TIME_FORMAT)}.json"
