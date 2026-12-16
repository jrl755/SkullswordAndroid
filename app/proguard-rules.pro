# Preserve GeneratorKind enum constant names persisted as TEXT in Room's history table.
-keep enum com.jrl755.skullsword.ui.GeneratorKind { *; }
-keepclassmembers enum com.jrl755.skullsword.ui.GeneratorKind {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
