# The Key has no reflection-based libraries, so R8 can shrink aggressively.
-repackageclasses ''
-allowaccessmodification
-overloadaggressively
# Keep stack traces readable in crash reports shared by users.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute TK
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
