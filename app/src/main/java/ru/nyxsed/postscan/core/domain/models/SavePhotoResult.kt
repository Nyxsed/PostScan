package ru.nyxsed.postscan.core.domain.models

enum class SavePhotoResult {
    SAVED,
    ALREADY_SAVED,
    // видео и документы не сохраняются
    NOT_SAVABLE,
}
