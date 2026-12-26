-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class org.reelpeer.app.data.**$$serializer { *; }
-keepclassmembers class org.reelpeer.app.data.** { *** Companion; }

# Media3 loads FFmpeg extension renderer via reflection
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class org.jellyfin.media3.decoder.ffmpeg.** { *; }
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
