package cl.lacteada.abstergo

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import cl.lacteada.abstergo.data.Api
import cl.lacteada.abstergo.data.LoginRequest
import cl.lacteada.abstergo.dominio.Patrones
import cn.pedant.SweetAlert.SweetAlertDialog
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException

class MainActivity : ActividadBase() {

    private lateinit var btnLogin: Button
    private lateinit var btnForgot: Button
    private lateinit var btnSignup: Button
    private lateinit var loginTitle: TextView
    private lateinit var loginEmail: EditText
    private lateinit var loginPassword: EditText
    private lateinit var loginText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnLogin = findViewById(R.id.btnlogintry)
        btnForgot = findViewById(R.id.btnprogreso)
        btnSignup = findViewById(R.id.btnsignup)
        loginTitle = findViewById(R.id.logintitle)
        loginEmail = findViewById(R.id.correologin)
        loginPassword = findViewById(R.id.passwordlogin)
        loginText = findViewById(R.id.loginsignal)

        loginTitle.text = "Sistema Municipal"
        loginText.text = "abstergo · control de acceso"

        btnForgot.setOnClickListener {
            startActivity(Intent(this, AccountRecovery::class.java))
        }
        btnSignup.setOnClickListener {
            startActivity(Intent(this, AccountSignup::class.java))
        }
        btnLogin.setOnClickListener { validarYEntrar() }
    }

    private fun validarYEntrar() {
        val email = Patrones.normalizarCorreo(loginEmail.text.toString())
        val clave = loginPassword.text.toString()

        loginEmail.error = null
        loginPassword.error = null

        val fallas = buildList {
            if (email.isEmpty()) {
                add(loginEmail to "Escriba su correo")
            } else if (!Patrones.correoValido(email)) {
                add(loginEmail to "El correo no tiene un formato válido")
            }
            if (clave.isEmpty()) {
                add(loginPassword to "Escriba su contraseña")
            }
        }
        if (!revisar("Revise sus datos", fallas)) return

        iniciarSesion(email, clave)
    }

    private fun iniciarSesion(email: String, clave: String, otp: String? = null) {
        val dialogo = dialogoProgreso("Iniciando sesión...")
        lifecycleScope.launch {
            try {
                val respuesta = Api.service.login(LoginRequest(email, clave, otp))
                Api.sesion.guardar(respuesta.access, respuesta.refresh)
                dialogo.terminar(
                    SweetAlertDialog.SUCCESS_TYPE,
                    "¡Bienvenido!",
                    "Sesión iniciada correctamente.",
                ) {
                    startActivity(Intent(this@MainActivity, Inicio::class.java))
                    finish()
                }
            } catch (e: HttpException) {
                val detalle = detalleDe(e)
                if (e.code() == 401 && detalle.contains("Segundo factor", ignoreCase = true)) {
                    dialogo.dismissWithAnimation()
                    pedirOtp(email, clave)
                } else {
                    dialogo.terminar(
                        SweetAlertDialog.ERROR_TYPE,
                        "No se pudo iniciar sesión",
                        detalle.ifBlank {
                            if (e.code() == 401) {
                                "Correo o contraseña incorrectos, o la cuenta está bloqueada."
                            } else {
                                "El servidor respondió ${e.code()}."
                            }
                        },
                    )
                }
            } catch (e: Exception) {
                dialogo.terminar(
                    SweetAlertDialog.ERROR_TYPE,
                    "Sin conexión",
                    "No se pudo contactar al servidor.",
                )
            }
        }
    }

    private fun detalleDe(e: HttpException): String {
        val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull().orEmpty()
        return runCatching { JSONObject(cuerpo).optString("detail") }.getOrNull().orEmpty()
    }

    /** La cuenta tiene segundo factor: se pide el código y se reintenta el login. */
    private fun pedirOtp(email: String, clave: String) {
        val campo = EditText(this).apply {
            hint = "Código de 6 dígitos"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val contenedor = FrameLayout(this).apply {
            setPadding(48, 16, 48, 0)
            addView(campo)
        }
        AlertDialog.Builder(this)
            .setTitle("Verificación en dos pasos")
            .setMessage("Escriba el código de su autenticador para $email.")
            .setView(contenedor)
            .setPositiveButton("Verificar") { _, _ ->
                val otp = campo.text.toString().trim()
                if (otp.isEmpty()) {
                    aviso("Falta el código", "Escriba el código de 6 dígitos.")
                } else {
                    iniciarSesion(email, clave, otp)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
