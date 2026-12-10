package cl.lacteada.abstergo.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Repite una consulta mientras la pantalla está visible.
 *
 * El bloque es suspendido, así que el siguiente ciclo espera a que termine el
 * anterior: nunca se pisan dos peticiones.
 */
class AutoRefresco(
    private val alcance: CoroutineScope,
    private val intervaloMs: Long,
    private val bloque: suspend () -> Unit,
) {
    private var trabajo: Job? = null

    fun iniciar() {
        if (trabajo?.isActive == true) return
        trabajo = alcance.launch {
            while (isActive) {
                bloque()
                delay(intervaloMs)
            }
        }
    }

    fun detener() {
        trabajo?.cancel()
        trabajo = null
    }
}
