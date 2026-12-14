-keepattributes Synthetic,Signature,*Annotation*,EnclosingMethod,InnerClasses

-keep class com.fasterxml.jackson.** {*; }
-keep class com.networknt.schema.** { *; }

-dontwarn org.jcodings.**
-dontwarn org.joni.**
-dontwarn com.fasterxml.jackson.databind.**

# jackson-module-kotlin reads the Kotlin metadata of the layout classes via kotlin-reflect. R8 cannot rewrite
# metadata of newer Kotlin versions, so the arrow types referenced there must keep their original names.
-keepnames class arrow.core.**

-keep class inc.flide.vim8.ime.layout.** { *; }

-keep class ch.qos.logback.** { *; }
-keepclassmembers class ch.qos.logback.classic.pattern.* { <init>(); }
-keepclassmembers class ch.qos.logback.** { *; }
-keepclassmembers class org.slf4j.impl.** { *; }
-dontwarn ch.qos.logback.core.net.*
-keep class kotlin.Metadata { *; }
-keep class kotlin.reflect.** { *; }

-keep class inc.flide.vim8.R
-keep class inc.flide.vim8.R$* {
    <fields>;
}