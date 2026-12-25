# O código da app é público: mantém-se inteiro, e o R8 reduz apenas as bibliotecas.
# (O Moshi lê os modelos por reflexão.)
-keep class com.example.** { *; }
-keep class kotlin.Metadata { *; }
-keep class kotlin.reflect.jvm.internal.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,SourceFile,LineNumberTable
