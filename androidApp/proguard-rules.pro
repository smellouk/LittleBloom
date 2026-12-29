# kotlinx-serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
# SQLCipher
-keep class net.zetetic.database.** { *; }
# Glance and its WorkManager/Room dependencies create these by reflection. Their own rules keep the
# class but not the constructor, which R8 then removes: the app crashes before the first screen.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
