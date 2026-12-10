package cl.lacteada.abstergo.dominio

import cl.lacteada.abstergo.data.Departamento

/**
 * El departamento con el que trabaja la sesión actual.
 *
 * Lo resuelve el menú principal a partir del perfil y lo usan las pantallas de
 * sensores, historial y barrera. Si la cuenta no tiene residencia, queda nulo.
 */
object IotSesion {

    var departamento: Departamento? = null
    var puedeAdministrar: Boolean = false

    val departamentoId: Int? get() = departamento?.id
}
