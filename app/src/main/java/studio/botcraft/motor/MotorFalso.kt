package studio.botcraft.motor

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import studio.botcraft.dados.EstadoBot

/** Dados de exemplo. Nada aqui fala com o WhatsApp. */
class MotorFalso(private val escopo: CoroutineScope, conectadoInicial: Boolean = false) : Motor {
    override val estado = MutableStateFlow(if (conectadoInicial) EstadoBot.CONECTADO else EstadoBot.DESCONECTADO)
    override val codigo = MutableStateFlow<String?>(null)
    override val qr = MutableStateFlow<String?>(null)
    override val numero = MutableStateFlow<String?>(if (conectadoInicial) "+55 •• •••• 4821" else null)
    override val conectado = MutableStateFlow(conectadoInicial)
    override val erro = MutableStateFlow<String?>(null)
    override fun ligar() { if (!conectado.value) return; estado.value = EstadoBot.CONECTANDO; escopo.launch { delay(1200); estado.value = EstadoBot.CONECTADO } }
    override fun gerarQr() { qr.value = "https://wa.me/settings/linked_devices#exemplo-nao-funciona" }
    override fun reiniciar() { estado.value = EstadoBot.CONECTANDO; escopo.launch { delay(1200); estado.value = EstadoBot.CONECTADO } }
    override fun pausar() { estado.value = EstadoBot.DESCONECTADO }
    override fun gerarCodigo(numeroComDdd: String) {
        codigo.value = "K7QM3XPD"
        escopo.launch { delay(4000); numero.value = "+55 •• •••• 4821"; conectado.value = true; estado.value = EstadoBot.CONECTADO; codigo.value = null }
    }
    override fun desconectar() { conectado.value = false; numero.value = null; estado.value = EstadoBot.DESCONECTADO }
    override fun configMudou() {}
}
