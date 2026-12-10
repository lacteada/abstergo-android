package cl.lacteada.abstergo

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.lifecycle.lifecycleScope
import cl.lacteada.abstergo.data.Api
import cl.lacteada.abstergo.data.NewPasswordRequest
import cl.lacteada.abstergo.data.mensajeDelServidor
import cl.lacteada.abstergo.dominio.Clave
import cn.pedant.SweetAlert.SweetAlertDialog
import kotlinx.coroutines.launch
import retrofit2.HttpException

class NewPassword : ActividadBase() {

    private lateinit var newPassword: EditText
    private lateinit var confirmPassword: EditText
    private lateinit var btnSave: Button
    private lateinit var btnBack: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_new_password)

        newPassword = findViewById(R.id.newpasswordinput)
        confirmPassword = findViewById(R.id.confirmpasswordinput)
        btnSave = findViewById(R.id.btnsavepassword)
        btnBack = findViewById(R.id.btnbacknewpassword)

        newPassword.mostrarRequisitosClave(findViewById(R.id.listaRequisitos))

        btnBack.setOnClickListener { finish() }
        btnSave.setOnClickListener { validarYGuardar() }
    }

    private fun validarYGuardar() {
        val pass = newPassword.text.toString()
        val confirm = confirmPassword.text.toString()

        newPassword.error = null
        confirmPassword.error = null

        val fallas = buildList {
            if (pass.isEmpty()) {
                add(newPassword to "Escriba la contraseña nueva")
            } else if (!Clave.cumple(pass)) {
                add(newPassword to "Falta: ${Clave.detalleFaltantes(pass)}")
            }
            if (confirm.isEmpty()) {
                add(confirmPassword to "Repita la contraseña")
            } else if (pass != confirm) {
                add(confirmPassword to "Las contraseñas no coinciden")
            }
        }
        if (!revisar("Revise la contraseña", fallas)) return

        guardar(pass)
    }

    private fun guardar(pass: String) {
        val email = intent.getStringExtra("email").orEmpty()
        val code = intent.getStringExtra("code").orEmpty()

        val dialogo = dialogoProgreso("Guardando...")
        lifecycleScope.launch {
            try {
                Api.service.newPassword(NewPasswordRequest(email, code, pass))
                dialogo.terminar(
                    SweetAlertDialog.SUCCESS_TYPE,
                    "¡Contraseña actualizada!",
                    "Ya puede iniciar sesión con su nueva contraseña.",
                    boton = "Ir a Login",
                ) {
                    val intent = Intent(this@NewPassword, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                    finish()
                }
            } catch (e: HttpException) {
                dialogo.terminar(
                    SweetAlertDialog.ERROR_TYPE,
                    "No se pudo guardar",
                    mensajeDelServidor(e),
                )
            } catch (e: Exception) {
                dialogo.terminar(
                    SweetAlertDialog.ERROR_TYPE,
                    "Sin conexión",
                    "No se pudo contactar al servidor.",
                )
            }
        }
    }
}
