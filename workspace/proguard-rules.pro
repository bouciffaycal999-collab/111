# Keep Room database, entities, DAOs, and model classes
-keep class com.casaceram.workspace.data.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep entry Activity and FileProvider
-keep class com.casaceram.workspace.MainActivity { *; }
-keep class androidx.core.content.FileProvider { *; }
