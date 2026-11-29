# Release builds run R8 in full mode.
# kotlinx.serialization ships consumer rules for the generated serializers.
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
