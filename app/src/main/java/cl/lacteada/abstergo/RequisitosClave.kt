package cl.lacteada.abstergo

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.TextView
import cl.lacteada.abstergo.dominio.Clave

/**
 * Pinta los requisitos de la contraseña mientras se escribe.
 *
 * Los requisitos se ven siempre (cumplidos con ✓, faltantes con •), así nadie
 * tiene que adivinar qué pide el sistema. Las pantallas que piden una
 * contraseña comparten esta función en vez de repetir la lista.
 */
fun EditText.mostrarRequisitosClave(destino: TextView) {
    val pintar = {
        val valor = text.toString()
        destino.text = Clave.requisitos.joinToString("\n") { requisito ->
            val marca = if (requisito.cumple(valor)) "✓" else "•"
            "$marca ${requisito.texto}"
        }
    }

    addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, inicio: Int, antes: Int, cuenta: Int) {}
        override fun onTextChanged(s: CharSequence?, inicio: Int, antes: Int, cuenta: Int) {}
        override fun afterTextChanged(s: Editable?) = pintar()
    })
    pintar()
}
