package studio.botcraft.motor

import kotlinx.coroutines.flow.StateFlow
import studio.botcraft.dados.EstadoBot

/** O que a interface precisa do bot. Duas implementações: MotorFalso (dados de exemplo) e MotorReal (Node + Baileys). */
interface Motor {
    val estado: StateFlow<EstadoBot>
    /** Código de 8 caracteres para digitar no WhatsApp, quando houver. */
    val codigo: StateFlow<String?>
    val numero: StateFlow<String?>
    val conectado: StateFlow<Boolean>
    val erro: StateFlow<String?>
    fun ligar()
    fun pausar()
    fun gerarCodigo(numeroComDdd: String)
    fun desconectar()
    /** Avisa o motor que a configuração mudou (comandos ligados, prefixo, etc.). */
    fun configMudou()
}
