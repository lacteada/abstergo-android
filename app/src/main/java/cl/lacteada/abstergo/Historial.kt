package cl.lacteada.abstergo

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cl.lacteada.abstergo.data.EventoAcceso
import cl.lacteada.abstergo.data.IotRepositorio
import cl.lacteada.abstergo.dominio.Iot
import cl.lacteada.abstergo.dominio.IotSesion
import cl.lacteada.abstergo.dominio.sinAcentos
import cl.lacteada.abstergo.ui.AutoRefresco
import cl.lacteada.abstergo.ui.EstadoUi
import cl.lacteada.abstergo.ui.aEstadoUi

/**
 * Historial de accesos del departamento.
 *
 * Se actualiza solo mientras la pantalla está visible, para que un acceso del
 * lector aparezca sin intervención.
 */
class Historial : ActividadBase() {

    private lateinit var adapter: HistorialAdapter
    private lateinit var searchInput: EditText
    private lateinit var txtVacio: TextView

    private var eventos: List<EventoAcceso> = emptyList()

    private val refresco by lazy {
        AutoRefresco(lifecycleScope, INTERVALO_MS) { cargar() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_historial)

        searchInput = findViewById(R.id.searchHistorial)
        txtVacio = findViewById(R.id.txtVacioHistorial)

        adapter = HistorialAdapter()
        findViewById<RecyclerView>(R.id.listaHistorial).apply {
            layoutManager = LinearLayoutManager(this@Historial)
            adapter = this@Historial.adapter
        }

        findViewById<Button>(R.id.btnbackhistorial).setOnClickListener { finish() }
        searchInput.addTextChangedListener(filtro { filtrar(it) })
        findViewById<TextView>(R.id.txtHistorialDepto).text = nombreDepartamento()
    }

    override fun onResume() {
        super.onResume()
        if (irALoginSiExpiro()) return
        refresco.iniciar()
    }

    override fun onPause() {
        super.onPause()
        refresco.detener()
    }

    private suspend fun cargar() {
        val departamento = IotSesion.departamentoId
        if (departamento == null) {
            aplicar(EstadoUi.Fallo("Sin departamento asignado."))
            return
        }
        aplicar(IotRepositorio.eventos(departamento).aEstadoUi())
    }

    private fun aplicar(estado: EstadoUi<List<EventoAcceso>>) {
        when (estado) {
            EstadoUi.Cargando -> Unit
            is EstadoUi.Fallo -> {
                if (irALoginSiExpiro()) return
                txtVacio.text = estado.mensaje
                txtVacio.visibility = View.VISIBLE
            }
            is EstadoUi.Listo -> {
                eventos = estado.valor
                filtrar(searchInput.text.toString())
            }
        }
    }

    private fun filtrar(consulta: String) {
        val texto = sinAcentos(consulta.trim())
        val visibles = if (texto.isEmpty()) eventos else eventos.filter { evento ->
            sinAcentos(
                "${evento.userName.orEmpty()} ${evento.sensorCode.orEmpty()} " +
                    "${Iot.eventoEtiqueta(evento.eventType)} ${Iot.resultadoEtiqueta(evento.result)}"
            ).contains(texto)
        }
        adapter.setDatos(visibles)
        txtVacio.text = if (eventos.isEmpty()) {
            "Todavía no hay eventos de acceso."
        } else {
            "Sin resultados para \"${consulta.trim()}\"."
        }
        txtVacio.visibility = if (visibles.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun nombreDepartamento(): String {
        val departamento = IotSesion.departamento ?: return "Sin departamento asignado"
        return listOf(departamento.tower, departamento.number)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "Departamento ${departamento.id}" }
    }

    private companion object {
        const val INTERVALO_MS = 2_000L
    }
}
