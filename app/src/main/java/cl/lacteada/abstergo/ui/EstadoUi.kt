package cl.lacteada.abstergo.ui

import cl.lacteada.abstergo.data.Resultado

/** Estado de una pantalla que viene de la red. */
sealed interface EstadoUi<out T> {
    data object Cargando : EstadoUi<Nothing>
    data class Listo<T>(val valor: T) : EstadoUi<T>
    data class Fallo(val mensaje: String) : EstadoUi<Nothing>
}

fun <T> Resultado<T>.aEstadoUi(): EstadoUi<T> = when (this) {
    is Resultado.Exito -> EstadoUi.Listo(valor)
    is Resultado.Fallo -> EstadoUi.Fallo(mensaje)
}
