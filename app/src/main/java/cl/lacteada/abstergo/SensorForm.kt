package cl.lacteada.abstergo

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import cl.lacteada.abstergo.data.IotRepositorio
import cl.lacteada.abstergo.data.ResidenteIot
import cl.lacteada.abstergo.data.Resultado
import cl.lacteada.abstergo.data.SensorIot
import cl.lacteada.abstergo.data.SensorRequest
import cl.lacteada.abstergo.dominio.Iot
import cl.lacteada.abstergo.dominio.IotSesion
import cn.pedant.SweetAlert.SweetAlertDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Alta y edición de un sensor RFID del departamento. */
class SensorForm : ActividadBase() {

    private lateinit var codigoInput: EditText
    private lateinit var tipoSpinner: Spinner
    private lateinit var estadoSpinner: Spinner
    private lateinit var duenoSpinner: Spinner
    private lateinit var btnEliminar: Button

    private var residentes: List<ResidenteIot> = emptyList()
    private var sensorId: Int? = null
    private var sensorActual: SensorIot? = null
    private var leyendo = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sensor_form)

        codigoInput = findViewById(R.id.formSensorCodigo)
        tipoSpinner = findViewById(R.id.formSensorTipo)
        estadoSpinner = findViewById(R.id.formSensorEstado)
        duenoSpinner = findViewById(R.id.formSensorDueno)
        btnEliminar = findViewById(R.id.btnEliminarSensor)

        sensorId = intent.getIntExtra("sensorId", 0).takeIf { it > 0 }
        findViewById<TextView>(R.id.titleSensorForm).text =
            if (sensorId == null) "Nuevo sensor" else "Editar sensor"

        tipoSpinner.adapter = ArrayAdapter(
            this, R.layout.item_spinner, Iot.TIPOS.map { it.second }
        )
        estadoSpinner.adapter = ArrayAdapter(
            this, R.layout.item_spinner, Iot.ESTADOS.map { it.second }
        )
        btnEliminar.visibility = if (sensorId == null) View.GONE else View.VISIBLE

        findViewById<Button>(R.id.btnbacksensorform).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnGuardarSensor).setOnClickListener { validarYGuardar() }
        findViewById<Button>(R.id.btnLeerTarjeta).setOnClickListener { leerTarjeta() }
        btnEliminar.setOnClickListener { confirmarEliminar() }

        cargarResidentes()
        sensorId?.let { cargarSensor(it) }
    }

    private fun cargarResidentes() {
        val departamento = IotSesion.departamentoId ?: return
        lifecycleScope.launch {
            when (val resultado = IotRepositorio.residentes(departamento)) {
                is Resultado.Exito -> {
                    residentes = resultado.valor
                    pintarDuenos()
                }
                is Resultado.Fallo -> {
                    if (irALoginSiExpiro()) return@launch
                    pintarDuenos()
                }
            }
        }
    }

    private fun pintarDuenos() {
        val etiquetas = listOf("Sin dueño") + residentes.map { residente ->
            residente.userName ?: residente.userEmail ?: "Usuario ${residente.user}"
        }
        duenoSpinner.adapter = ArrayAdapter(this, R.layout.item_spinner, etiquetas)
        sensorActual?.let { seleccionarDueno(it) }
    }

    private fun cargarSensor(id: Int) {
        lifecycleScope.launch {
            when (val resultado = IotRepositorio.sensor(id)) {
                is Resultado.Exito -> {
                    val sensor = resultado.valor
                    sensorActual = sensor
                    codigoInput.setText(sensor.sensorCode)
                    tipoSpinner.setSelection(
                        Iot.TIPOS.indexOfFirst { it.first == sensor.kind }.coerceAtLeast(0)
                    )
                    estadoSpinner.setSelection(
                        Iot.ESTADOS.indexOfFirst { it.first == sensor.status }.coerceAtLeast(0)
                    )
                    seleccionarDueno(sensor)
                }
                is Resultado.Fallo -> {
                    if (irALoginSiExpiro()) return@launch
                    aviso("No se pudo cargar", resultado.mensaje)
                }
            }
        }
    }

    private fun seleccionarDueno(sensor: SensorIot) {
        val indice = residentes.indexOfFirst { it.user == sensor.user }
        duenoSpinner.setSelection(if (sensor.user == null || indice < 0) 0 else indice + 1)
    }

    private fun leerTarjeta() {
        val departamento = IotSesion.departamentoId ?: return
        if (leyendo) return
        leyendo = true
        val dialogo = dialogoProgreso("Pase la tarjeta por el lector...")
        lifecycleScope.launch {
            val base = when (val actual = IotRepositorio.ultimoUid(departamento)) {
                is Resultado.Exito -> actual.valor.occurredAt
                is Resultado.Fallo -> null
            }
            var codigo = ""
            for (intento in 1..20) {
                delay(1000)
                val resultado = IotRepositorio.ultimoUid(departamento)
                if (resultado is Resultado.Exito
                    && resultado.valor.sensorCode.isNotBlank()
                    && resultado.valor.occurredAt != base
                ) {
                    codigo = resultado.valor.sensorCode.trim()
                    break
                }
            }
            dialogo.dismissWithAnimation()
            leyendo = false
            if (codigo.isEmpty()) {
                aviso("Sin lectura", "No se detectó una tarjeta nueva. Intente nuevamente.")
            } else {
                codigoInput.setText(codigo)
                aviso("Tarjeta leída", codigo, SweetAlertDialog.SUCCESS_TYPE)
            }
        }
    }

    private fun validarYGuardar() {
        codigoInput.error = null
        val codigo = codigoInput.text.toString().trim()
        if (codigo.isEmpty()) {
            revisar("Revise los datos", listOf(codigoInput to "Escriba el código UID/MAC"))
            return
        }
        val departamento = IotSesion.departamentoId
        if (departamento == null) {
            aviso("Sin departamento", "Su cuenta no tiene un departamento asignado.")
            return
        }

        val tipo = Iot.TIPOS[tipoSpinner.selectedItemPosition].first
        val estado = Iot.ESTADOS[estadoSpinner.selectedItemPosition].first
        val dueno = duenoSpinner.selectedItemPosition
            .takeIf { it > 0 }
            ?.let { residentes.getOrNull(it - 1)?.user }
        val cuerpo = SensorRequest(codigo, tipo, estado, departamento, dueno)

        val dialogo = dialogoProgreso("Guardando...")
        lifecycleScope.launch {
            val id = sensorId
            val resultado = if (id == null) {
                IotRepositorio.crearSensor(cuerpo)
            } else {
                IotRepositorio.actualizarSensor(id, cuerpo)
            }
            when (resultado) {
                is Resultado.Fallo -> {
                    dialogo.dismissWithAnimation()
                    if (irALoginSiExpiro()) return@launch
                    aviso("No se pudo guardar", resultado.mensaje)
                }
                is Resultado.Exito -> dialogo.terminar(
                    SweetAlertDialog.SUCCESS_TYPE,
                    "Sensor guardado",
                    "$codigo quedó asociado al departamento.",
                ) { finish() }
            }
        }
    }

    private fun confirmarEliminar() {
        val id = sensorId ?: return
        SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
            .setTitleText("¿Eliminar el sensor?")
            .setContentText("Dejará de validar accesos de inmediato.")
            .setConfirmText("Eliminar")
            .setCancelText("Cancelar")
            .setConfirmClickListener { dialogo ->
                dialogo.dismissWithAnimation()
                eliminar(id)
            }
            .show()
    }

    private fun eliminar(id: Int) {
        lifecycleScope.launch {
            when (val resultado = IotRepositorio.eliminarSensor(id)) {
                is Resultado.Fallo -> {
                    if (irALoginSiExpiro()) return@launch
                    aviso("No se pudo eliminar", resultado.mensaje)
                }
                is Resultado.Exito -> finish()
            }
        }
    }
}
