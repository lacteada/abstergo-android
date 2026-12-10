package cl.lacteada.abstergo

import android.content.Intent
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import cl.lacteada.abstergo.data.Api
import cl.lacteada.abstergo.data.Departamento
import cl.lacteada.abstergo.data.EventoAcceso
import cl.lacteada.abstergo.data.IotRepositorio
import cl.lacteada.abstergo.data.Profile
import cl.lacteada.abstergo.data.Resultado
import cl.lacteada.abstergo.dominio.Iot
import cl.lacteada.abstergo.dominio.IotSesion
import cl.lacteada.abstergo.ui.AutoRefresco
import cl.lacteada.abstergo.ui.EstadoUi
import cl.lacteada.abstergo.ui.aEstadoUi
import kotlinx.coroutines.launch

/**
 * El tablero del condominio.
 *
 * Reúne lo que el residente necesita en el día: estado de la barrera, últimos
 * accesos y las acciones de abrir/cerrar. Deja el resto como entradas directas.
 */
class Inicio : ActividadBase() {

    private lateinit var txtRol: TextView
    private lateinit var txtDepto: TextView
    private lateinit var selectorLabel: TextView
    private lateinit var selector: Spinner
    private lateinit var txtBarreraEstado: TextView
    private lateinit var txtUltimosAccesos: TextView
    private lateinit var btnSensores: Button
    private lateinit var btnResidentes: Button

    private var perfil: Profile? = null
    private var departamentos: List<Departamento> = emptyList()
    private var departamento: Departamento? = null

    private val refresco by lazy {
        AutoRefresco(lifecycleScope, INTERVALO_MS) { refrescar() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inicio)

        txtRol = findViewById(R.id.inicio_rol)
        txtDepto = findViewById(R.id.inicio_depto)
        selectorLabel = findViewById(R.id.inicio_depto_label)
        selector = findViewById(R.id.inicio_depto_selector)
        txtBarreraEstado = findViewById(R.id.txtBarreraEstado)
        txtUltimosAccesos = findViewById(R.id.txtUltimosAccesos)
        btnSensores = findViewById(R.id.btnSensores)
        btnResidentes = findViewById(R.id.btnResidentes)

        findViewById<Button>(R.id.btnAbrirBarrera).setOnClickListener { accionar(abrir = true) }
        findViewById<Button>(R.id.btnCerrarBarrera).setOnClickListener { accionar(abrir = false) }
        findViewById<Button>(R.id.btnHistorial).setOnClickListener {
            startActivity(Intent(this, Historial::class.java))
        }
        btnSensores.setOnClickListener {
            startActivity(Intent(this, Sensores::class.java))
        }
        btnResidentes.setOnClickListener {
            startActivity(Intent(this, Residentes::class.java))
        }
        findViewById<Button>(R.id.btnCuenta).setOnClickListener {
            startActivity(Intent(this, Cuenta::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        if (irALoginSiExpiro()) return
        if (perfil == null) cargar() else refresco.iniciar()
    }

    override fun onPause() {
        super.onPause()
        refresco.detener()
    }

    private fun cargar() {
        lifecycleScope.launch {
            val perfilOk = when (val resultado = IotRepositorio.perfil()) {
                is Resultado.Fallo -> {
                    if (irALoginSiExpiro()) return@launch
                    mostrarFallo(resultado.mensaje)
                    return@launch
                }
                is Resultado.Exito -> resultado.valor
            }
            val depsOk = when (val resultado = IotRepositorio.departamentos()) {
                is Resultado.Fallo -> {
                    mostrarFallo(resultado.mensaje)
                    return@launch
                }
                is Resultado.Exito -> resultado.valor
            }

            perfil = perfilOk
            Api.perfil = perfilOk
            departamentos = depsOk
            IotSesion.puedeAdministrar =
                perfilOk.isDepartmentAdmin || perfilOk.roleCode == "admin"

            txtRol.text = perfilOk.roleCode ?: "sin rol"
            val administra = IotSesion.puedeAdministrar
            btnSensores.visibility = if (administra) View.VISIBLE else View.GONE
            btnResidentes.visibility = if (administra) View.VISIBLE else View.GONE

            pintarSelector(perfilOk.residentDepartment)
        }
    }

    private fun pintarSelector(propio: Int?) {
        val varios = departamentos.size > 1
        selectorLabel.visibility = if (varios) View.VISIBLE else View.GONE
        selector.visibility = if (varios) View.VISIBLE else View.GONE

        if (departamentos.isEmpty()) {
            departamento = null
            IotSesion.departamento = null
            txtDepto.text = "Sin departamento asignado"
            txtBarreraEstado.text = "—"
            txtUltimosAccesos.text = "No hay accesos para mostrar."
            refresco.detener()
            return
        }

        val indice = departamentos.indexOfFirst { it.id == propio }.takeIf { it >= 0 } ?: 0
        selector.onItemSelectedListener = null
        selector.adapter = ArrayAdapter(
            this,
            R.layout.item_spinner,
            departamentos.map { nombre(it) },
        )
        selector.setSelection(indice)
        selector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long,
            ) {
                departamentos.getOrNull(position)?.let {
                    seleccionar(it)
                    lifecycleScope.launch { refrescar() }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        seleccionar(departamentos[indice])
        refresco.iniciar()
    }

    private fun seleccionar(elegido: Departamento) {
        departamento = elegido
        IotSesion.departamento = elegido
        txtDepto.text = nombre(elegido)
    }

    private suspend fun refrescar() {
        val actual = departamento ?: return
        aplicar(EstadoUi.Cargando)
        aplicar(IotRepositorio.estadoBarrera(actual.id).aEstadoUi())
    }

    private fun aplicar(estado: EstadoUi<IotRepositorio.EstadoBarrera>) {
        when (estado) {
            EstadoUi.Cargando -> Unit
            is EstadoUi.Fallo -> {
                if (irALoginSiExpiro()) return
                txtUltimosAccesos.text = estado.mensaje
            }
            is EstadoUi.Listo -> pintar(estado.valor)
        }
    }

    private fun pintar(estado: IotRepositorio.EstadoBarrera) {
        val barrera = estado.barrera
        txtBarreraEstado.text = if (barrera.isOpen) "Abierta" else "Cerrada"
        txtBarreraEstado.setTextColor(
            ContextCompat.getColor(
                this,
                if (barrera.isOpen) R.color.exito else R.color.error,
            )
        )

        val recientes = estado.eventos.take(5)
        txtUltimosAccesos.text = if (recientes.isEmpty()) {
            "Todavía no hay accesos registrados."
        } else {
            val texto = SpannableStringBuilder()
            recientes.forEachIndexed { indice, evento ->
                if (indice > 0) texto.append("\n")
                val hora = Iot.horaCorta(evento.occurredAt)
                val inicio = texto.length
                texto.append(hora)
                texto.setSpan(
                    ForegroundColorSpan(colorEvento(evento)),
                    inicio,
                    inicio + hora.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                texto.append(" · ${evento.userName ?: evento.sensorCode ?: "Desconocido"}")
            }
            texto
        }
    }

    private fun colorEvento(evento: EventoAcceso): Int =
        ContextCompat.getColor(
            this,
            if (Iot.esApertura(evento.eventType)) R.color.exito else R.color.error,
        )

    private fun accionar(abrir: Boolean) {
        val actual = departamento ?: return
        val dialogo = dialogoProgreso(if (abrir) "Abriendo barrera..." else "Cerrando barrera...")
        lifecycleScope.launch {
            when (val resultado = IotRepositorio.accionarBarrera(actual.id, abrir)) {
                is Resultado.Fallo -> {
                    dialogo.dismissWithAnimation()
                    if (irALoginSiExpiro()) return@launch
                    aviso("No se pudo accionar", resultado.mensaje)
                }
                is Resultado.Exito -> {
                    dialogo.dismissWithAnimation()
                    refrescar()
                }
            }
        }
    }

    private fun mostrarFallo(mensaje: String) {
        txtBarreraEstado.text = "—"
        txtUltimosAccesos.text = mensaje
    }

    private fun nombre(departamento: Departamento): String =
        listOf(departamento.tower, departamento.number)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "Departamento ${departamento.id}" }

    private companion object {
        const val INTERVALO_MS = 2_000L
    }
}
