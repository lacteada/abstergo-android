package cl.lacteada.abstergo

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import cl.lacteada.abstergo.data.Api
import cl.lacteada.abstergo.data.RegisterRequest
import cl.lacteada.abstergo.data.mensajeDelServidor
import cl.lacteada.abstergo.dominio.Clave
import cl.lacteada.abstergo.dominio.Patrones
import cn.pedant.SweetAlert.SweetAlertDialog
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * El registro de usuario. El correo es el identificador y no se puede repetir.
 *
 * Las reglas de nombre y contraseña son las mismas que aplica el servidor, así
 * que un alta aceptada acá no rebota allá.
 */
class AccountSignup : ActividadBase() {

    private lateinit var title: TextView
    private lateinit var nombreInput: EditText
    private lateinit var apellidoInput: EditText
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var confirmInput: EditText
    private lateinit var btnRegister: Button
    private lateinit var btnBack: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_account_signup)

        title = findViewById(R.id.titlesignup)
        nombreInput = findViewById(R.id.usersignup)
        apellidoInput = findViewById(R.id.apellidosignup)
        emailInput = findViewById(R.id.correosignup)
        passwordInput = findViewById(R.id.passwordsignup)
        confirmInput = findViewById(R.id.passwordsignup2)
        btnRegister = findViewById(R.id.button)
        btnBack = findViewById(R.id.btnbacksignup)

        title.text = "Registrarse"
        passwordInput.mostrarRequisitosClave(findViewById(R.id.listaRequisitos))

        btnBack.setOnClickListener { finish() }
        btnRegister.setOnClickListener { validarYRegistrar() }
    }

    private fun validarYRegistrar() {
        val nombre = nombreInput.text.toString().trim()
        val apellido = apellidoInput.text.toString().trim()
        val email = Patrones.normalizarCorreo(emailInput.text.toString())
        val pass = passwordInput.text.toString()
        val confirm = confirmInput.text.toString()

        nombreInput.error = null
        apellidoInput.error = null
        emailInput.error = null
        passwordInput.error = null
        confirmInput.error = null

        val fallas = buildList {
            if (nombre.isEmpty()) {
                add(nombreInput to "Escriba el nombre")
            } else if (!Patrones.nombreValido(nombre)) {
                add(nombreInput to "Solo letras y espacios (2 a 60)")
            }
            if (apellido.isEmpty()) {
                add(apellidoInput to "Escriba el apellido")
            } else if (!Patrones.nombreValido(apellido)) {
                add(apellidoInput to "Solo letras y espacios (2 a 60)")
            }
            if (email.isEmpty()) {
                add(emailInput to "Escriba el correo")
            } else if (!Patrones.correoValido(email)) {
                add(emailInput to "El correo no tiene un formato válido")
            }
            if (pass.isEmpty()) {
                add(passwordInput to "Escriba la contraseña")
            } else if (!Clave.cumple(pass)) {
                add(passwordInput to "Falta: ${Clave.detalleFaltantes(pass)}")
            }
            if (confirm.isEmpty()) {
                add(confirmInput to "Repita la contraseña")
            } else if (pass != confirm) {
                add(confirmInput to "Las contraseñas no coinciden")
            }
        }
        if (!revisar("Revise los datos", fallas)) return

        registrar(email, nombre, apellido, pass)
    }

    private fun registrar(email: String, nombre: String, apellido: String, pass: String) {
        val dialogo = dialogoProgreso("Registrando...")
        lifecycleScope.launch {
            try {
                Api.service.register(
                    RegisterRequest(
                        email = email,
                        password = pass,
                        firstName = nombre,
                        lastName = apellido,
                    )
                )
                dialogo.terminar(
                    SweetAlertDialog.SUCCESS_TYPE,
                    "Cuenta creada",
                    "Ya puede iniciar sesión con sus credenciales.",
                ) { finish() }
            } catch (e: HttpException) {
                dialogo.terminar(
                    SweetAlertDialog.ERROR_TYPE,
                    "No se pudo registrar",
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
