package com.sayari.mohamed.musicplayer.data.model

/**
 * إعدادات المعادل الصوتي: منحنى لكل نمط (بالديسيبل)
 * @author SAYARI Mohamed
 */
object Fx {
    val presets: List<Pair<String, IntArray>> = listOf(
        "عادي" to intArrayOf(0, 0, 0, 0, 0),
        "روك" to intArrayOf(5, 3, -1, 3, 5),
        "بوب" to intArrayOf(-1, 2, 4, 2, -1),
        "صوت بشري" to intArrayOf(-2, 0, 4, 3, 1),
        "جاز" to intArrayOf(3, 1, -2, 1, 4),
        "كلاسيك" to intArrayOf(4, 2, -1, 2, 4),
        "هيب هوب" to intArrayOf(6, 4, 0, 1, 3),
        "إلكتروني" to intArrayOf(5, 3, 0, 2, 5)
    )
}
