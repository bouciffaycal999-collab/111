# ProGuard / R8 rules for standalone Clients Crédit app
-keep class com.casaceram.clients.data.** { *; }
-keep class com.casaceram.clients.MainActivity { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.core.content.FileProvider { *; }
-dontwarn kotlinx.coroutines.**
