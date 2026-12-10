package cl.lacteada.abstergo.data

/** Resultado de una operación contra la API, sin excepciones sueltas. */
sealed interface Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>
    data class Fallo(val mensaje: String) : Resultado<Nothing>
}
