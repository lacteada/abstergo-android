package cl.lacteada.abstergo.data

import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException

/**
 * El mensaje que mandó el servidor, legible.
 *
 * DRF responde 400 con los errores por campo (`{"email": ["ya está registrado"]}`)
 * o con `{"detail": "..."}`. Acá se juntan en una línea para que la pantalla
 * muestre la razón real y no un "HTTP 400" pelado.
 */
fun mensajeDelServidor(e: HttpException): String {
    val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        ?: return "El servidor respondió ${e.code()}."

    val mensajes = runCatching {
        val json = JSONObject(cuerpo)
        buildList {
            json.keys().forEach { clave ->
                when (val valor = json.get(clave)) {
                    is JSONArray -> repeat(valor.length()) { add(valor.optString(it)) }
                    is String -> add(valor)
                }
            }
        }.filter { it.isNotBlank() }
    }.getOrNull()

    return mensajes?.joinToString(" ")?.takeIf { it.isNotBlank() }
        ?: "El servidor respondió ${e.code()}."
}
