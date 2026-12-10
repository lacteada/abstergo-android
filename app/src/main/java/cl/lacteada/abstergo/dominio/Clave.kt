package cl.lacteada.abstergo.dominio

/**
 * Los requisitos de una contraseña nueva, en un solo lugar.
 *
 * Son los mismos que aplica el servidor (`AUTH_PASSWORD_VALIDATORS`), así que la
 * pantalla puede mostrarlos y comprobarlos antes de enviar. Igual el servidor
 * tiene la última palabra: rechaza también las claves comunes y las parecidas a
 * los datos de la cuenta, y eso se muestra con su propio mensaje.
 */
object Clave {

    const val LARGO_MINIMO = 8

    data class Requisito(val texto: String, val cumple: (String) -> Boolean)

    val requisitos = listOf(
        Requisito("Al menos $LARGO_MINIMO caracteres") { valor -> valor.length >= LARGO_MINIMO },
        Requisito("Una letra mayúscula") { valor -> valor.any { it.isUpperCase() } },
        Requisito("Una letra minúscula") { valor -> valor.any { it.isLowerCase() } },
        Requisito("Un carácter especial") { valor -> valor.any { !it.isLetterOrDigit() } },
        Requisito("No puede ser solo números") { valor -> !valor.all { it.isDigit() } },
    )

    /** Los requisitos que todavía no se cumplen. */
    fun faltantes(valor: String): List<Requisito> = requisitos.filterNot { it.cumple(valor) }

    fun cumple(valor: String): Boolean = faltantes(valor).isEmpty()

    /** Lo que falta, para el aviso del campo: "una letra mayúscula, un carácter especial". */
    fun detalleFaltantes(valor: String): String =
        faltantes(valor).joinToString(", ") { it.texto.lowercase() }
}
