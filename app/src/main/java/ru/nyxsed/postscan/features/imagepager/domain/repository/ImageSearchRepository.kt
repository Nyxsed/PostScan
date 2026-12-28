package ru.nyxsed.postscan.features.imagepager.domain.repository

import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchMatch
import ru.nyxsed.postscan.features.imagepager.domain.model.SearchImage

interface ImageSearchRepository {
    /** Скачивает картинку в кеш приложения */
    suspend fun download(url: String): SearchImage

    /** Загружает картинку в Google Lens и возвращает ссылку на результаты */
    suspend fun uploadToGoogleLens(image: SearchImage): String

    /** Загружает картинку в Яндекс Картинки и возвращает ссылку на результаты */
    suspend fun uploadToYandex(image: SearchImage): String

    /** Загружает картинку в SauceNAO и возвращает найденные совпадения */
    suspend fun uploadToSauceNao(image: SearchImage): List<ImageSearchMatch>
}
