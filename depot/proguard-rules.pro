# ProGuard / R8 rules for standalone Dépôt Caisse app
-keep class com.casaceram.depot.data.** { *; }
-keep class com.casaceram.depot.MainActivity { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.core.content.FileProvider { *; }
-dontwarn kotlinx.coroutines.**
