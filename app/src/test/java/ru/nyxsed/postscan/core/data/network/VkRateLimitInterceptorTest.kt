package ru.nyxsed.postscan.core.data.network

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Test
import java.util.Collections
import kotlin.concurrent.thread
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VkRateLimitInterceptorTest {

    private val interval = VkRateLimitInterceptor.MIN_INTERVAL_MS

    /** Клиент сам отвечает на запросы и запоминает, когда каждый был отправлен */
    private fun client(
        interceptor: VkRateLimitInterceptor,
        time: () -> Long,
        sent: MutableList<Long>,
    ) = OkHttpClient.Builder()
        .addInterceptor(interceptor)
        .addInterceptor { chain ->
            sent.add(time())
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("{}".toResponseBody())
                .build()
        }
        .build()

    private fun OkHttpClient.send() =
        newCall(Request.Builder().url("https://api.vk.com/method/wall.get").build()).execute().close()

    @Test
    fun `should space requests and not delay a late one`() {
        var millis = 0L
        val sent = mutableListOf<Long>()
        val interceptor = VkRateLimitInterceptor(nanoTime = { millis * 1_000_000 }, sleep = { millis += it })
        val client = client(interceptor, { millis }, sent)

        repeat(3) { client.send() }
        millis += 5_000
        client.send()

        assertEquals(listOf(0, interval, 2 * interval, 2 * interval + 5_000), sent)
    }

    @Test
    fun `should space simultaneous requests`() {
        val sent = Collections.synchronizedList(mutableListOf<Long>())
        val time = { System.nanoTime() / 1_000_000 }
        val client = client(VkRateLimitInterceptor(), time, sent)

        List(4) { thread { client.send() } }.forEach { it.join() }

        val gaps = sent.sorted().zipWithNext { first, second -> second - first }
        assertEquals(3, gaps.size)
        // несколько миллисекунд могут теряться между разрешением отправки и замером
        assertTrue(gaps.all { it >= interval - 20 }, "gaps: $gaps")
    }
}
