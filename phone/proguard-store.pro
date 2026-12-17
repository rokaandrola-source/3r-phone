# The store edition keeps the app's own classes whole and lets the shrinker drop what the
# store build never references - the self-updater above all.
-keep class com.r3.phone.** { *; }
-keep class com.r3.common.G { *; }
-keep class com.r3.common.Loc { *; }
-keep class com.r3.common.AppInfo { *; }
-keep class com.r3.common.Anim { *; }
-dontwarn **
