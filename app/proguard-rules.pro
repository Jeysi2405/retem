# Room entities, DAOs, and Database implementations
-keep class com.retem.app.data.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# OCR and Updater data models
-keep class com.retem.app.ocr.MeterScanResult { *; }
-keep class com.retem.app.ocr.LearnedReceiptResult { *; }
-keep class com.retem.app.updater.AppUpdateInfo { *; }

# Keep AndroidViewModel constructor used by ViewModelProvider
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}

# ML Kit / CameraX / OkHttp optional reflection warnings
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn java.lang.invoke.StringConcatFactory
