# Safe first step: the release build is shrunk (unused code and resources go) but every class and
# member keeps its name, so nothing that is reached by name can break. Obfuscation comes later, in
# steps, once a build on a real phone has proved this one.
-dontobfuscate
-allowaccessmodification

# Everything of ours is kept whole: activities, services, providers, custom views used from XML,
# anything read from resources, and the parcelables.
-keep class com.r3.phone.** { *; }
-keep class com.r3.common.** { *; }

# Debug info goes: no source file names, no line numbers.
-keepattributes Exceptions
-renamesourcefileattribute Source

# Every log line is dropped from the shipped code, along with anything printed to the console.
# Nothing else is assumed to be side-effect free: a string built at runtime must still be built.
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

-dontwarn **
