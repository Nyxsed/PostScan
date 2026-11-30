package ru.nyxsed.postscan.core.data.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Не даёт запросам к VK API уходить чаще разрешённого: ключу пользователя доступно
 * 3 запроса в секунду (https://dev.vk.com/ru/api/api-requests).
 *
 * Ограничение общее для всех запросов клиента, поэтому одновременные загрузка постов,
 * проверка лайков и открытые экраны вместе не превышают лимит
 */
class VkRateLimitInterceptor(
    private val nanoTime: () -> Long = System::nanoTime,
    private val sleep: (Long) -> Unit = Thread::sleep,
) : Interceptor {

    companion object {
        /** Пауза между началом запросов. 400 мс вместо 333 - запас на неравномерность сети */
        const val MIN_INTERVAL_MS = 400L

        // ожидание разбито на части, чтобы отменённый запрос не ждал своей очереди
        private const val MAX_SLEEP_MS = 50L
        private const val NANOS_IN_MS = 1_000_000L
    }

    private var lastStart: Long? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        while (true) {
            if (chain.call().isCanceled()) throw IOException("Canceled")
            val wait = tryStart()
            if (wait == 0L) break
            try {
                sleep(wait.coerceAtMost(MAX_SLEEP_MS))
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("Interrupted while waiting for the request limit", e)
            }
        }
        return chain.proceed(chain.request())
    }

    /**
     * Очередь занимается только в момент отправки, поэтому отменённые запросы её не расходуют
     *
     * @return 0, если запрос можно отправлять, иначе сколько миллисекунд ещё ждать
     */
    @Synchronized
    private fun tryStart(): Long {
        val now = nanoTime()
        val passed = lastStart?.let { (now - it) / NANOS_IN_MS } ?: MIN_INTERVAL_MS
        if (passed >= MIN_INTERVAL_MS) {
            lastStart = now
            return 0
        }
        return MIN_INTERVAL_MS - passed
    }
}
