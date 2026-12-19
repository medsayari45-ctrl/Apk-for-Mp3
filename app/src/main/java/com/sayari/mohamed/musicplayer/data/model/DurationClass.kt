package com.sayari.mohamed.musicplayer.data.model

/**
 * تصنيفات طول الأغنية
 * @author SAYARI Mohamed
 */
enum class DurationClass(
    val label: String,
    val range: String,
    val icon: String,
    val min: Long,
    val max: Long
) {
    SHORT("قصيرة", "أقل من 3 دقائق", "⚡", 0L, 180_000L),
    MEDIUM("متوسطة", "من 3 إلى 5 دقائق", "🎧", 180_000L, 300_000L),
    LONG("طويلة", "من 5 إلى 10 دقائق", "🌙", 300_000L, 600_000L),
    EPIC("طويلة جدًا", "أكثر من 10 دقائق", "🎙", 600_000L, Long.MAX_VALUE);

    fun contains(ms: Long) = ms >= min && ms < max
}
