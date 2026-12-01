package ru.nyxsed.postscan.core.domain.models

/**
 * Ошибка VK API с кодом: https://dev.vk.com/ru/reference/errors
 *
 * @param method метод, на котором возникла ошибка, если он известен
 */
class VkApiException(val code: Int, message: String, val method: String? = null) : Exception(message)
