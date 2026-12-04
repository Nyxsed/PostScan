package ru.nyxsed.postscan.features.posts.domain.autodelete

/** За какое время измеряется скорость прокрутки */
private const val SPEED_WINDOW_MS = 300L

/** Сколько экранов можно пролистать за это время */
private const val MAX_SCREENS_PER_WINDOW = 2f

/** Перерыв между шагами, после которого начинается новая прокрутка */
private const val SCROLL_PAUSE_MS = 200L

/**
 * Определяет слишком быструю прокрутку, при которой посты не успевают просмотреть.
 * Сработавшая блокировка держится и пока список замедляется по инерции: снимается она,
 * только когда пользователь начинает листать заново или медленно ведёт пальцем
 */
class ScrollSpeedGuard {
    private class Step(val timeMs: Long, val distance: Float)

    private val steps = ArrayDeque<Step>()
    private var lastStepMs: Long? = null

    var isBlocked = false
        private set

    /**
     * Учитывает один шаг прокрутки вперёд
     *
     * @param distance на сколько пикселей сдвинулся список
     * @param screenHeight высота видимой части списка в пикселях
     * @param isDrag true - список двигают пальцем, false - он едет по инерции
     * @return true, если удалять сейчас нельзя
     */
    fun onScroll(timeMs: Long, distance: Float, screenHeight: Int, isDrag: Boolean): Boolean {
        val isNewScroll = lastStepMs.let { it == null || timeMs - it > SCROLL_PAUSE_MS }
        lastStepMs = timeMs
        if (isNewScroll) steps.clear()

        steps.addLast(Step(timeMs, distance))
        while (timeMs - steps.first().timeMs > SPEED_WINDOW_MS) steps.removeFirst()

        val isTooFast = steps.sumOf { it.distance.toDouble() } > screenHeight * MAX_SCREENS_PER_WINDOW
        if (isTooFast) {
            isBlocked = true
        } else if (isNewScroll || isDrag) {
            isBlocked = false
        }
        return isBlocked
    }
}
