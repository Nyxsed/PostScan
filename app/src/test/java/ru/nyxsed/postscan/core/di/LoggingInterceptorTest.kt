package ru.nyxsed.postscan.core.di

import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoggingInterceptorTest {

    private val log = StringBuilder()

    // отвечает сам, поэтому запрос не уходит в сеть
    private val client = OkHttpClient.Builder()
        .addInterceptor(createLoggingInterceptor { log.appendLine(it) })
        .addInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("{}".toResponseBody())
                .build()
        }
        .build()

    private fun send(request: Request.Builder) = client.newCall(request.build()).execute().close()

    @Test
    fun `should not log the token from the address`() {
        send(Request.Builder().url("https://api.vk.com/method/wall.get?access_token=secret123&offset=0"))

        assertTrue("wall.get" in log)
        assertFalse("secret123" in log)
    }

    @Test
    fun `should not log the token from a form body`() {
        send(
            Request.Builder()
                .url("https://api.vk.com/method/execute")
                .post(FormBody.Builder().add("access_token", "secret123").build())
        )

        assertTrue("execute" in log)
        assertFalse("secret123" in log)
    }
}
