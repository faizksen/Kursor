package dev.faizksen.kursor.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dev.faizksen.kursor.domain.WidgetRefresher

internal class WidgetRefresherImpl(private val context: Context) : WidgetRefresher {
    override suspend fun refresh() {
        KursorWidget().updateAll(context)
    }
}
