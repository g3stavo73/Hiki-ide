# Hiki application ProGuard rules.
# Keep the JNI bridge surface once the native library is packaged with the app.
-keep class dev.hiki.ide.data.** { *; }
