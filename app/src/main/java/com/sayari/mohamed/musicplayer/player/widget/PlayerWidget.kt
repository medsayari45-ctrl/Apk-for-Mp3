package com.sayari.mohamed.musicplayer.player.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.KeyEvent
import android.widget.RemoteViews
import com.sayari.mohamed.musicplayer.MainActivity
import com.sayari.mohamed.musicplayer.R
import com.sayari.mohamed.musicplayer.player.MusicService

class PlayerWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) mgr.updateAppWidget(id, views(ctx))
    }

    companion object {
        private const val PREFS = "widget"

        fun push(ctx: Context, title: String, artist: String, playing: Boolean) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("title", title).putString("artist", artist)
                .putBoolean("playing", playing).apply()
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(
                ComponentName(ctx, PlayerWidget::class.java))
            if (ids.isNotEmpty()) mgr.updateAppWidget(ids, views(ctx))
        }

        private fun views(ctx: Context): RemoteViews {
            val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val title = sp.getString("title", "")?.ifEmpty { null } ?: "SAYARI_MP3"
            val rv = RemoteViews(ctx.packageName, R.layout.widget_player)
            rv.setTextViewText(R.id.w_title, title)
            rv.setTextViewText(R.id.w_artist, sp.getString("artist", "") ?: "")
            rv.setImageViewResource(R.id.w_play,
                if (sp.getBoolean("playing", false)) R.drawable.pause
                else R.drawable.play)
            rv.setOnClickPendingIntent(R.id.w_prev,
                media(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS, 11))
            rv.setOnClickPendingIntent(R.id.w_play,
                media(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 12))
            rv.setOnClickPendingIntent(R.id.w_next,
                media(ctx, KeyEvent.KEYCODE_MEDIA_NEXT, 13))
            rv.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(
                ctx, 10, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE))
            return rv
        }

        private fun media(ctx: Context, key: Int, code: Int): PendingIntent {
            val i = Intent(Intent.ACTION_MEDIA_BUTTON)
                .setComponent(ComponentName(ctx, MusicService::class.java))
                .putExtra(Intent.EXTRA_KEY_EVENT,
                    KeyEvent(KeyEvent.ACTION_DOWN, key))
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            return if (Build.VERSION.SDK_INT >= 26)
                PendingIntent.getForegroundService(ctx, code, i, flags)
            else PendingIntent.getService(ctx, code, i, flags)
        }
    }
}
