package cl.lacteada.abstergo

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cl.lacteada.abstergo.data.IotRepositorio
import cl.lacteada.abstergo.data.ResidenteIot
import cl.lacteada.abstergo.data.ResidentePatch
import cl.lacteada.abstergo.data.ResidenteRequest
import cl.lacteada.abstergo.data.Resultado
import cl.lacteada.abstergo.dominio.IotSesion
import cl.lacteada.abstergo.dominio.sinAcentos
import cl.lacteada.abstergo.ui.EstadoUi
import cl.lacteada.abstergo.ui.aEstadoUi
import cn.pedant.SweetAlert.SweetAlertDialog
import kotlinx.coroutines.launch

/**
 * Residentes del departamento.
 *
 * El administrador agrega cuentas por correo, las activa o desactiva, las hace
 * administradoras y las elimina. El operador solo consulta.
 */
class Residentes : ActividadBase() {

    private lateinit var adapter: ListaAdapter<ResidenteIot>
    private lateinit var searchInput: EditText
    private lateinit var txtVacio: TextView
    private lateinit var btnNuevo: Button

    private var residentes: List<ResidenteIot> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_residentes)

        searchInput = findViewById(R.id.searchResidentes)
        txtVacio = findViewById(R.id.txtVacioResidentes)
        btnNuevo = findViewById(R.id.btnNuevoResidente)

        adapter = ListaAdapter<ResidenteIot>(
            describir = { residente ->
                val rol = if (residente.isAdmin) "Administrador" else "Operador"
                val estado = if (residente.active) "Activo" else "Inactivo"
                "${residente.userName ?: residente.userEmail} · $rol · $estado"
            },
            alTocar = { mostrarOpciones(it) },
        )
        findViewById<RecyclerView>(R.id.listaResidentes).apply {
            layoutManager = LinearLayoutManager(this@Residentes)
            adapter = this@Residentes.adapter
        }

        findViewById<Button>(R.id.btnbackresidentes).setOnClickListener { finish() }
        btnNuevo.visibility = if (IotSesion.puedeAdministrar) View.VISIBLE else View.GONE
        btnNuevo.setOnClickListener { agregar() }
        searchInput.addTextChangedListener(filtro { filtrar(it) })

        findViewById<TextView>(R.id.txtResidentesDepto).text = nombreDepartamento()
    }

    override fun onResume() {
        super.onResume()
        if (irALoginSiExpiro()) return
        cargar()
    }

    private fun cargar() {
        val departamento = IotSesion.departamentoId
        if (departamento == null) {
            aplicar(EstadoUi.Fallo("Sin departamento asignado."))
            return
        }
        aplicar(EstadoUi.Cargando)
        lifecycleScope.launch {
            aplicar(IotRepositorio.residentes(departamento).aEstadoUi())
        }
    }

    private fun aplicar(estado: EstadoUi<List<ResidenteIot>>) {
        when (estado) {
            EstadoUi.Cargando -> {
                txtVacio.text = "Cargando residentes..."
                txtVacio.visibility = View.VISIBLE
            }
            is EstadoUi.Fallo -> {
                if (irALoginSiExpiro()) return
                txtVacio.text = estado.mensaje
                txtVacio.visibility = View.VISIBLE
            }
            is EstadoUi.Listo -> {
                residentes = estado.valor
                filtrar(searchInput.text.toString())
            }
        }
    }

    private fun filtrar(consulta: String) {
        val texto = sinAcentos(consulta.trim())
        val visibles = if (texto.isEmpty()) residentes else residentes.filter {
            sinAcentos("${it.userName.orEmpty()} ${it.userEmail.orEmpty()}").contains(texto)
        }
        adapter.setDatos(visibles)
        txtVacio.text = if (residentes.isEmpty()) {
            "Aún no hay residentes en este departamento."
        } else {
            "Sin resultados para \"${consulta.trim()}\"."
        }
        txtVacio.visibility = if (visibles.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun agregar() {
        val departamento = IotSesion.departamentoId
        if (departamento == null) {
            aviso("Sin departamento", "Su cuenta no tiene un departamento asignado.")
            return
        }
        val vista = layoutInflater.inflate(R.layout.dialog_residente, null)
        val email = vista.findViewById<EditText>(R.id.dialogResidenteEmail)
        val admin = vista.findViewById<Switch>(R.id.dialogResidenteAdmin)

        val dialogo = AlertDialog.Builder(this)
            .setTitle("Agregar residente")
            .setView(vista)
            .setPositiveButton("Agregar", null)
            .setNegativeButton("Cancelar", null)
            .create()
        dialogo.show()
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val correo = email.text.toString().trim()
            if (correo.isEmpty() || !correo.contains("@")) {
                email.error = "Escriba el correo de una cuenta existente"
                return@setOnClickListener
            }
            dialogo.dismiss()
            crear(correo, departamento, admin.isChecked)
        }
    }

    private fun crear(correo: String, departamento: Int, admin: Boolean) {
        val progreso = dialogoProgreso("Agregando...")
        lifecycleScope.launch {
            val cuerpo = ResidenteRequest(
                email = correo,
                department = departamento,
                isAdmin = admin,
                active = true,
            )
            when (val resultado = IotRepositorio.crearResidente(cuerpo)) {
                is Resultado.Fallo -> {
                    progreso.dismissWithAnimation()
                    if (irALoginSiExpiro()) return@launch
                    aviso("No se pudo agregar", resultado.mensaje)
                }
                is Resultado.Exito -> {
                    progreso.dismissWithAnimation()
                    cargar()
                }
            }
        }
    }

    private fun mostrarOpciones(residente: ResidenteIot) {
        if (!IotSesion.puedeAdministrar) {
            aviso(
                residente.userName ?: residente.userEmail.orEmpty(),
                if (residente.isAdmin) "Administrador" else "Operador",
                SweetAlertDialog.WARNING_TYPE,
            )
            return
        }
        val acciones = arrayOf(
            if (residente.active) "Desactivar" else "Activar",
            if (residente.isAdmin) "Quitar administrador" else "Hacer administrador",
            "Eliminar",
        )
        AlertDialog.Builder(this)
            .setTitle(residente.userName ?: residente.userEmail.orEmpty())
            .setItems(acciones) { _, posicion ->
                when (posicion) {
                    0 -> actualizar(residente, ResidentePatch(active = !residente.active))
                    1 -> actualizar(residente, ResidentePatch(isAdmin = !residente.isAdmin))
                    2 -> confirmarEliminar(residente)
                }
            }
            .show()
    }

    private fun actualizar(residente: ResidenteIot, cambio: ResidentePatch) {
        lifecycleScope.launch {
            when (val resultado = IotRepositorio.actualizarResidente(residente.id, cambio)) {
                is Resultado.Fallo -> {
                    if (irALoginSiExpiro()) return@launch
                    aviso("No se pudo actualizar", resultado.mensaje)
                }
                is Resultado.Exito -> cargar()
            }
        }
    }

    private fun confirmarEliminar(residente: ResidenteIot) {
        SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
            .setTitleText("¿Eliminar a ${residente.userName ?: residente.userEmail}?")
            .setContentText("Dejará de pertenecer al departamento.")
            .setConfirmText("Eliminar")
            .setCancelText("Cancelar")
            .setConfirmClickListener { dialogo ->
                dialogo.dismissWithAnimation()
                eliminar(residente)
            }
            .show()
    }

    private fun eliminar(residente: ResidenteIot) {
        lifecycleScope.launch {
            when (val resultado = IotRepositorio.eliminarResidente(residente.id)) {
                is Resultado.Fallo -> {
                    if (irALoginSiExpiro()) return@launch
                    aviso("No se pudo eliminar", resultado.mensaje)
                }
                is Resultado.Exito -> cargar()
            }
        }
    }

    private fun nombreDepartamento(): String {
        val departamento = IotSesion.departamento ?: return "Sin departamento asignado"
        return listOf(departamento.tower, departamento.number)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "Departamento ${departamento.id}" }
    }
}
