package cl.lacteada.abstergo

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import cl.lacteada.abstergo.data.Api
import cl.lacteada.abstergo.data.Profile
import cl.lacteada.abstergo.data.RefreshRequest
import cl.lacteada.abstergo.data.IotRepositorio
import cl.lacteada.abstergo.data.Resultado
import cl.lacteada.abstergo.dominio.IotSesion
import kotlinx.coroutines.launch

/** La cuenta del residente, los datos del desarrollador y el cierre de sesión. */
class Cuenta : ActividadBase() {

    private lateinit var txtNombre: TextView
    private lateinit var txtEmail: TextView
    private lateinit var txtRol: TextView
    private lateinit var txtDepto: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cuenta)

        txtNombre = findViewById(R.id.txtCuentaNombre)
        txtEmail = findViewById(R.id.txtCuentaEmail)
        txtRol = findViewById(R.id.txtCuentaRol)
        txtDepto = findViewById(R.id.txtCuentaDepto)

        findViewById<TextView>(R.id.txtDevNombre).text = DESARROLLADOR
        findViewById<TextView>(R.id.txtDevRol).text = ROL
        findViewById<TextView>(R.id.txtDevMail).text = CORREO
        findViewById<TextView>(R.id.txtDevCarrera).text = CARRERA

        findViewById<Button>(R.id.btnbackcuenta).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btnGithub).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB)))
        }
        findViewById<Button>(R.id.btnCerrarSesion).setOnClickListener { cerrarSesion() }
    }

    override fun onResume() {
        super.onResume()
        if (irALoginSiExpiro()) return
        val actual = Api.perfil
        if (actual != null) {
            pintar(actual)
        } else {
            lifecycleScope.launch {
                when (val resultado = IotRepositorio.perfil()) {
                    is Resultado.Fallo -> {
                        if (irALoginSiExpiro()) return@launch
                        txtNombre.text = resultado.mensaje
                    }
                    is Resultado.Exito -> {
                        Api.perfil = resultado.valor
                        pintar(resultado.valor)
                    }
                }
            }
        }
    }

    private fun pintar(perfil: Profile) {
        txtNombre.text = listOf(perfil.firstName, perfil.lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { perfil.email ?: "Sin nombre" }
        txtEmail.text = perfil.email ?: "Sin correo"
        txtRol.text = "Rol: ${perfil.roleCode ?: "sin rol"}"
        val departamento = IotSesion.departamento
        txtDepto.text = when {
            departamento != null -> "Departamento: " + listOf(
                departamento.tower,
                departamento.number,
            ).filter { it.isNotBlank() }.joinToString(" ")
            perfil.residentDepartment != null -> "Departamento: ${perfil.residentDepartment}"
            else -> "Sin departamento asignado"
        }
    }

    private fun cerrarSesion() {
        val refresh = Api.sesion.refresh
        lifecycleScope.launch {
            runCatching { refresh?.let { Api.service.logout(RefreshRequest(it)) } }
            Api.sesion.limpiar()
            Api.perfil = null
            IotSesion.departamento = null
            IotSesion.puedeAdministrar = false
            val intent = Intent(this@Cuenta, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }
    }

    private companion object {
        const val DESARROLLADOR = "Sebastian Gilberto"
        const val ROL = "Rol: Full-stack"
        const val CORREO = "Mail: sebastian.gilberto02@inacapmail.cl"
        const val CARRERA = "Ing. Ciberseguridad | INACAP La Serena | P1-C1"
        const val GITHUB = "https://github.com/lacteada"
    }
}
