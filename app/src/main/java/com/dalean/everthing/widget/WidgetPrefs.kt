package com.dalean.everthing.widget

import android.content.Context

object WidgetPrefs {
    private const val PREFS_NAME = "everthing_widget_bindings"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun bindItem(context: Context, appWidgetId: Int, itemId: Long) {
        prefs(context).edit().putLong("checkin_$appWidgetId", itemId).commit()
    }

    fun getBoundItemId(context: Context, appWidgetId: Int): Long? {
        val value = prefs(context).getLong("checkin_$appWidgetId", -1L)
        return if (value > 0L) value else null
    }

    fun removeBinding(context: Context, appWidgetId: Int) {
        prefs(context).edit().remove("checkin_$appWidgetId").apply()
    }
}
