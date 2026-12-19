# Readable crash reports
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature
-renamesourcefileattribute SourceFile

# youtubedl-android (yt-dlp wrapper, uses reflection/JSON mapping)
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-dontwarn com.fasterxml.jackson.**
-dontwarn java.beans.**
-dontwarn javax.lang.model.**
-dontwarn org.apache.commons.io.**

# Media3 services declared in the manifest
-keep class com.sayari.mohamed.musicplayer.player.MusicService { *; }
-keep class com.sayari.mohamed.musicplayer.youtube.YoutubeAudioService { *; }
-keep class com.sayari.mohamed.musicplayer.player.widget.PlayerWidget { *; }
