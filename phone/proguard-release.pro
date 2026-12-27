# The release build is shrunk and renamed: nothing in this app is reached by name, so no class of
# ours is kept. What the framework looks up by name (activities, services, receivers, the
# FileProvider) is kept by the Android Gradle plugin from the manifest, not by a rule here.
-allowaccessmodification
-repackageclasses ''
-overloadaggressively

# Debug info goes: no source file names, no line numbers, and one made-up source name for whatever
# the runtime still asks for.
-keepattributes Exceptions
-renamesourcefileattribute Source

# Every log line is dropped from the shipped code, along with anything printed to the console.
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
    public static *** wtf(...);
}
-assumenosideeffects class java.io.PrintStream {
    public void print(...);
    public void println(...);
}
-assumenosideeffects class java.lang.StringBuilder {
    public java.lang.StringBuilder append(...);
}

-dontwarn **
