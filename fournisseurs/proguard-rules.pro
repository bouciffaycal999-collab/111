# ProGuard / R8 rules for standalone Fournisseurs app
-keep class com.casaceram.fournisseurs.data.** { *; }
-keep class com.casaceram.fournisseurs.MainActivity { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.core.content.FileProvider { *; }
-dontwarn kotlinx.coroutines.**
