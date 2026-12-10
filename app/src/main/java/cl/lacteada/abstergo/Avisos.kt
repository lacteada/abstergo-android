package cl.lacteada.abstergo

import android.content.Context
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import cn.pedant.SweetAlert.SweetAlertDialog

/** Un aviso simple, con el tipo de SweetAlert que se le pida. */
fun Context.aviso(titulo: String, texto: String, tipo: Int = SweetAlertDialog.ERROR_TYPE) {
    SweetAlertDialog(this, tipo)
        .setTitleText(titulo)
        .setContentText(texto)
        .setConfirmText("Aceptar")
        .setConfirmClickListener { it.dismissWithAnimation() }
        .show()
}

/**
 * Deja a la vista lo que falló en un formulario.
 *
 * Marca cada campo con su mensaje (el subrayado rojo de Android) y además los
 * enumera en un aviso, para que una validación fallida no pase desapercibida en
 * un campo que ni siquiera tiene el foco. Devuelve true si no hubo nada que
 * informar.
 */
fun AppCompatActivity.revisar(titulo: String, fallas: List<Pair<EditText, String>>): Boolean {
    if (fallas.isEmpty()) return true

    fallas.forEach { (campo, mensaje) -> campo.error = mensaje }
    fallas.first().first.requestFocus()
    aviso(titulo, fallas.joinToString("\n") { "• ${it.second}" }, SweetAlertDialog.WARNING_TYPE)
    return false
}

/** Un diálogo de progreso, para esperar una llamada de red. */
fun AppCompatActivity.dialogoProgreso(mensaje: String = "Un momento..."): SweetAlertDialog =
    SweetAlertDialog(this, SweetAlertDialog.PROGRESS_TYPE).apply {
        titleText = mensaje
        setCancelable(false)
        show()
    }

/** Cierra un diálogo de progreso mostrando el resultado. */
fun SweetAlertDialog.terminar(
    tipo: Int,
    titulo: String,
    texto: String,
    boton: String = "Aceptar",
    alCerrar: () -> Unit = {},
) {
    changeAlertType(tipo)
    titleText = titulo
    contentText = texto
    confirmText = boton
    setConfirmClickListener { dialogo ->
        dialogo.dismissWithAnimation()
        alCerrar()
    }
}
