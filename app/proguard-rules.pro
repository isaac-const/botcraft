# O Node chama de volta por nome: não renomear nem remover.
-keep class studio.botcraft.motor.Node { *; }
-keep class studio.botcraft.motor.Servico { *; }

# Whisper: o JNI chama os métodos por nome.
-keep class studio.botcraft.motor.Whisper { *; }
