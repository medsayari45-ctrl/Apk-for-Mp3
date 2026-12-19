package com.sayari.mohamed.musicplayer.data.model

/**
 * رابط YouTube محفوظ في السجل (فيديو أو قائمة تشغيل)
 * @author SAYARI Mohamed
 */
data class YtLink(
    val list: Boolean,
    val id: String,
    val title: String,
    val count: Int = 1
)
