package dev.faizksen.kursor.domain

fun interface WidgetRefresher {
    suspend fun refresh()
}
