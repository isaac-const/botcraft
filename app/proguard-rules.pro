# O Node chama de volta por nome: não renomear nem remover.
-keep class studio.botcraft.motor.Node { *; }
-keep class studio.botcraft.motor.Servico { *; }

# Vosk (transcrição) usa JNA, que acha as classes por nome.
-keep class com.sun.jna.** { *; }
-keep class * extends com.sun.jna.** { *; }
-keep class org.vosk.** { *; }
-dontwarn java.awt.**
