package cl.lacteada.abstergo.dominio

/** Catálogos y etiquetas del control de acceso IoT. */
object Iot {

    val TIPOS = listOf("tarjeta" to "Tarjeta", "llavero" to "Llavero")

    val ESTADOS = listOf(
        "activo" to "Activo",
        "inactivo" to "Inactivo",
        "perdido" to "Perdido",
        "bloqueado" to "Bloqueado",
    )

    fun tipoEtiqueta(valor: String): String =
        TIPOS.toMap()[valor] ?: valor

    fun estadoEtiqueta(valor: String): String =
        ESTADOS.toMap()[valor] ?: valor

    fun eventoEtiqueta(valor: String): String = when (valor) {
        "acceso_valido" -> "Acceso válido"
        "acceso_rechazado" -> "Acceso rechazado"
        "apertura_manual" -> "Apertura manual"
        "cierre_manual" -> "Cierre manual"
        else -> valor
    }

    fun resultadoEtiqueta(valor: String): String =
        if (valor == "permitido") "Permitido" else "Denegado"

    /** Solo la hora "HH:mm" del ISO-8601. */
    fun horaCorta(iso: String): String =
        if (iso.length < 16) iso else iso.substring(11, 16)

    /** Aperturas y accesos válidos van en verde; cierres y rechazos, en rojo. */
    fun esApertura(tipo: String): Boolean =
        tipo == "apertura_manual" || tipo == "acceso_valido"
}
