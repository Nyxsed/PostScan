package ru.nyxsed.postscan.core.domain.models

/** Ошибка VK API с кодом: https://dev.vk.com/ru/reference/errors */
class VkApiException(val code: Int, message: String) : Exception(message)
