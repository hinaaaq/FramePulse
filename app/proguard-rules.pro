# Keep Shizuku reflection & Binder interfaces intact
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Keep FramePulse entry points, widget receiver, and services
-keep class com.shin.framepulse.FramePulseApp { *; }
-keep class com.shin.framepulse.MainActivity { *; }
-keep class com.shin.framepulse.CrashActivity { *; }
-keep class com.shin.framepulse.OverlayService { *; }
-keep class com.shin.framepulse.FramePulseTileService { *; }
-keep class com.shin.framepulse.FramePulseWidgetProvider { *; }
-keep class com.shin.framepulse.FramePulseWidgetActionReceiver { *; }
