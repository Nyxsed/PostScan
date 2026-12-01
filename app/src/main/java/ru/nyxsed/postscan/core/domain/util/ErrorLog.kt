package ru.nyxsed.postscan.core.domain.util

/** Журнал ошибок фоновых задач: по нему причину можно узнать и после того, как итог задачи закрыт */
interface ErrorLog {
    fun add(entry: String)

    /** @return записи, новые сверху */
    fun read(): List<String>

    fun clear()
}
