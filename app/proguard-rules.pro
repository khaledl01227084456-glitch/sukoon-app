# Shizuku UserService and AIDL interface
-keep class com.sukoon.appfreezer.engine.ShellUserService { *; }
-keep interface com.sukoon.appfreezer.IShellService { *; }
-keep class com.sukoon.appfreezer.IShellService$Stub { *; }
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**

# Keep AndroidManifest components and Keep annotations
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
-keep public class com.sukoon.appfreezer.engine.ForceStopAccessibilityService { *; }
-keep public class com.sukoon.appfreezer.tile.SukoonTileService { *; }
-keep public class com.sukoon.appfreezer.widget.SukoonWidgetProvider { *; }
-keep public class com.sukoon.appfreezer.SukoonApp { *; }
-keep public class com.sukoon.appfreezer.MainActivity { *; }
