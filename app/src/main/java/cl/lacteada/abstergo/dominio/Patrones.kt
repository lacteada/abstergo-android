package cl.lacteada.abstergo.dominio

/** Los patrones de entrada que comparten las pantallas. */
object Patrones {

    const val LARGO_CORREO_MAX = 254
    const val LARGO_NOMBRE_MIN = 2
    const val LARGO_NOMBRE_MAX = 60

    private val CORREO = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$")

    // Letras con tildes y ñ, espacios, apóstrofes y guiones: la misma regla que
    // `PATRON_NOMBRE` del servidor (`apps/common/validators.py`), más estricta
    // en el espaciado para que nada de acá rebote allá.
    private val NOMBRE = Regex("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+(?:[ '-][A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*$")

    fun correoValido(valor: String): Boolean =
        valor.length <= LARGO_CORREO_MAX && CORREO.matches(valor)

    /** El correo se guarda en minúsculas y el login distingue mayúsculas. */
    fun normalizarCorreo(valor: String): String = valor.trim().lowercase()

    fun nombreValido(valor: String): Boolean {
        val limpio = valor.trim()
        return limpio.length in LARGO_NOMBRE_MIN..LARGO_NOMBRE_MAX && NOMBRE.matches(limpio)
    }
}
