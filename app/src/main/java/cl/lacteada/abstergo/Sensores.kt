package cl.lacteada.abstergo

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cl.lacteada.abstergo.data.IotRepositorio
import cl.lacteada.abstergo.data.Resultado
import cl.lacteada.abstergo.data.SensorIot
import cl.lacteada.abstergo.dominio.Iot
import cl.lacteada.abstergo.dominio.IotSesion
import cl.lacteada.abstergo.dominio.sinAcentos
import cl.lacteada.abstergo.ui.EstadoUi
import cl.lacteada.abstergo.ui.aEstadoUi
import cn.pedant.SweetAlert.SweetAlertDialog
import kotlinx.coroutines.launch

/**
 * Gestión de sensores RFID del departamento.
 *
 * El administrador crea, edita, cambia el estado y elimina; el operador solo
 * consulta.
 */
class Sensores : ActividadBase() {

    private lateinit var adapter: ListaAdapter<SensorIot>
    private lateinit var searchInput: EditText
    private lateinit var txtVacio: TextView
    private lateinit var btnNuevo: Button

    private var sensores: List<SensorIot> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sensores)

        searchInput = findViewById(R.id.searchSensores)
        txtVacio = findViewById(R.id.txtVacioSensores)
        btnNuevo = findViewById(R.id.btnNuevoSensor)

        adapter = ListaAdapter<SensorIot>(
            describir = { sensor ->
                val dueno = sensor.userName?.let { " · $it" } ?: ""
                "${sensor.sensorCode} · ${Iot.tipoEtiqueta(sensor.kind)} · " +
                    "${Iot.estadoEtiqueta(sensor.status)}$dueno"
            },
            alTocar = { mostrarOpciones(it) },
        )
        findViewById<RecyclerView>(R.id.listaSensores).apply {
            layoutManager = LinearLayoutManager(this@Sensores)
            adapter = this@Sensores.adapter
        }

        findViewById<Button>(R.id.btnbacksensores).setOnClickListener { finish() }
        btnNuevo.visibility = if (IotSesion.puedeAdministrar) View.VISIBLE else View.GONE
        btnNuevo.setOnClickListener {
            startActivity(Intent(this, SensorForm::class.java))
        }
        searchInput.addTextChangedListener(filtro { filtrar(it) })

        findViewById<TextView>(R.id.txtSensoresDepto).text = nombreDepartamento()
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
            aplicar(IotRepositorio.sensores(departamento).aEstadoUi())
        }
    }

    private fun aplicar(estado: EstadoUi<List<SensorIot>>) {
        when (estado) {
            EstadoUi.Cargando -> {
                txtVacio.text = "Cargando sensores..."
                txtVacio.visibility = View.VISIBLE
            }
            is EstadoUi.Fallo -> {
                if (irALoginSiExpiro()) return
                txtVacio.text = estado.mensaje
                txtVacio.visibility = View.VISIBLE
            }
            is EstadoUi.Listo -> {
                sensores = estado.valor
                filtrar(searchInput.text.toString())
            }
        }
    }

    private fun filtrar(consulta: String) {
        val texto = sinAcentos(consulta.trim())
        val visibles = if (texto.isEmpty()) sensores else sensores.filter {
            sinAcentos("${it.sensorCode} ${it.userName.orEmpty()} ${it.status}")
                .contains(texto)
        }
        adapter.setDatos(visibles)
        txtVacio.text = if (sensores.isEmpty()) {
            "Aún no hay sensores. Cree el primero con el botón de abajo."
        } else {
            "Sin resultados para \"${consulta.trim()}\"."
        }
        txtVacio.visibility = if (visibles.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun mostrarOpciones(sensor: SensorIot) {
        if (!IotSesion.puedeAdministrar) {
            aviso(
                sensor.sensorCode,
                "${Iot.tipoEtiqueta(sensor.kind)} · ${Iot.estadoEtiqueta(sensor.status)}",
                SweetAlertDialog.WARNING_TYPE,
            )
            return
        }
        val acciones = arrayOf(
            if (sensor.status == "activo") "Desactivar" else "Activar",
            "Marcar perdido",
            "Editar",
            "Eliminar",
        )
        AlertDialog.Builder(this)
            .setTitle("${sensor.sensorCode} · ${Iot.estadoEtiqueta(sensor.status)}")
            .setItems(acciones) { _, posicion ->
                when (posicion) {
                    0 -> cambiarEstado(sensor, if (sensor.status == "activo") "inactivo" else "activo")
                    1 -> cambiarEstado(sensor, "perdido")
                    2 -> startActivity(
                        Intent(this, SensorForm::class.java)
                            .putExtra("sensorId", sensor.id),
                    )
                    3 -> confirmarEliminar(sensor)
                }
            }
            .show()
    }

    private fun cambiarEstado(sensor: SensorIot, nuevo: String) {
        val id = sensor.id ?: return
        val dialogo = dialogoProgreso("Actualizando...")
        lifecycleScope.launch {
            when (val resultado = IotRepositorio.cambiarEstadoSensor(id, nuevo)) {
                is Resultado.Fallo -> {
                    dialogo.dismissWithAnimation()
                    if (irALoginSiExpiro()) return@launch
                    aviso("No se pudo cambiar", resultado.mensaje)
                }
                is Resultado.Exito -> {
                    dialogo.dismissWithAnimation()
                    cargar()
                }
            }
        }
    }

    private fun confirmarEliminar(sensor: SensorIot) {
        SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
            .setTitleText("¿Eliminar ${sensor.sensorCode}?")
            .setContentText("El sensor dejará de validar accesos.")
            .setConfirmText("Eliminar")
            .setCancelText("Cancelar")
            .setConfirmClickListener { dialogo ->
                dialogo.dismissWithAnimation()
                eliminar(sensor)
            }
            .show()
    }

    private fun eliminar(sensor: SensorIot) {
        val id = sensor.id ?: return
        lifecycleScope.launch {
            when (val resultado = IotRepositorio.eliminarSensor(id)) {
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
