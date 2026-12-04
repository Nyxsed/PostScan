package ru.nyxsed.postscan.core.domain.models

// для альбома сохранены идентификаторы его обложки, то есть фотографии
val Content.isSavablePhoto: Boolean
    get() = type == "photo" || type == "album"
