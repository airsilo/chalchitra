# Preserve JNI entry points for dev.jdtech.mpv.MPVLib / libmpv.so
-keep class dev.jdtech.mpv.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# Preserve Media3 FFmpeg audio extension loaded via reflection by DefaultRenderersFactory
-keep class androidx.media3.decoder.ffmpeg.** { *; }

# Keep Kotlin metadata minimally intact for Compose stability
-dontwarn java.lang.instrument.**
