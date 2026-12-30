-keepattributes Signature
-keepattributes *Annotation*
-keep class com.mockmate.ai.data.remote.dto.** { *; }
-keep class com.mockmate.ai.domain.model.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn com.tom_roush.pdfbox.**
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
