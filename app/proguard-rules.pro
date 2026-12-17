# 保留 LSPosed 模块入口（仅通过 assets/xposed_init 反射加载）
-keep class com.cooler.control.xposed.XposedInit { *; }
-dontwarn de.robv.android.xposed.**
