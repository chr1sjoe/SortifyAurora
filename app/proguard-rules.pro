-keep class * extends androidx.room.RoomDatabase
-keep class com.sortify.aurora.data.** { *; }

-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.sortify.aurora.automation.AutomationWorker { <init>(...); }

-keep class com.sortify.aurora.MainActivity { <init>(); }
