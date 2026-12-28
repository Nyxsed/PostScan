package ru.nyxsed.postscan.features.imagepager.domain

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ImageSearchUrlsTest {

    private val image = "https://vk.com/img?a=1&b=2"

    @Test
    fun `ascii2d encodes image url into path without plus signs`() {
        assertEquals(
            "https://ascii2d.net/search/url/https%3A%2F%2Fvk.com%2Fimg%3Fa%3D1%26b%3D2",
            ImageSearchUrls.ascii2d(image),
        )
    }

    @Test
    fun `yandex encodes image url into query`() {
        assertEquals(
            "https://yandex.ru/images/search?rpt=imageview&url=https%3A%2F%2Fvk.com%2Fimg%3Fa%3D1%26b%3D2",
            ImageSearchUrls.yandex(image),
        )
    }

    @Test
    fun `saucenao encodes image url into query`() {
        assertEquals(
            "https://saucenao.com/search.php?url=https%3A%2F%2Fvk.com%2Fimg%3Fa%3D1%26b%3D2",
            ImageSearchUrls.sauceNao(image),
        )
    }

    @Test
    fun `google lens fallback encodes image url into query`() {
        assertEquals(
            "https://lens.google.com/uploadbyurl?url=https%3A%2F%2Fvk.com%2Fimg%3Fa%3D1%26b%3D2",
            ImageSearchUrls.googleLens(image),
        )
    }
}
